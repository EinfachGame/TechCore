package de.einfachgame.techcore.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import de.einfachgame.techcore.TechCore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Die Wirtschaft: Kontostände in Groschen, Kontoauszüge, der Marktplatz (TechBay) und die Liste der Zähler-Verträge.
 * Alles liegt in der Welt in der Datei "techcore_economy.json" und wird beim Ändern (gesammelt alle 5 Sekunden)
 * und beim Beenden gespeichert. Nur der Server rechnet; Spieler sehen ihre Daten über Handy oder PC.
 */
public final class Economy {

    public static final int MAX_HISTORY = 30;
    public static final int MAX_LISTINGS_PER_PLAYER = 20;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Ein Angebot auf dem Marktplatz. Der Gegenstand liegt beim Server, bis er verkauft oder zurückgenommen wird. */
    public static final class Listing {
        public int id;
        public UUID seller;
        public String sellerName;
        public String itemJson;
        public String displayName;
        public int count;
        public long price;
        public long created;
    }

    /** Ein laufender Zähler-Vertrag (wird von den geladenen Zählern laufend gemeldet, nicht gespeichert). */
    public record Contract(String key, boolean water, UUID owner, String ownerName, UUID customer, String customerName,
                           int price, long used, long paid, String status) {
    }

    private static final Map<UUID, Long> BALANCE = new HashMap<>();
    private static final Map<UUID, String> NAMES = new HashMap<>();
    private static final Map<UUID, List<String>> HISTORY = new HashMap<>();
    private static final Map<Integer, Listing> LISTINGS = new LinkedHashMap<>();
    private static final Map<String, Contract> CONTRACTS = new HashMap<>();
    private static final Map<String, Long> CONTRACT_SEEN = new HashMap<>();
    private static int nextId = 1;
    private static boolean dirty;
    private static MinecraftServer server;

    private Economy() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            load();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            BALANCE.clear();
            NAMES.clear();
            HISTORY.clear();
            LISTINGS.clear();
            CONTRACTS.clear();
            CONTRACT_SEEN.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (dirty && s.getTickCount() % 100 == 0) {
                save();
            }
            if (s.getTickCount() % 100 == 0) {
                long now = s.getTickCount();
                CONTRACT_SEEN.entrySet().removeIf(e -> now - e.getValue() > 200 && CONTRACTS.remove(e.getKey()) != null);
            }
        });
    }

    // ------------------------------------------------------------------ Konten

    public static long balance(UUID player) {
        return BALANCE.getOrDefault(player, 0L);
    }

    public static void rememberName(UUID player, String name) {
        if (!name.equals(NAMES.get(player))) {
            NAMES.put(player, name);
            dirty = true;
        }
    }

    public static String nameOf(UUID player) {
        return NAMES.getOrDefault(player, "?");
    }

    public static UUID byName(String name) {
        for (Map.Entry<UUID, String> e : NAMES.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Bucht einen Betrag (positiv oder negativ) mit Text auf den Kontoauszug. Kein Kontostand unter 0. */
    public static boolean add(UUID player, long amount, String text) {
        long now = balance(player);
        if (now + amount < 0) {
            return false;
        }
        BALANCE.put(player, now + amount);
        List<String> h = HISTORY.computeIfAbsent(player, k -> new ArrayList<>());
        h.add((amount >= 0 ? "+" : "") + amount + " G  " + text);
        while (h.size() > MAX_HISTORY) {
            h.remove(0);
        }
        dirty = true;
        return true;
    }

    /** Überweisung. Klappt nur, wenn genug Geld da ist. */
    public static boolean transfer(UUID from, UUID to, long amount, String textFrom, String textTo) {
        if (amount <= 0 || from.equals(to) || balance(from) < amount) {
            return false;
        }
        add(from, -amount, textFrom);
        add(to, amount, textTo);
        return true;
    }

    public static List<String> history(UUID player) {
        return HISTORY.getOrDefault(player, List.of());
    }

    // ------------------------------------------------------------------ Erze einzahlen

    private static final Map<String, Integer> VALUES = new LinkedHashMap<>();

    static {
        String[][] table = {
                {"coal", "1"}, {"charcoal", "1"}, {"redstone", "1"}, {"quartz", "2"}, {"amethyst_shard", "2"},
                {"lapis_lazuli", "2"}, {"raw_copper", "2"}, {"copper_ingot", "2"}, {"raw_iron", "5"},
                {"iron_ingot", "5"}, {"raw_gold", "10"}, {"gold_ingot", "10"}, {"emerald", "25"}, {"diamond", "40"},
                {"netherite_scrap", "60"}, {"ancient_debris", "60"}, {"netherite_ingot", "250"},
                {"coal_ore", "1"}, {"deepslate_coal_ore", "1"}, {"copper_ore", "4"}, {"deepslate_copper_ore", "4"},
                {"iron_ore", "5"}, {"deepslate_iron_ore", "5"}, {"gold_ore", "10"}, {"deepslate_gold_ore", "10"},
                {"nether_gold_ore", "3"}, {"nether_quartz_ore", "2"}, {"redstone_ore", "4"},
                {"deepslate_redstone_ore", "4"}, {"lapis_ore", "8"}, {"deepslate_lapis_ore", "8"},
                {"emerald_ore", "25"}, {"deepslate_emerald_ore", "25"}, {"diamond_ore", "40"},
                {"deepslate_diamond_ore", "40"}, {"coal_block", "9"}, {"iron_block", "45"}, {"gold_block", "90"},
                {"diamond_block", "360"}, {"emerald_block", "225"}, {"lapis_block", "18"}, {"redstone_block", "9"},
                {"raw_iron_block", "45"}, {"raw_gold_block", "90"}, {"raw_copper_block", "18"},
                {"netherite_block", "2250"}};
        for (String[] row : table) {
            VALUES.put(row[0], Integer.parseInt(row[1]));
        }
    }

    /** Wert eines Gegenstands in Groschen (0 = nimmt der Bankautomat nicht). */
    public static int valueOf(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!"minecraft".equals(id.getNamespace())) {
            return 0;
        }
        return VALUES.getOrDefault(id.getPath(), 0);
    }

    public static Map<String, Integer> values() {
        return VALUES;
    }

    // ------------------------------------------------------------------ Marktplatz

    public static Listing sell(UUID seller, String sellerName, ItemStack stack, long price) {
        int mine = 0;
        for (Listing l : LISTINGS.values()) {
            if (l.seller.equals(seller)) {
                mine++;
            }
        }
        if (mine >= MAX_LISTINGS_PER_PLAYER || stack.isEmpty() || price <= 0 || server == null) {
            return null;
        }
        JsonElement json = ItemStack.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()),
                stack).result().orElse(null);
        if (json == null) {
            return null;
        }
        Listing l = new Listing();
        l.id = nextId++;
        l.seller = seller;
        l.sellerName = sellerName;
        l.itemJson = json.toString();
        l.displayName = stack.getHoverName().getString();
        l.count = stack.getCount();
        l.price = price;
        l.created = System.currentTimeMillis();
        LISTINGS.put(l.id, l);
        dirty = true;
        return l;
    }

    public static Listing listing(int id) {
        return LISTINGS.get(id);
    }

    /** Nimmt ein Angebot heraus und gibt den Gegenstand zurück (zum Kaufen oder Zurücknehmen). */
    public static ItemStack take(int id) {
        Listing l = LISTINGS.remove(id);
        if (l == null || server == null) {
            return ItemStack.EMPTY;
        }
        dirty = true;
        return ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()),
                JsonParser.parseString(l.itemJson)).result().orElse(ItemStack.EMPTY);
    }

    public static List<Listing> listings() {
        return new ArrayList<>(LISTINGS.values());
    }

    // ------------------------------------------------------------------ Verträge

    public static void reportContract(Contract c, long tick) {
        CONTRACTS.put(c.key(), c);
        CONTRACT_SEEN.put(c.key(), tick);
    }

    public static void removeContract(String key) {
        CONTRACTS.remove(key);
        CONTRACT_SEEN.remove(key);
    }

    public static Contract contract(String key) {
        return CONTRACTS.get(key);
    }

    // ------------------------------------------------------------------ Daten für Handy/PC

    /** Alles, was die Bank-, Markt- und Zähler-Apps eines Spielers brauchen, als JSON-Text. */
    public static String clientJson(UUID player) {
        JsonObject o = new JsonObject();
        o.addProperty("balance", balance(player));
        JsonArray h = new JsonArray();
        List<String> hist = history(player);
        for (int i = hist.size() - 1; i >= 0; i--) {
            h.add(hist.get(i));
        }
        o.add("history", h);
        JsonArray ls = new JsonArray();
        for (Listing l : LISTINGS.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", l.id);
            j.addProperty("seller", l.sellerName);
            j.addProperty("name", l.displayName);
            j.addProperty("count", l.count);
            j.addProperty("price", l.price);
            j.addProperty("mine", l.seller.equals(player));
            ls.add(j);
        }
        o.add("listings", ls);
        JsonArray cs = new JsonArray();
        for (Contract c : CONTRACTS.values()) {
            if (!player.equals(c.owner()) && !player.equals(c.customer())) {
                continue;
            }
            JsonObject j = new JsonObject();
            j.addProperty("key", c.key());
            j.addProperty("water", c.water());
            j.addProperty("owner", c.ownerName());
            j.addProperty("customer", c.customerName());
            j.addProperty("price", c.price());
            j.addProperty("used", c.used());
            j.addProperty("paid", c.paid());
            j.addProperty("status", c.status());
            j.addProperty("mineAsOwner", player.equals(c.owner()));
            cs.add(j);
        }
        o.add("contracts", cs);
        JsonArray rates = new JsonArray();
        for (Map.Entry<String, Integer> e : VALUES.entrySet()) {
            JsonArray r = new JsonArray();
            r.add(e.getKey());
            r.add(e.getValue());
            rates.add(r);
        }
        o.add("rates", rates);
        String s = o.toString();
        if (s.length() > 30000) { // sehr volle Märkte: Kontoauszug kürzen
            o.add("history", new JsonArray());
            s = o.toString();
        }
        return s;
    }

    // ------------------------------------------------------------------ Speichern

    private static Path file() {
        return server.getWorldPath(LevelResource.ROOT).resolve("techcore_economy.json");
    }

    private static void load() {
        BALANCE.clear();
        NAMES.clear();
        HISTORY.clear();
        LISTINGS.clear();
        nextId = 1;
        Path f = file();
        if (!Files.exists(f)) {
            return;
        }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            nextId = o.has("nextId") ? o.get("nextId").getAsInt() : 1;
            for (JsonElement e : o.getAsJsonArray("accounts")) {
                JsonObject a = e.getAsJsonObject();
                UUID id = UUID.fromString(a.get("uuid").getAsString());
                BALANCE.put(id, a.get("balance").getAsLong());
                NAMES.put(id, a.get("name").getAsString());
                List<String> h = new ArrayList<>();
                for (JsonElement x : a.getAsJsonArray("history")) {
                    h.add(x.getAsString());
                }
                HISTORY.put(id, h);
            }
            for (JsonElement e : o.getAsJsonArray("listings")) {
                Listing l = GSON.fromJson(e, Listing.class);
                LISTINGS.put(l.id, l);
                nextId = Math.max(nextId, l.id + 1);
            }
        } catch (IOException | RuntimeException ex) {
            TechCore.LOGGER.error("TechCore: Wirtschaftsdaten konnten nicht gelesen werden", ex);
        }
    }

    private static void save() {
        if (server == null) {
            return;
        }
        JsonObject o = new JsonObject();
        o.addProperty("nextId", nextId);
        JsonArray accounts = new JsonArray();
        java.util.Set<UUID> ids = new java.util.HashSet<>(BALANCE.keySet());
        ids.addAll(NAMES.keySet());
        for (UUID id : ids) {
            JsonObject a = new JsonObject();
            a.addProperty("uuid", id.toString());
            a.addProperty("name", NAMES.getOrDefault(id, "?"));
            a.addProperty("balance", BALANCE.getOrDefault(id, 0L));
            JsonArray h = new JsonArray();
            for (String s : HISTORY.getOrDefault(id, List.of())) {
                h.add(s);
            }
            a.add("history", h);
            accounts.add(a);
        }
        o.add("accounts", accounts);
        o.add("listings", GSON.toJsonTree(new ArrayList<>(LISTINGS.values())));
        try {
            Path f = file();
            Path tmp = f.resolveSibling("techcore_economy.json.tmp");
            Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
            Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException ex) {
            TechCore.LOGGER.error("TechCore: Wirtschaftsdaten konnten nicht gespeichert werden", ex);
        }
    }
}
