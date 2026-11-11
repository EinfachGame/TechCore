package de.einfachgame.techcore.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.computer.PcPayloads;
import de.einfachgame.techcore.economy.Economy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Das TechNet: Webseiten der Spieler. Jede Webseite hat eine Adresse ("name.tc"), einen Titel und bis zu 20 Seiten
 * in TechML (einfache Textauszeichnung, siehe Handbuch). Eine Webseite ist erreichbar, solange ihr Besitzer einen
 * Webserver mit Strom hat. Pro Webserver kann man 3 Webseiten betreiben. Alles liegt in "techcore_web.json".
 */
public final class WebStore {

    public static final int STATUS_OK = 0;
    public static final int STATUS_NOT_FOUND = 1;
    public static final int STATUS_OFFLINE = 2;
    public static final int STATUS_NO_NETWORK = 3;
    public static final int STATUS_DIRECTORY = 4;
    public static final int STATUS_MINE = 5;
    public static final int STATUS_SOURCE = 6;
    public static final int STATUS_MESSAGE = 7;

    public static final int SITES_PER_SERVER = 3;
    public static final int MAX_PAGES = 20;
    public static final int MAX_PAGE_LENGTH = 6000;
    public static final int MAX_GUESTBOOK = 40;

    static final class Site {
        String domain;
        UUID owner;
        String ownerName;
        String title;
        final Map<String, String> pages = new LinkedHashMap<>();
        final List<String> guestbook = new ArrayList<>();
        long visits;
        long income;
    }

    static final class Server {
        UUID owner;
        String ownerName;
        boolean powered;
    }

    private static final Map<String, Site> SITES = new LinkedHashMap<>();
    private static final Map<String, Server> SERVERS = new HashMap<>();
    private static final Map<UUID, Long> LAST_GUEST = new HashMap<>();
    private static MinecraftServer server;
    private static boolean dirty;

    private WebStore() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            load();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            SITES.clear();
            SERVERS.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (dirty && s.getTickCount() % 100 == 0) {
                save();
            }
            if (s.getTickCount() % 600 == 0) {
                checkServers(s);
            }
        });
    }

    // ------------------------------------------------------------------ Webserver-Blöcke

    public static String key(ServerLevel level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    /** Wird von geladenen Webservern regelmäßig gemeldet. */
    public static void serverTick(String key, UUID owner, String ownerName, boolean powered) {
        if (owner == null) {
            return;
        }
        Server s = SERVERS.get(key);
        if (s == null) {
            s = new Server();
            SERVERS.put(key, s);
            dirty = true;
        }
        if (!owner.equals(s.owner) || s.powered != powered) {
            dirty = true;
        }
        s.owner = owner;
        s.ownerName = ownerName;
        s.powered = powered;
    }

    /** Abgebaute Server austragen (nur wo der Bereich geladen ist und der Block fehlt). */
    private static void checkServers(MinecraftServer s) {
        Iterator<Map.Entry<String, Server>> it = SERVERS.entrySet().iterator();
        while (it.hasNext()) {
            String[] p = it.next().getKey().split("\\|");
            if (p.length != 4) {
                it.remove();
                continue;
            }
            for (ServerLevel level : s.getAllLevels()) {
                if (!level.dimension().identifier().toString().equals(p[0])) {
                    continue;
                }
                BlockPos pos = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                if (level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof WebServerBlockEntity)) {
                    it.remove();
                    dirty = true;
                }
            }
        }
    }

    public static void serverRemoved(String key) {
        if (SERVERS.remove(key) != null) {
            dirty = true;
        }
    }

    private static int servers(UUID owner) {
        int n = 0;
        for (Server s : SERVERS.values()) {
            if (owner.equals(s.owner)) {
                n++;
            }
        }
        return n;
    }

    private static boolean online(Site site) {
        for (Server s : SERVERS.values()) {
            if (site.owner.equals(s.owner) && s.powered) {
                return true;
            }
        }
        return false;
    }

    private static int sitesOf(UUID owner) {
        int n = 0;
        for (Site s : SITES.values()) {
            if (owner.equals(s.owner)) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ Adressen

    /** "Mein-Shop" -> "mein-shop.tc"; null wenn ungültig. */
    public static String domain(String raw) {
        String d = raw.trim().toLowerCase();
        if (d.startsWith("tech://")) {
            d = d.substring(7);
        }
        int slash = d.indexOf('/');
        if (slash >= 0) {
            d = d.substring(0, slash);
        }
        if (d.endsWith(".tc")) {
            d = d.substring(0, d.length() - 3);
        }
        if (!d.matches("[a-z0-9][a-z0-9-]{1,19}")) {
            return null;
        }
        return d + ".tc";
    }

    /** Seitenname aus der Adresse ("shop.tc/preise" -> "preise"), Standard "start". */
    public static String page(String raw) {
        String d = raw.trim().toLowerCase();
        if (d.startsWith("tech://")) {
            d = d.substring(7);
        }
        int slash = d.indexOf('/');
        String p = slash < 0 ? "" : d.substring(slash + 1);
        while (p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        if (p.isEmpty()) {
            return "start";
        }
        return p.matches("[a-z0-9_-]{1,24}") ? p : null;
    }

    // ------------------------------------------------------------------ Anfragen

    public static void handle(ServerPlayer player, PcPayloads.Action action, boolean online) {
        UUID me = player.getUUID();
        switch (action.action()) {
            case PcPayloads.ACTION_WEB_GET -> get(player, action.target(), action.text(), online);
            case PcPayloads.ACTION_WEB_MY -> sendMine(player);
            case PcPayloads.ACTION_WEB_CREATE -> {
                String d = domain(action.target());
                String title = clip(action.text().trim(), 40);
                if (d == null) {
                    message(player, "Ungültige Adresse: 2 bis 20 Zeichen, nur a-z, 0-9 und -");
                    return;
                }
                Site site = SITES.get(d);
                if (site != null) {
                    if (!site.owner.equals(me)) {
                        message(player, d + " gehört schon " + site.ownerName + ".");
                        return;
                    }
                    if (!title.isEmpty()) {
                        site.title = title;
                        dirty = true;
                    }
                    sendMine(player);
                    return;
                }
                int servers = servers(me);
                if (sitesOf(me) >= servers * SITES_PER_SERVER) {
                    message(player, servers == 0 ? "Du brauchst einen Webserver (Block mit Strom)."
                            : "Deine Server sind voll: " + SITES_PER_SERVER + " Webseiten je Webserver.");
                    return;
                }
                site = new Site();
                site.domain = d;
                site.owner = me;
                site.ownerName = player.getName().getString();
                site.title = title.isEmpty() ? d : title;
                site.pages.put("start", template(d, site.title));
                site.pages.put("ueber", "# Über mich\nHier kannst du etwas über dich schreiben.\n\n[knopf:Zurück zur Startseite](start)");
                SITES.put(d, site);
                dirty = true;
                message(player, "Webseite " + d + " erstellt!");
                sendMine(player);
            }
            case PcPayloads.ACTION_WEB_SAVE -> {
                Site site = SITES.get(domain(action.target()) == null ? "" : domain(action.target()));
                String p = page(action.target());
                if (site == null || !site.owner.equals(me) || p == null) {
                    message(player, "Speichern nicht möglich.");
                    return;
                }
                if (!site.pages.containsKey(p) && site.pages.size() >= MAX_PAGES) {
                    message(player, "Höchstens " + MAX_PAGES + " Seiten pro Webseite.");
                    return;
                }
                site.pages.put(p, clip(action.text(), MAX_PAGE_LENGTH));
                dirty = true;
                message(player, "Gespeichert: " + site.domain + "/" + p);
                sendMine(player);
            }
            case PcPayloads.ACTION_WEB_DELETE -> {
                String d = domain(action.target());
                Site site = d == null ? null : SITES.get(d);
                if (site == null || !site.owner.equals(me)) {
                    return;
                }
                if (action.target().contains("/")) {
                    String p = page(action.target());
                    if (p != null && !p.equals("start")) {
                        site.pages.remove(p);
                    }
                } else {
                    SITES.remove(d);
                    message(player, d + " gelöscht.");
                }
                dirty = true;
                sendMine(player);
            }
            case PcPayloads.ACTION_WEB_GUESTBOOK -> {
                String d = domain(action.target());
                Site site = d == null ? null : SITES.get(d);
                String text = clip(action.text().replace('\n', ' ').trim(), 120);
                if (site == null || text.isEmpty() || !online) {
                    return;
                }
                long now = player.level().getGameTime();
                if (now - LAST_GUEST.getOrDefault(me, -1000L) < 100) {
                    message(player, "Bitte kurz warten.");
                    return;
                }
                LAST_GUEST.put(me, now);
                site.guestbook.add(player.getName().getString() + ": " + text);
                while (site.guestbook.size() > MAX_GUESTBOOK) {
                    site.guestbook.remove(0);
                }
                dirty = true;
                message(player, "Im Gästebuch eingetragen.");
            }
            case PcPayloads.ACTION_WEB_PAY -> {
                String d = domain(action.target());
                Site site = d == null ? null : SITES.get(d);
                long amount;
                try {
                    amount = Long.parseLong(action.text().trim());
                } catch (NumberFormatException e) {
                    return;
                }
                if (site == null || !online || amount <= 0 || amount > 100_000 || site.owner.equals(me)) {
                    return;
                }
                if (Economy.transfer(me, site.owner, amount, "Zahlung an " + site.domain,
                        "Zahlung über " + site.domain + " von " + player.getName().getString())) {
                    site.income += amount;
                    dirty = true;
                    player.sendOverlayMessage(Component.translatable("message.techcore.bank.sent", amount, site.ownerName));
                    ServerPlayer owner = player.level().getServer().getPlayerList().getPlayer(site.owner);
                    if (owner != null) {
                        owner.sendSystemMessage(Component.translatable("message.techcore.web.paid", player.getName(),
                                amount, site.domain).withStyle(ChatFormatting.GOLD));
                    }
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.bank.no_money"));
                }
            }
            default -> {
            }
        }
    }

    private static void get(ServerPlayer player, String address, String tag, boolean online) {
        String addr = address.trim().toLowerCase();
        if (addr.startsWith("tech://")) {
            addr = addr.substring(7);
        }
        if (!online) {
            send(player, tag, STATUS_NO_NETWORK, addr, "Kein Netz", "", "");
            return;
        }
        if (addr.isEmpty() || addr.equals("start") || addr.equals("suche")) {
            send(player, tag, STATUS_DIRECTORY, "start", "TechSuche", "", directory().toString());
            return;
        }
        String d = domain(addr);
        String p = page(addr);
        Site site = d == null ? null : SITES.get(d);
        if (site == null || p == null) {
            send(player, tag, STATUS_NOT_FOUND, addr, "Nicht gefunden", "", "");
            return;
        }
        boolean mine = site.owner.equals(player.getUUID());
        if (tag.equals("edit")) {
            if (mine) {
                send(player, tag, STATUS_SOURCE, d + "/" + p, site.title, site.pages.getOrDefault(p, ""), "");
            }
            return;
        }
        if (!online(site) && !mine) {
            send(player, tag, STATUS_OFFLINE, d + "/" + p, site.title, "", "");
            return;
        }
        String content = site.pages.get(p);
        if (content == null) {
            send(player, tag, STATUS_NOT_FOUND, d + "/" + p, site.title, "", "");
            return;
        }
        if (!mine) {
            site.visits++;
            dirty = true;
        }
        JsonObject extra = new JsonObject();
        extra.addProperty("owner", site.ownerName);
        extra.addProperty("visits", site.visits);
        extra.addProperty("online", online(site));
        JsonArray pages = new JsonArray();
        site.pages.keySet().forEach(pages::add);
        extra.add("pages", pages);
        if (content.contains("[gaestebuch]") || content.contains("[gästebuch]")) {
            JsonArray g = new JsonArray();
            for (int i = site.guestbook.size() - 1; i >= 0; i--) {
                g.add(site.guestbook.get(i));
            }
            extra.add("guestbook", g);
        }
        send(player, tag, STATUS_OK, d + "/" + p, site.title, content, extra.toString());
    }

    private static JsonArray directory() {
        List<Site> list = new ArrayList<>(SITES.values());
        list.sort((a, b) -> Long.compare(b.visits, a.visits));
        JsonArray a = new JsonArray();
        for (Site s : list) {
            if (a.size() >= 200) {
                break;
            }
            JsonObject j = new JsonObject();
            j.addProperty("d", s.domain);
            j.addProperty("t", s.title);
            j.addProperty("o", s.ownerName);
            j.addProperty("v", s.visits);
            j.addProperty("on", online(s));
            a.add(j);
        }
        return a;
    }

    private static void sendMine(ServerPlayer player) {
        UUID me = player.getUUID();
        JsonObject o = new JsonObject();
        JsonArray sites = new JsonArray();
        for (Site s : SITES.values()) {
            if (!me.equals(s.owner)) {
                continue;
            }
            JsonObject j = new JsonObject();
            j.addProperty("d", s.domain);
            j.addProperty("t", s.title);
            j.addProperty("v", s.visits);
            j.addProperty("income", s.income);
            j.addProperty("on", online(s));
            j.addProperty("guests", s.guestbook.size());
            JsonArray pages = new JsonArray();
            s.pages.keySet().forEach(pages::add);
            j.add("pages", pages);
            sites.add(j);
        }
        o.add("sites", sites);
        int total = 0;
        int powered = 0;
        for (Server s : SERVERS.values()) {
            if (me.equals(s.owner)) {
                total++;
                if (s.powered) {
                    powered++;
                }
            }
        }
        o.addProperty("servers", total);
        o.addProperty("powered", powered);
        o.addProperty("capacity", total * SITES_PER_SERVER);
        send(player, "mine", STATUS_MINE, "", "", "", o.toString());
    }

    private static void message(ServerPlayer player, String text) {
        send(player, "msg", STATUS_MESSAGE, "", "", text, "");
    }

    private static void send(ServerPlayer player, String tag, int status, String address, String title, String body,
                             String extra) {
        ServerPlayNetworking.send(player, new PcPayloads.WebPage(clip(tag, 32), status, address, title, body, extra));
    }

    private static String clip(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static String template(String domain, String title) {
        return "[hintergrund:#EEF3F8]\n"
                + "# " + title + "\n"
                + "[farbe:#5D6D7E]\n"
                + "Willkommen auf " + domain + "!\n"
                + "[farbe:#1B2330]\n"
                + "---\n"
                + "## Das ist deine neue Webseite\n"
                + "Bearbeite sie im Web-Baukasten. Du kannst zum Beispiel:\n"
                + "- Überschriften und Texte schreiben\n"
                + "- Knöpfe und Links zu anderen Seiten setzen\n"
                + "- Bilder von Gegenständen zeigen\n"
                + "- Sachen über TechBay verkaufen und Zahlungen annehmen\n"
                + "[bilder:diamond,emerald,gold_ingot,redstone]\n"
                + "[knopf:Über mich](ueber)\n"
                + "---\n"
                + "[gaestebuch]\n";
    }

    // ------------------------------------------------------------------ Speichern

    private static Path file() {
        return server.getWorldPath(LevelResource.ROOT).resolve("techcore_web.json");
    }

    private static void load() {
        SITES.clear();
        SERVERS.clear();
        Path f = file();
        if (!Files.exists(f)) {
            return;
        }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : o.getAsJsonArray("sites")) {
                JsonObject j = e.getAsJsonObject();
                Site s = new Site();
                s.domain = j.get("domain").getAsString();
                s.owner = UUID.fromString(j.get("owner").getAsString());
                s.ownerName = j.get("ownerName").getAsString();
                s.title = j.get("title").getAsString();
                s.visits = j.get("visits").getAsLong();
                s.income = j.has("income") ? j.get("income").getAsLong() : 0;
                for (Map.Entry<String, JsonElement> p : j.getAsJsonObject("pages").entrySet()) {
                    s.pages.put(p.getKey(), p.getValue().getAsString());
                }
                if (j.has("guestbook")) {
                    for (JsonElement g : j.getAsJsonArray("guestbook")) {
                        s.guestbook.add(g.getAsString());
                    }
                }
                SITES.put(s.domain, s);
            }
            for (JsonElement e : o.getAsJsonArray("servers")) {
                JsonObject j = e.getAsJsonObject();
                Server s = new Server();
                s.owner = UUID.fromString(j.get("owner").getAsString());
                s.ownerName = j.get("ownerName").getAsString();
                s.powered = j.get("powered").getAsBoolean();
                SERVERS.put(j.get("key").getAsString(), s);
            }
        } catch (IOException | RuntimeException ex) {
            TechCore.LOGGER.error("TechCore: TechNet-Daten konnten nicht gelesen werden", ex);
        }
    }

    private static void save() {
        if (server == null) {
            return;
        }
        JsonObject o = new JsonObject();
        JsonArray sites = new JsonArray();
        for (Site s : SITES.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("domain", s.domain);
            j.addProperty("owner", s.owner.toString());
            j.addProperty("ownerName", s.ownerName);
            j.addProperty("title", s.title);
            j.addProperty("visits", s.visits);
            j.addProperty("income", s.income);
            JsonObject pages = new JsonObject();
            s.pages.forEach(pages::addProperty);
            j.add("pages", pages);
            JsonArray g = new JsonArray();
            s.guestbook.forEach(g::add);
            j.add("guestbook", g);
            sites.add(j);
        }
        o.add("sites", sites);
        JsonArray servers = new JsonArray();
        for (Map.Entry<String, Server> e : SERVERS.entrySet()) {
            JsonObject j = new JsonObject();
            j.addProperty("key", e.getKey());
            j.addProperty("owner", e.getValue().owner.toString());
            j.addProperty("ownerName", e.getValue().ownerName);
            j.addProperty("powered", e.getValue().powered);
            servers.add(j);
        }
        o.add("servers", servers);
        try {
            Path f = file();
            Path tmp = f.resolveSibling("techcore_web.json.tmp");
            Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException ex) {
            TechCore.LOGGER.error("TechCore: TechNet-Daten konnten nicht gespeichert werden", ex);
        }
    }
}
