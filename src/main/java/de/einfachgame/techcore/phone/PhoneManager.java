package de.einfachgame.techcore.phone;

import de.einfachgame.techcore.block.entity.PhoneBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Die Telefonzentrale (nur auf dem Server, lebt solange der Server läuft).
 *
 * <p>Telefone melden sich hier an, sobald sie geladen sind und einen Namen haben. Ein Anruf klingelt beim anderen
 * Telefon (Glocke, Meldung an Spieler in der Nähe), bis jemand dort annimmt. Danach gehen alle Sätze, die einer
 * im Telefon schreibt, an den anderen. Läuft jemand mehr als 12 Blöcke von seinem Telefon weg, ist das Gespräch
 * beendet. Nach 30 Sekunden ohne Annehmen hört es auf zu klingeln. Telefone brauchen keinen Strom.
 */
public final class PhoneManager {

    private PhoneManager() {
    }

    private static final int RING_TIMEOUT_TICKS = 600;
    private static final double MAX_DISTANCE_SQ = 12 * 12;

    /** Name (klein geschrieben) -> Ort. */
    private static final Map<String, GlobalPos> BY_NAME = new HashMap<>();
    /** Ort -> Name, wie er angezeigt wird. */
    private static final Map<GlobalPos, String> NAMES = new HashMap<>();
    private static final List<Call> CALLS = new ArrayList<>();

    private static final class Call {
        final GlobalPos caller;
        final GlobalPos callee;
        final UUID callerPlayer;
        UUID calleePlayer;
        boolean active;
        int ticks;

        Call(GlobalPos caller, GlobalPos callee, UUID callerPlayer) {
            this.caller = caller;
            this.callee = callee;
            this.callerPlayer = callerPlayer;
        }

        boolean involves(GlobalPos pos) {
            return caller.equals(pos) || callee.equals(pos);
        }

        GlobalPos other(GlobalPos pos) {
            return caller.equals(pos) ? callee : caller;
        }
    }

    // ---------- Anmelden ----------

    public static boolean isNameFree(String name) {
        return !BY_NAME.containsKey(name.toLowerCase());
    }

    public static void register(GlobalPos pos, String name) {
        unregister(pos);
        if (name == null || name.isEmpty()) {
            return;
        }
        BY_NAME.put(name.toLowerCase(), pos);
        NAMES.put(pos, name);
    }

    public static void unregister(GlobalPos pos) {
        String old = NAMES.remove(pos);
        if (old != null) {
            BY_NAME.remove(old.toLowerCase(), pos);
        }
    }

    /** Server startet neu: alles vergessen (Telefone melden sich beim Laden wieder an). */
    public static void reset() {
        BY_NAME.clear();
        NAMES.clear();
        CALLS.clear();
    }

    // ---------- Bedienung ----------

    public static void handle(ServerPlayer player, PhonePayloads.Action action) {
        ServerLevel world = (ServerLevel) player.level();
        BlockPos pos = action.pos();
        if (player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) > 64
                || !(world.getBlockEntity(pos) instanceof PhoneBlockEntity phone)) {
            return;
        }
        GlobalPos here = GlobalPos.of(world.dimension(), pos);
        MinecraftServer server = world.getServer();
        String text = action.text() == null ? "" : action.text().trim();

        switch (action.action()) {
            case PhonePayloads.ACTION_SET_NAME -> {
                if (!phone.getPhoneName().isEmpty()) {
                    break;
                }
                if (text.isEmpty() || text.length() > 20) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.phone.bad_name"));
                } else if (!isNameFree(text)) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.phone.name_taken", text));
                } else {
                    phone.setPhoneName(text);
                    register(here, text);
                }
            }
            case PhonePayloads.ACTION_CALL -> {
                GlobalPos target = BY_NAME.get(text.toLowerCase());
                if (target == null || target.equals(here) || NAMES.get(here) == null) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.phone.unknown", text));
                } else if (findCall(here) != null || findCall(target) != null) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.phone.busy", text));
                } else {
                    CALLS.add(new Call(here, target, player.getUUID()));
                    ring(server, target, NAMES.get(here));
                }
            }
            case PhonePayloads.ACTION_ACCEPT -> {
                Call call = findCall(here);
                if (call != null && !call.active && call.callee.equals(here)) {
                    call.active = true;
                    call.calleePlayer = player.getUUID();
                    say(server, call, Component.translatable("message.techcore.phone.connected",
                            NAMES.getOrDefault(call.caller, "?"), NAMES.getOrDefault(call.callee, "?")));
                    sendState(server, call.caller);
                }
            }
            case PhonePayloads.ACTION_HANG_UP -> {
                Call call = findCall(here);
                if (call != null) {
                    end(server, call, Component.translatable("message.techcore.phone.hung_up", player.getName()));
                }
            }
            case PhonePayloads.ACTION_SAY -> {
                Call call = findCall(here);
                if (call != null && call.active && !text.isEmpty() && isParty(call, player.getUUID())) {
                    String line = "[" + NAMES.getOrDefault(here, "?") + "] " + player.getName().getString() + ": "
                            + (text.length() > 200 ? text.substring(0, 200) : text);
                    say(server, call, Component.literal(line));
                }
            }
            default -> {
            }
        }
        sendState(player, here, phone);
    }

    private static boolean isParty(Call call, UUID player) {
        return player.equals(call.callerPlayer) || player.equals(call.calleePlayer);
    }

    private static Call findCall(GlobalPos pos) {
        for (Call call : CALLS) {
            if (call.involves(pos)) {
                return call;
            }
        }
        return null;
    }

    /** Glocke beim angerufenen Telefon, Meldung an Spieler in der Nähe. */
    private static void ring(MinecraftServer server, GlobalPos target, String from) {
        ServerLevel world = server.getLevel(target.dimension());
        if (world == null) {
            return;
        }
        world.playSound(null, target.pos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
                1.0f, 1.4f);
        for (ServerPlayer p : world.players()) {
            if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(target.pos())) < 32 * 32) {
                p.sendOverlayMessage(Component.translatable("message.techcore.phone.ringing", NAMES.getOrDefault(target, "?"),
                        from));
            }
        }
    }

    private static void say(MinecraftServer server, Call call, Component text) {
        for (UUID id : new UUID[]{call.callerPlayer, call.calleePlayer}) {
            if (id == null) {
                continue;
            }
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.sendSystemMessage(text);
                ServerPlayNetworking.send(p, new PhonePayloads.Line(text.getString()));
            }
        }
    }

    private static void end(MinecraftServer server, Call call, Component reason) {
        CALLS.remove(call);
        say(server, call, reason);
        sendState(server, call.caller);
        sendState(server, call.callee);
    }

    /** Jeden Tick: klingeln, Zeitlimit, Entfernung prüfen. */
    public static void tick(MinecraftServer server) {
        Iterator<Call> it = new ArrayList<>(CALLS).iterator();
        while (it.hasNext()) {
            Call call = it.next();
            call.ticks++;
            if (!NAMES.containsKey(call.caller) || !NAMES.containsKey(call.callee)) {
                end(server, call, Component.translatable("message.techcore.phone.lost"));
                continue;
            }
            if (!call.active) {
                if (call.ticks % 20 == 0) {
                    ring(server, call.callee, NAMES.get(call.caller));
                }
                if (call.ticks > RING_TIMEOUT_TICKS) {
                    end(server, call, Component.translatable("message.techcore.phone.no_answer"));
                }
                continue;
            }
            if (call.ticks % 20 == 0 && (!near(server, call.callerPlayer, call.caller)
                    || !near(server, call.calleePlayer, call.callee))) {
                end(server, call, Component.translatable("message.techcore.phone.too_far"));
            }
        }
    }

    private static boolean near(MinecraftServer server, UUID id, GlobalPos phone) {
        ServerPlayer p = id == null ? null : server.getPlayerList().getPlayer(id);
        return p != null && p.level().dimension().equals(phone.dimension())
                && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(phone.pos())) <= MAX_DISTANCE_SQ;
    }

    // ---------- Zustand an den Client ----------

    /** Schickt den Zustand an alle Spieler, die in der Nähe dieses Telefons sind. */
    private static void sendState(MinecraftServer server, GlobalPos pos) {
        ServerLevel world = server.getLevel(pos.dimension());
        if (world == null || !(world.getBlockEntity(pos.pos()) instanceof PhoneBlockEntity phone)) {
            return;
        }
        for (ServerPlayer p : world.players()) {
            if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos.pos())) <= MAX_DISTANCE_SQ) {
                sendState(p, pos, phone);
            }
        }
    }

    public static void sendState(ServerPlayer player, GlobalPos here, PhoneBlockEntity phone) {
        String own = phone.getPhoneName();
        int status;
        String partner = "";
        Call call = findCall(here);
        if (own.isEmpty()) {
            status = PhonePayloads.STATUS_NEED_NAME;
        } else if (call == null) {
            status = PhonePayloads.STATUS_IDLE;
        } else {
            partner = NAMES.getOrDefault(call.other(here), "?");
            status = call.active ? PhonePayloads.STATUS_IN_CALL
                    : call.caller.equals(here) ? PhonePayloads.STATUS_CALLING : PhonePayloads.STATUS_RINGING;
        }
        List<String> list = new ArrayList<>();
        for (Map.Entry<GlobalPos, String> e : NAMES.entrySet()) {
            if (!e.getKey().equals(here)) {
                list.add(e.getValue());
            }
        }
        list.sort(String.CASE_INSENSITIVE_ORDER);
        if (list.size() > 60) {
            list = new ArrayList<>(list.subList(0, 60));
        }
        ServerPlayNetworking.send(player, new PhonePayloads.State(here.pos(), own, status, partner, list));
    }
}
