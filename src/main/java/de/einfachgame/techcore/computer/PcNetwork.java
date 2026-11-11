package de.einfachgame.techcore.computer;

import de.einfachgame.techcore.block.entity.ComputerBlockEntity;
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

/**
 * Das "Internet" der PCs (nur auf dem Server, lebt solange der Server läuft).
 *
 * <p>Funkmasten melden sich jede Sekunde als aktiv, solange sie Strom haben. Ein PC hat Netz, wenn ein aktiver
 * Funkmast höchstens 400 Blöcke entfernt ist (gleiche Dimension). Nachrichten zwischen Spielern landen im
 * Posteingang des Empfängers; ist er online, bekommt er zusätzlich einen Hinweis.
 */
public final class PcNetwork {

    private PcNetwork() {
    }

    public static final int RANGE = 400;
    private static final int MAX_INBOX = 30;

    /** Funkmast -> letzter Tick, in dem er Strom hatte. */
    private static final Map<GlobalPos, Long> TOWERS = new HashMap<>();
    private static final Map<UUID, List<String>> INBOX = new HashMap<>();

    public static void reset() {
        TOWERS.clear();
        INBOX.clear();
    }

    public static void towerActive(GlobalPos pos, long time) {
        TOWERS.put(pos, time);
    }

    public static void towerRemoved(GlobalPos pos) {
        TOWERS.remove(pos);
    }

    /** Abstand zum nächsten aktiven Funkmast in Blöcken, oder -1 wenn keiner in Reichweite ist. */
    public static int towerDistance(ServerLevel world, BlockPos pos) {
        return towerDistance(world, pos, RANGE);
    }

    /** Wie oben, aber mit eigener Reichweite (Handys mit zusätzlichen Antennen). */
    public static int towerDistance(ServerLevel world, BlockPos pos, int range) {
        long now = world.getGameTime();
        double best = -1;
        Iterator<Map.Entry<GlobalPos, Long>> it = TOWERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<GlobalPos, Long> e = it.next();
            if (now - e.getValue() > 60 || now < e.getValue()) {
                continue; // seit 3 Sekunden kein Strom (oder Zeit springt): zählt nicht
            }
            if (!e.getKey().dimension().equals(world.dimension())) {
                continue;
            }
            double d = Math.sqrt(e.getKey().pos().distSqr(pos));
            if (d <= range && (best < 0 || d < best)) {
                best = d;
            }
        }
        return best < 0 ? -1 : (int) Math.round(best);
    }

    public static void handle(ServerPlayer player, PcPayloads.Action action) {
        ServerLevel world = (ServerLevel) player.level();
        BlockPos pos = action.pos();
        de.einfachgame.techcore.economy.Economy.rememberName(player.getUUID(), player.getName().getString());
        if (pos.equals(PcPayloads.PHONE_POS)) {
            handlePhone(player, action);
            return;
        }
        if (player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) > 64
                || !(world.getBlockEntity(pos) instanceof ComputerBlockEntity pc)) {
            return;
        }
        boolean online = pc.isRunning() && towerDistance(world, pos) >= 0;
        if (handleShared(player, action, online)) {
            sendState(player, pc);
            return;
        }
        switch (action.action()) {
            case PcPayloads.ACTION_SEND_MESSAGE -> {
                String text = action.text().trim();
                if (!online || text.isEmpty()) {
                    break;
                }
                ServerPlayer target = world.getServer().getPlayerList().getPlayerByName(action.target());
                if (target == null) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.pc.unknown_player", action.target()));
                    break;
                }
                String line = player.getName().getString() + ": " + (text.length() > 200 ? text.substring(0, 200) : text);
                List<String> box = INBOX.computeIfAbsent(target.getUUID(), k -> new ArrayList<>());
                box.add(line);
                while (box.size() > MAX_INBOX) {
                    box.remove(0);
                }
                target.sendSystemMessage(Component.translatable("message.techcore.pc.new_message", player.getName()));
                player.sendOverlayMessage(Component.translatable("message.techcore.pc.sent", target.getName()));
            }
            case PcPayloads.ACTION_SAVE_NOTE -> pc.setNote(action.text().length() > 256
                    ? action.text().substring(0, 256) : action.text());
            case PcPayloads.ACTION_CLEAR_INBOX -> INBOX.remove(player.getUUID());
            case PcPayloads.ACTION_SAVE_STORAGE -> {
                String json = action.text();
                if (json.length() <= ComputerBlockEntity.MAX_STORAGE) {
                    try {
                        com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                        pc.setStorage(json);
                    } catch (RuntimeException e) {
                        // ungültiger Inhalt: nicht speichern
                    }
                }
                return; // kein neuer Zustand nötig (der Bildschirm ist die Quelle)
            }
            default -> {
            }
        }
        sendState(player, pc);
    }

    public static void sendState(ServerPlayer player, ComputerBlockEntity pc) {
        ServerLevel world = (ServerLevel) player.level();
        int distance = towerDistance(world, pc.getBlockPos());
        int status = !pc.isRunning() ? PcPayloads.STATUS_NO_POWER
                : distance < 0 ? PcPayloads.STATUS_NO_SIGNAL : PcPayloads.STATUS_RUNNING;
        List<String> players = new ArrayList<>();
        MinecraftServer server = world.getServer();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            players.add(p.getName().getString());
        }
        List<String> inbox = new ArrayList<>(INBOX.getOrDefault(player.getUUID(), List.of()));
        ServerPlayNetworking.send(player, new PcPayloads.State(pc.getBlockPos(), status, pc.getEnergyBuffer().getAmount(),
                distance, pc.getNote(), inbox, players, pc.getStorage(), pc.getUptime(),
                de.einfachgame.techcore.economy.Economy.clientJson(player.getUUID())));
    }

    // ------------------------------------------------------------------ Smartphone

    /** Öffnet bzw. aktualisiert das Handy des Spielers (Netz kommt vom nächsten Funkmast). */
    public static void sendPhoneState(ServerPlayer player) {
        net.minecraft.world.item.ItemStack phone = de.einfachgame.techcore.economy.SmartphoneItem.held(player);
        if (phone.isEmpty()) {
            return;
        }
        de.einfachgame.techcore.economy.Economy.rememberName(player.getUUID(), player.getName().getString());
        ServerLevel world = (ServerLevel) player.level();
        int distance = towerDistance(world, player.blockPosition(),
                de.einfachgame.techcore.economy.SmartphoneItem.range(phone));
        List<String> players = new ArrayList<>();
        for (ServerPlayer p : world.getServer().getPlayerList().getPlayers()) {
            players.add(p.getName().getString());
        }
        List<String> inbox = new ArrayList<>(INBOX.getOrDefault(player.getUUID(), List.of()));
        // Statt einer Notiz: Gerätedaten (Kennung, Bauplan, Speichergröße) als JSON
        com.google.gson.JsonObject meta = new com.google.gson.JsonObject();
        meta.addProperty("id", de.einfachgame.techcore.economy.SmartphoneItem.phoneId(phone));
        de.einfachgame.techcore.electronics.PhoneDesign design = de.einfachgame.techcore.economy.SmartphoneItem.design(phone);
        meta.addProperty("design", design == null ? "" : design.toJson());
        meta.addProperty("limit", de.einfachgame.techcore.economy.SmartphoneItem.storageLimit(phone));
        ServerPlayNetworking.send(player, new PcPayloads.State(PcPayloads.PHONE_POS,
                distance < 0 ? PcPayloads.STATUS_NO_SIGNAL : PcPayloads.STATUS_RUNNING, 0, distance, meta.toString(),
                inbox, players, de.einfachgame.techcore.economy.SmartphoneItem.storage(phone), player.tickCount,
                de.einfachgame.techcore.economy.Economy.clientJson(player.getUUID())));
    }

    private static void handlePhone(ServerPlayer player, PcPayloads.Action action) {
        net.minecraft.world.item.ItemStack phone = de.einfachgame.techcore.economy.SmartphoneItem.held(player);
        if (phone.isEmpty()) {
            return;
        }
        boolean online = towerDistance((ServerLevel) player.level(), player.blockPosition(),
                de.einfachgame.techcore.economy.SmartphoneItem.range(phone)) >= 0;
        if (action.action() == PcPayloads.ACTION_SAVE_STORAGE) {
            String json = action.text();
            if (json.length() <= de.einfachgame.techcore.economy.SmartphoneItem.storageLimit(phone)) {
                try {
                    com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                    de.einfachgame.techcore.economy.SmartphoneItem.setStorage(phone, json);
                } catch (RuntimeException e) {
                    // ungültig: nicht speichern
                }
            }
            return;
        }
        if (!handleShared(player, action, online)) {
            switch (action.action()) {
                case PcPayloads.ACTION_SEND_MESSAGE -> sendMessage(player, action, online);
                case PcPayloads.ACTION_CLEAR_INBOX -> INBOX.remove(player.getUUID());
                default -> {
                }
            }
        }
        sendPhoneState(player);
    }

    private static void sendMessage(ServerPlayer player, PcPayloads.Action action, boolean online) {
        String text = action.text().trim();
        if (!online || text.isEmpty()) {
            return;
        }
        ServerPlayer target = player.level().getServer().getPlayerList().getPlayerByName(action.target());
        if (target == null) {
            player.sendOverlayMessage(Component.translatable("message.techcore.pc.unknown_player", action.target()));
            return;
        }
        String line = player.getName().getString() + ": " + (text.length() > 200 ? text.substring(0, 200) : text);
        List<String> box = INBOX.computeIfAbsent(target.getUUID(), k -> new ArrayList<>());
        box.add(line);
        while (box.size() > MAX_INBOX) {
            box.remove(0);
        }
        target.sendSystemMessage(Component.translatable("message.techcore.pc.new_message", player.getName()));
        player.sendOverlayMessage(Component.translatable("message.techcore.pc.sent", target.getName()));
    }

    // ------------------------------------------------------------------ Bank, TechBay, Verträge (PC und Handy)

    /** Wirtschafts-Aktionen. Gibt true zurück, wenn die Aktion dazu gehörte. */
    private static boolean handleShared(ServerPlayer player, PcPayloads.Action action, boolean online) {
        java.util.UUID me = player.getUUID();
        switch (action.action()) {
            case PcPayloads.ACTION_BANK_TRANSFER -> {
                if (!online) {
                    return true;
                }
                long amount = parse(action.text());
                java.util.UUID to = de.einfachgame.techcore.economy.Economy.byName(action.target());
                if (to == null || amount <= 0) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.bank.invalid"));
                } else if (de.einfachgame.techcore.economy.Economy.transfer(me, to, amount,
                        "Überweisung an " + de.einfachgame.techcore.economy.Economy.nameOf(to),
                        "Überweisung von " + player.getName().getString())) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.bank.sent", amount,
                            de.einfachgame.techcore.economy.Economy.nameOf(to)));
                    ServerPlayer target = player.level().getServer().getPlayerList().getPlayer(to);
                    if (target != null) {
                        target.sendSystemMessage(Component.translatable("message.techcore.bank.received", amount,
                                player.getName()));
                    }
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.bank.no_money"));
                }
                return true;
            }
            case PcPayloads.ACTION_MARKET_SELL -> {
                if (!online) {
                    return true;
                }
                long price = parse(action.text());
                // Ziel "Platz:Anzahl" = aus dem Inventar; leer = ganzer Stapel in der Haupthand
                net.minecraft.world.item.ItemStack source = player.getMainHandItem();
                int count = source.getCount();
                String[] sel = action.target().split(":");
                if (sel.length == 2) {
                    int slot = (int) parse(sel[0]);
                    count = (int) parse(sel[1]);
                    source = slot >= 0 && slot < 36 ? player.getInventory().getItem(slot)
                            : net.minecraft.world.item.ItemStack.EMPTY;
                }
                if (source.isEmpty() || source == de.einfachgame.techcore.economy.SmartphoneItem.held(player)
                        || count <= 0 || count > source.getCount()) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.market.hand_empty"));
                } else if (price <= 0 || price > 1_000_000) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.market.bad_price"));
                } else {
                    var listing = de.einfachgame.techcore.economy.Economy.sell(me, player.getName().getString(),
                            source.copyWithCount(count), price);
                    if (listing == null) {
                        player.sendOverlayMessage(Component.translatable("message.techcore.market.too_many"));
                    } else {
                        source.shrink(count);
                        player.getInventory().setChanged();
                        player.sendOverlayMessage(Component.translatable("message.techcore.market.listed",
                                listing.count, listing.displayName, price));
                    }
                }
                return true;
            }
            case PcPayloads.ACTION_WEB_GET, PcPayloads.ACTION_WEB_SAVE, PcPayloads.ACTION_WEB_CREATE,
                 PcPayloads.ACTION_WEB_DELETE, PcPayloads.ACTION_WEB_MY, PcPayloads.ACTION_WEB_GUESTBOOK,
                 PcPayloads.ACTION_WEB_PAY -> {
                de.einfachgame.techcore.web.WebStore.handle(player, action, online);
                return true;
            }
            case PcPayloads.ACTION_MARKET_BUY, PcPayloads.ACTION_MARKET_CANCEL -> {
                if (!online) {
                    return true;
                }
                int id = (int) parse(action.target());
                var l = de.einfachgame.techcore.economy.Economy.listing(id);
                if (l == null) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.market.gone"));
                    return true;
                }
                boolean cancel = action.action() == PcPayloads.ACTION_MARKET_CANCEL;
                if (cancel && !l.seller.equals(me)) {
                    return true;
                }
                if (!cancel) {
                    if (l.seller.equals(me)) {
                        return true;
                    }
                    if (!de.einfachgame.techcore.economy.Economy.transfer(me, l.seller, l.price,
                            "TechBay: " + l.count + "x " + l.displayName,
                            "TechBay verkauft: " + l.count + "x " + l.displayName)) {
                        player.sendOverlayMessage(Component.translatable("message.techcore.bank.no_money"));
                        return true;
                    }
                }
                net.minecraft.world.item.ItemStack item = de.einfachgame.techcore.economy.Economy.take(id);
                if (!item.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(item, net.minecraft.util.Prediction.SERVER_ONLY);
                }
                player.sendOverlayMessage(Component.translatable(cancel ? "message.techcore.market.cancelled"
                        : "message.techcore.market.bought", l.count, l.displayName));
                if (!cancel) {
                    ServerPlayer seller = player.level().getServer().getPlayerList().getPlayer(l.seller);
                    if (seller != null) {
                        seller.sendSystemMessage(Component.translatable("message.techcore.market.sold", l.count,
                                l.displayName, l.price));
                    }
                }
                return true;
            }
            case PcPayloads.ACTION_CONTRACT_END -> {
                endContract(player, action.target());
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void endContract(ServerPlayer player, String key) {
        String[] p = key.split("\\|");
        if (p.length != 4) {
            return;
        }
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (!level.dimension().identifier().toString().equals(p[0])) {
                continue;
            }
            BlockPos pos = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            if (level.isLoaded(pos) && level.getBlockEntity(pos)
                    instanceof de.einfachgame.techcore.economy.UtilityMeterBlockEntity meter
                    && (player.getUUID().equals(meter.customer()) || player.getUUID().equals(meter.owner()))) {
                meter.setCustomer(null);
                player.sendOverlayMessage(Component.translatable("message.techcore.meter.cancelled"));
            }
        }
    }

    private static long parse(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
