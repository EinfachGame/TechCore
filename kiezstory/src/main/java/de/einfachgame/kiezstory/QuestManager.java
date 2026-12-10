package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.tile.Tile;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Kapitel und Aufträge aus quests.yml: Fortschritt prüfen, belohnen, weiterschalten. */
public class QuestManager {

    public enum Type { GESPRAECH, AUFSTELLEN, LAUFEN, HAEUSER, EINWOHNER, NEUBAU, EIGENBAU, LIEFERN }

    public static class Quest {
        String id;
        Type type;
        String title;
        int target;
        int reward;
        String machine;
        Material material;
        List<String> text = new ArrayList<>();
        List<String> gifts = new ArrayList<>();
    }

    public static class Chapter {
        int number;
        String name;
        int bonus;
        List<Quest> quests = new ArrayList<>();
        List<String> outro = new ArrayList<>();
    }

    private final KiezStoryPlugin plugin;
    private final Map<Integer, Chapter> chapters = new TreeMap<>();

    public QuestManager(KiezStoryPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        chapters.clear();
        File f = new File(plugin.getDataFolder(), "quests.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection all = y.getConfigurationSection("kapitel");
        if (all == null) {
            plugin.getLogger().warning("quests.yml enthält keine Kapitel!");
            return;
        }
        for (String key : all.getKeys(false)) {
            ConfigurationSection s = all.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            Chapter c = new Chapter();
            c.number = Integer.parseInt(key);
            c.name = s.getString("name", "Kapitel " + key);
            c.bonus = s.getInt("bonus", 0);
            c.outro = s.getStringList("abschluss");
            for (Map<?, ?> m : s.getMapList("auftraege")) {
                Quest q = new Quest();
                q.id = String.valueOf(m.get("id"));
                try {
                    q.type = Type.valueOf(String.valueOf(m.get("typ")).toUpperCase());
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Unbekannter Auftrags-Typ bei " + q.id + ": " + m.get("typ"));
                    continue;
                }
                q.title = String.valueOf(m.get("titel"));
                q.target = m.get("ziel") instanceof Number n ? n.intValue() : 1;
                q.reward = m.get("belohnung") instanceof Number n ? n.intValue() : 0;
                q.machine = m.get("maschine") == null ? null : String.valueOf(m.get("maschine"));
                if (m.get("material") != null) {
                    q.material = Material.matchMaterial(String.valueOf(m.get("material")));
                }
                if (m.get("text") instanceof List<?> list) {
                    list.forEach(o -> q.text.add(String.valueOf(o)));
                }
                if (m.get("geschenk") instanceof List<?> list) {
                    list.forEach(o -> q.gifts.add(String.valueOf(o)));
                }
                c.quests.add(q);
            }
            chapters.put(c.number, c);
        }
        plugin.getLogger().info(chapters.size() + " Kapitel geladen.");
    }

    public Chapter chapter(int n) {
        return chapters.get(n);
    }

    public Quest current(PlayerData d) {
        Chapter c = chapters.get(d.chapter);
        if (c == null || d.quest >= c.quests.size()) {
            return null;
        }
        return c.quests.get(d.quest);
    }

    public String chapterName(PlayerData d) {
        Chapter c = chapters.get(d.chapter);
        return c == null ? "Fortsetzung folgt" : c.name;
    }

    /** Aktueller Fortschritt des Auftrags. */
    public int progress(Player p, PlayerData d, Quest q) {
        World w = plugin.kiezWorld();
        switch (q.type) {
            case AUFSTELLEN, LAUFEN -> {
                int count = 0;
                for (Tile t : TechCoreBridge.tilesInPlot(w, d.plot)) {
                    if (q.machine != null && q.machine.equals(TechCoreBridge.idOf(t))) {
                        if (q.type == Type.AUFSTELLEN || t.energy() > 0) {
                            count++;
                        }
                    }
                }
                return count;
            }
            case HAEUSER -> {
                return d.powered;
            }
            case EINWOHNER -> {
                return d.residents;
            }
            case NEUBAU -> {
                return d.neubauten;
            }
            case EIGENBAU -> {
                return d.customPowered;
            }
            default -> {
                return d.progress;
            }
        }
    }

    /** Zeigt den Auftragstext und verteilt Geschenke, falls noch nicht geschehen. */
    public void start(Player p, PlayerData d) {
        Quest q = current(d);
        if (q == null || d.questStarted) {
            return;
        }
        if (q.type == Type.GESPRAECH) {
            Msg.send(p, "<yellow>Neuer Auftrag:</yellow> <white>" + q.title + "</white> <gray>(Rechtsklick auf Otto vor den Kiez-Werken)</gray>");
            return; // Text und Geschenke gibt es beim Gespräch
        }
        d.questStarted = true;
        Msg.send(p, "<yellow>Neuer Auftrag:</yellow> <white>" + q.title);
        q.text.forEach(line -> Msg.otto(p, line));
        giveGifts(p, q);
    }

    private void giveGifts(Player p, Quest q) {
        for (String g : q.gifts) {
            String[] parts = g.split(":");
            String id;
            int amount = 1;
            if (g.startsWith("minecraft:")) {
                id = parts[0] + ":" + parts[1];
                if (parts.length > 2) {
                    amount = parseInt(parts[2]);
                }
            } else {
                id = parts[0];
                if (parts.length > 1) {
                    amount = parseInt(parts[1]);
                }
            }
            ItemStack stack = TechCoreBridge.item(id, amount);
            if (stack == null) {
                plugin.getLogger().warning("Geschenk nicht gefunden: " + g);
                continue;
            }
            p.getInventory().addItem(stack).values().forEach(rest -> p.getWorld().dropItem(p.getLocation(), rest));
            Msg.send(p, "<green>Du hast bekommen:</green> <white>" + amount + "x " + plainName(stack));
        }
    }

    /** Rechtsklick auf Otto. */
    public void talk(Player p, PlayerData d) {
        Quest q = current(d);
        if (q == null) {
            Msg.otto(p, "Du hast alles geschafft, was ich mir vorgenommen hatte. Neue Kapitel kommen bald!");
            return;
        }
        if (q.type == Type.GESPRAECH) {
            d.questStarted = true;
            q.text.forEach(line -> Msg.otto(p, line));
            giveGifts(p, q);
            d.progress = q.target;
            check(p, d);
            return;
        }
        if (q.type == Type.LIEFERN && q.material != null) {
            int need = q.target - d.progress;
            int removed = 0;
            ItemStack[] contents = p.getInventory().getStorageContents();
            for (int i = 0; i < contents.length && removed < need; i++) {
                ItemStack s = contents[i];
                if (s == null || s.getType() != q.material || TechCoreBridge.idOf(s) != null) {
                    continue;
                }
                int take = Math.min(need - removed, s.getAmount());
                s.setAmount(s.getAmount() - take);
                removed += take;
            }
            p.getInventory().setStorageContents(contents);
            if (removed > 0) {
                d.progress += removed;
                Msg.otto(p, "Danke! " + removed + " abgegeben – noch " + Math.max(0, q.target - d.progress) + " fehlen.");
                check(p, d);
            } else {
                Msg.otto(p, "Bring mir bitte " + (q.target - d.progress) + " " + q.material.name().toLowerCase().replace('_', ' ') + ".");
            }
            return;
        }
        // sonst den aktuellen Auftrag noch einmal erklären
        Msg.send(p, "<yellow>Auftrag:</yellow> <white>" + q.title + "</white> <gray>(" + progress(p, d, q) + "/" + q.target + ")");
        q.text.forEach(line -> Msg.otto(p, line));
    }

    /** Prüft, ob der aktuelle Auftrag erfüllt ist, und schaltet weiter. */
    public void check(Player p, PlayerData d) {
        Quest q = current(d);
        if (q == null) {
            return;
        }
        if (q.type != Type.GESPRAECH) {
            start(p, d);
        }
        if (progress(p, d, q) < q.target) {
            return;
        }
        // Auftrag geschafft
        d.kiezmark += q.reward;
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        Msg.send(p, "<green>Auftrag geschafft:</green> <white>" + q.title + "</white> <gold>+" + q.reward + " Kiezmark");
        d.quest++;
        d.progress = 0;
        d.questStarted = false;

        Chapter c = chapters.get(d.chapter);
        if (c != null && d.quest >= c.quests.size()) {
            d.kiezmark += c.bonus;
            p.showTitle(Title.title(Msg.c("<gold>Kapitel " + c.number + " geschafft!"),
                    Msg.c("<yellow>" + c.name + " <gray>– Bonus: <gold>" + c.bonus + " Kiezmark"),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            c.outro.forEach(line -> Msg.otto(p, line));
            d.chapter++;
            d.quest = 0;
            Chapter next = chapters.get(d.chapter);
            if (next != null) {
                Msg.send(p, "<gold>Kapitel " + next.number + ": " + next.name + "</gold> <gray>– im Shop gibt es neue Technik!");
            }
        }
        plugin.store().save(d);
        start(p, d);
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    static String plainName(ItemStack s) {
        if (s.hasItemMeta() && s.getItemMeta().hasDisplayName()) {
            return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(s.getItemMeta().displayName());
        }
        return s.getType().name().toLowerCase().replace('_', ' ');
    }
}
