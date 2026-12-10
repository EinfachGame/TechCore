package de.einfachgame.kiezstory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Der Händler: TechCore-Maschinen und neue Wohnhäuser gegen Kiezmark. */
public class Shop implements Listener {

    public static class Offer {
        String id;
        int amount;
        int price;
        int chapter;
    }

    /** Merkt sich, welches Angebot in welchem Feld liegt. */
    static class Holder implements InventoryHolder {
        final Map<Integer, Offer> slots = new HashMap<>();
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final KiezStoryPlugin plugin;
    private final List<Offer> offers = new ArrayList<>();
    private final Map<String, Integer> unlock = new HashMap<>();

    public Shop(KiezStoryPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        offers.clear();
        unlock.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "shop.yml"));
        for (Map<?, ?> m : y.getMapList("angebote")) {
            Offer o = new Offer();
            o.id = String.valueOf(m.get("id"));
            o.amount = m.get("menge") instanceof Number n ? n.intValue() : 1;
            o.price = m.get("preis") instanceof Number n ? n.intValue() : 0;
            o.chapter = m.get("kapitel") instanceof Number n ? n.intValue() : 1;
            offers.add(o);
        }
        ConfigurationSection s = y.getConfigurationSection("freischaltung");
        if (s != null) {
            for (String key : s.getKeys(false)) {
                int chapter = Integer.parseInt(key);
                for (String id : s.getStringList(key)) {
                    unlock.put(id, chapter);
                }
            }
        }
    }

    /** true, wenn diese TechCore-Maschine im aktuellen Kapitel noch gesperrt ist. */
    public boolean locked(String techcoreId, PlayerData d) {
        Integer need = unlock.get(techcoreId);
        return need != null && need > d.chapter;
    }

    public int unlockChapter(String techcoreId) {
        return unlock.getOrDefault(techcoreId, 1);
    }

    public int neubauPrice(PlayerData d) {
        return plugin.getConfig().getInt("neubau-preis", 400)
                + plugin.getConfig().getInt("neubau-preis-anstieg", 150) * d.neubauten;
    }

    public void open(Player p) {
        PlayerData d = plugin.store().get(p);
        Holder h = new Holder();
        h.inv = Bukkit.createInventory(h, 54, Msg.c("<dark_gray>Händler <gray>– <gold>" + d.kiezmark + " Kiezmark"));
        int slot = 0;
        for (Offer o : offers) {
            if (slot >= 45 || o.chapter > d.chapter + 1) {
                continue;
            }
            ItemStack icon = icon(o, d);
            if (icon == null) {
                continue;
            }
            h.inv.setItem(slot, icon);
            if (o.chapter <= d.chapter) {
                h.slots.put(slot, o);
            }
            slot++;
        }
        ItemStack info = new ItemStack(Material.SUNFLOWER);
        ItemMeta meta = info.getItemMeta();
        meta.displayName(Msg.c("<gold>Kontostand: " + d.kiezmark + " Kiezmark").decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Msg.c("<gray>Einwohner: <white>" + d.residents).decoration(TextDecoration.ITALIC, false),
                Msg.c("<gray>Steuern gesamt: <white>" + d.taxTotal).decoration(TextDecoration.ITALIC, false)));
        info.setItemMeta(meta);
        h.inv.setItem(49, info);
        p.openInventory(h.inv);
    }

    private ItemStack icon(Offer o, PlayerData d) {
        boolean open = o.chapter <= d.chapter;
        ItemStack icon;
        int price = o.price;
        List<Component> lore = new ArrayList<>();
        if ("HAUSANSCHLUSS".equals(o.id)) {
            icon = plugin.anschlussItem(1);
            lore.add(gray("Für dein selbst gebautes Gebäude."));
            lore.add(gray("Platzieren, Kabel anlegen – fertig."));
            lore.add(gray("Redstone-Lampen im Umkreis gehen mit an."));
        } else if ("NEUBAU".equals(o.id)) {
            icon = new ItemStack(Material.POLISHED_BLACKSTONE_BRICKS);
            price = neubauPrice(d);
            ItemMeta m = icon.getItemMeta();
            m.displayName(Msg.c("<yellow>Neuer Wohnturm").decoration(TextDecoration.ITALIC, false));
            icon.setItemMeta(m);
            int free = TownBuilder.lots(d.plot).size() - d.lotsUsed;
            lore.add(gray("Wird sofort auf dem nächsten"));
            lore.add(gray("freien Bauplatz gebaut."));
            lore.add(gray("Freie Bauplätze: " + free));
        } else {
            icon = TechCoreBridge.item(o.id, Math.max(1, Math.min(64, o.amount)));
            if (icon == null) {
                plugin.getLogger().warning("Shop: Gegenstand nicht gefunden: " + o.id);
                return null;
            }
            icon = icon.clone();
        }
        if (!open) {
            ItemStack locked = new ItemStack(Material.GRAY_DYE);
            ItemMeta lm = locked.getItemMeta();
            lm.displayName(Msg.c("<gray>???").decoration(TextDecoration.ITALIC, false));
            lm.lore(List.of(Msg.c("<red>Ab Kapitel " + o.chapter).decoration(TextDecoration.ITALIC, false)));
            locked.setItemMeta(lm);
            return locked;
        }
        ItemMeta meta = icon.getItemMeta();
        List<Component> old = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        old.addAll(lore);
        old.add(Component.empty());
        old.add(Msg.c("<gray>Menge: <white>" + o.amount).decoration(TextDecoration.ITALIC, false));
        old.add(Msg.c((d.kiezmark >= price ? "<green>" : "<red>") + "Preis: " + price + " Kiezmark")
                .decoration(TextDecoration.ITALIC, false));
        old.add(Msg.c("<yellow>Klick zum Kaufen").decoration(TextDecoration.ITALIC, false));
        meta.lore(old);
        icon.setItemMeta(meta);
        return icon;
    }

    private static Component gray(String s) {
        return Msg.c("<gray>" + s).decoration(TextDecoration.ITALIC, false);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) {
            return;
        }
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        Offer o = h.slots.get(e.getRawSlot());
        if (o == null) {
            return;
        }
        PlayerData d = plugin.store().get(p);
        if ("NEUBAU".equals(o.id)) {
            buyHouse(p, d);
        } else if ("HAUSANSCHLUSS".equals(o.id)) {
            if (d.kiezmark < o.price) {
                Msg.send(p, "<red>Dafür hast du nicht genug Kiezmark.");
                return;
            }
            d.kiezmark -= o.price;
            p.getInventory().addItem(plugin.anschlussItem(o.amount)).values().forEach(rest -> p.getWorld().dropItem(p.getLocation(), rest));
            Msg.send(p, "<green>Gekauft: Hausanschluss.</green> <gray>Stell ihn an dein selbst gebautes Gebäude und leg ein Kabel dran.");
        } else {
            if (d.kiezmark < o.price) {
                Msg.send(p, "<red>Dafür hast du nicht genug Kiezmark.");
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            ItemStack stack = TechCoreBridge.item(o.id, o.amount);
            if (stack == null) {
                return;
            }
            d.kiezmark -= o.price;
            p.getInventory().addItem(stack).values().forEach(rest -> p.getWorld().dropItem(p.getLocation(), rest));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
            Msg.send(p, "<green>Gekauft:</green> <white>" + o.amount + "x " + QuestManager.plainName(stack)
                    + "</white> <gray>für <gold>" + o.price + " Kiezmark");
        }
        plugin.store().save(d);
        Bukkit.getScheduler().runTask(plugin, () -> open(p));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) {
            e.setCancelled(true);
        }
    }

    private void buyHouse(Player p, PlayerData d) {
        List<House> lots = TownBuilder.lots(d.plot);
        if (d.lotsUsed >= lots.size()) {
            Msg.send(p, "<red>Alle Bauplätze sind schon bebaut – bau dir auf einer freien Baufläche selbst etwas!");
            return;
        }
        int price = neubauPrice(d);
        if (d.kiezmark < price) {
            Msg.send(p, "<red>Ein neuer Wohnturm kostet " + price + " Kiezmark.");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        d.kiezmark -= price;
        House h = lots.get(d.lotsUsed);
        d.lotsUsed++;
        d.neubauten++;
        TownBuilder.buildHouse(plugin.kiezWorld(), h, new Random());
        d.houses.add(h);
        plugin.city().marker(plugin.kiezWorld(), h);
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.2f);
        Msg.send(p, "<green>Neuer Wohnturm gebaut!</green> <gray>Schließ ihn noch an den Strom an (Hausanschluss vorne rechts).");
        Msg.send(p, "<gray>Position: <white>" + h.ax + " / " + h.ay + " / " + h.az + "</white> – oder <white>/kiez anschluss");
    }
}
