package de.einfachgame.kiezstory;

import de.einfachgame.kiezstory.map.CityLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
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

/**
 * Ottos Kiosk – der Shop des Story-Modus (Baustein KiezShop, zusammengeführt mit dem alten Händler).
 *
 * Waren kommen aus shop.yml:
 *  - "angebote": TechCore-Maschinen, Minecraft-Gegenstände, NEUBAU (neuer Wohnturm) und HAUSANSCHLUSS
 *  - "waren": freie Waren wie im KiezShop-Baustein, beim Kauf laufen Konsolen-Befehle (%spieler%)
 * Bezahlt wird mit Kiezmark vom TechCore-Konto, das Kapitel kommt aus dem Spielstand.
 *
 * Oberfläche: 28 Waren pro Seite, Blättern, Kontostand, Kauf-Bestätigung. Mit dem Kiez-Ressourcenpaket
 * hat das Fenster einen eigenen Hintergrund (Schrift kiez:shop), ohne Paket normale Truhen-Optik.
 */
public class Shop implements Listener {
   private static final Key FONT = Key.key("kiez", "shop");
   private static final String BACK_8 = "";
   private static final String BACK_169 = "";
   private static final String IMG_SHOP = "";
   private static final String IMG_BUY = "";
   static final int[] WARE_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
   static final int SLOT_INFO = 4;
   static final int SLOT_BACK = 45;
   static final int SLOT_ACCOUNT = 49;
   static final int SLOT_NEXT = 53;
   static final int SLOT_WARE = 22;
   static final int SLOT_PRICE = 31;
   static final int[] SLOTS_BUY = {37, 38, 39};
   static final int[] SLOTS_CANCEL = {41, 42, 43};
   private final KiezStoryPlugin plugin;
   private final List<Offer> offers = new ArrayList<>();
   private final Map<String, Integer> unlock = new HashMap<>();
   private boolean showLocked = true;
   /** Hat dieser Spieler das Kiez-Ressourcenpaket (Hintergrundbilder)? Setzt das Dashboard. */
   private Predicate<Player> hasPack = p -> false;

   public Shop(KiezStoryPlugin plugin) {
      this.plugin = plugin;
      this.load();
   }

   public void packCheck(Predicate<Player> check) {
      this.hasPack = check == null ? p -> false : check;
   }

   private static int num(Object o, int def) {
      return o instanceof Number n ? n.intValue() : def;
   }

   public void load() {
      this.offers.clear();
      this.unlock.clear();
      YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(this.plugin.getDataFolder(), "shop.yml"));
      this.showLocked = y.getBoolean("gesperrte-anzeigen", true);

      for (Map<?, ?> m : y.getMapList("angebote")) {
         Offer o = new Offer();
         o.id = String.valueOf(m.get("id"));
         o.amount = num(m.get("menge"), 1);
         o.price = num(m.get("preis"), 0);
         o.chapter = num(m.get("kapitel"), 1);
         this.offers.add(o);
      }

      ConfigurationSection waren = y.getConfigurationSection("waren");
      if (waren != null) {
         for (String key : waren.getKeys(false)) {
            ConfigurationSection w = waren.getConfigurationSection(key);
            if (w == null) {
               continue;
            }

            Offer o = new Offer();
            o.id = "WARE:" + key;
            o.name = w.getString("name", key);
            Material sym = Material.matchMaterial(w.getString("symbol", "STONE"));
            o.symbol = sym == null || !sym.isItem() ? Material.STONE : sym;
            o.model = w.getString("item_model", "");
            o.price = Math.max(0, w.getInt("preis", 0));
            o.chapter = Math.max(1, w.getInt("kapitel", 1));
            o.amount = 1;
            o.lore = w.getStringList("beschreibung");
            o.commands = w.getStringList("befehle");
            this.offers.add(o);
         }
      }

      ConfigurationSection s = y.getConfigurationSection("freischaltung");
      if (s != null) {
         for (String key : s.getKeys(false)) {
            try {
               int chapter = Integer.parseInt(key);
               for (String id : s.getStringList(key)) {
                  this.unlock.put(id, chapter);
               }
            } catch (NumberFormatException e) {
               this.plugin.getLogger().warning("shop.yml: freischaltung." + key + " ist keine Zahl.");
            }
         }
      }

   }

   public boolean locked(String techcoreId, PlayerData d) {
      Integer need = this.unlock.get(techcoreId);
      return need != null && need > d.chapter;
   }

   public int unlockChapter(String techcoreId) {
      return this.unlock.getOrDefault(techcoreId, 1);
   }

   public int neubauPrice(PlayerData d) {
      return this.plugin.getConfig().getInt("neubau-preis", 400) + this.plugin.getConfig().getInt("neubau-preis-anstieg", 150) * d.neubauten;
   }

   // ---------------- Fenster ----------------

   private Component title(Player p, String img, String text) {
      Component t = Component.text(text, NamedTextColor.DARK_GRAY);
      if (!this.hasPack.test(p)) {
         return t;
      }

      Component bg = Component.text(BACK_8 + img + BACK_169).font(FONT).color(NamedTextColor.WHITE);
      return Component.empty().append(bg).append(t);
   }

   public void open(Player p) {
      this.openPage(p, 0);
   }

   public void openPage(Player p, int page) {
      PlayerData d = this.plugin.store().get(p);
      List<Offer> visible = new ArrayList<>();
      for (Offer o : this.offers) {
         if (o.chapter <= d.chapter || this.showLocked) {
            visible.add(o);
         }
      }

      int per = WARE_SLOTS.length;
      int pages = Math.max(1, (visible.size() + per - 1) / per);
      page = Math.max(0, Math.min(page, pages - 1));
      Page h = new Page(page);
      h.inv = Bukkit.createInventory(h, 54, this.title(p, IMG_SHOP, this.plugin.getConfig().getString("kiosk-name", "Ottos Kiosk")));
      int start = page * per;
      for (int i = 0; i < per && start + i < visible.size(); i++) {
         Offer o = visible.get(start + i);
         ItemStack icon = o.chapter <= d.chapter ? this.icon(o, d, true) : this.lockedIcon(o);
         if (icon == null) {
            continue;
         }

         h.inv.setItem(WARE_SLOTS[i], icon);
         h.shown.put(WARE_SLOTS[i], o);
      }

      h.inv.setItem(SLOT_INFO, button(Material.PAPER, "kiez:info", "<aqua>" + this.plugin.getConfig().getString("kiosk-name", "Ottos Kiosk"),
         List.of("<gray>Dein Kapitel: <white>" + d.chapter, "<gray>Seite <white>" + (page + 1) + "/" + pages, "<dark_gray>Klick auf eine Ware zum Kaufen.")));
      h.inv.setItem(SLOT_ACCOUNT, this.accountIcon(d));
      if (page > 0) {
         h.inv.setItem(SLOT_BACK, button(Material.ARROW, "kiez:pfeil_links", "<aqua>Vorherige Seite", List.of()));
      }

      if (page < pages - 1) {
         h.inv.setItem(SLOT_NEXT, button(Material.ARROW, "kiez:pfeil_rechts", "<aqua>Nächste Seite", List.of()));
      }

      p.openInventory(h.inv);
   }

   private void openBuy(Player p, Offer o, int fromPage) {
      PlayerData d = this.plugin.store().get(p);
      Buy h = new Buy(o, fromPage);
      // Angezeigter Wohnturm-Preis gilt, solange das Fenster offen ist (Preisgarantie wie in der KiezCraft-Fassung).
      h.price = "NEUBAU".equals(o.id) ? this.neubauPrice(d) : o.price;
      h.inv = Bukkit.createInventory(h, 54, this.title(p, IMG_BUY, "Kaufen: " + this.plainName(o, d)));
      h.inv.setItem(SLOT_WARE, this.icon(o, d, false));
      long have = TechCoreBridge.kiezmark(d.uuid);
      h.inv.setItem(SLOT_PRICE, button(Material.GOLD_NUGGET, "kiez:kiezmark", "<yellow>Preis: " + h.price + " Kiezmark",
         List.of("<gray>Dein Kontostand: " + (have >= h.price ? "<green>" : "<red>") + have + " Kiezmark")));
      ItemStack buy = button(Material.LIME_STAINED_GLASS_PANE, "kiez:leer", "<green><bold>Kaufen", List.of("<gray>" + h.price + " Kiezmark bezahlen"));
      ItemStack cancel = button(Material.RED_STAINED_GLASS_PANE, "kiez:leer", "<red><bold>Abbrechen", List.of("<gray>Zurück zum Kiosk"));
      for (int s : SLOTS_BUY) {
         h.inv.setItem(s, buy);
      }

      for (int s : SLOTS_CANCEL) {
         h.inv.setItem(s, cancel);
      }

      p.openInventory(h.inv);
   }

   // ---------------- Symbole ----------------

   private String plainName(Offer o, PlayerData d) {
      if ("NEUBAU".equals(o.id)) {
         return "Neuer Wohnturm";
      } else if ("HAUSANSCHLUSS".equals(o.id)) {
         return "Hausanschluss";
      } else if (o.id.startsWith("WARE:")) {
         return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(Msg.c(o.name));
      } else {
         ItemStack s = TechCoreBridge.item(o.id, 1);
         return s == null ? o.id : o.amount + "x " + QuestManager.plainName(s);
      }
   }

   private ItemStack icon(Offer o, PlayerData d, boolean clickHint) {
      int price = o.price;
      List<Component> lore = new ArrayList<>();
      ItemStack icon;
      if ("HAUSANSCHLUSS".equals(o.id)) {
         icon = this.plugin.anschlussItem(1);
         lore.add(gray("Für dein selbst gebautes Gebäude."));
         lore.add(gray("Platzieren, Kabel anlegen – fertig."));
         lore.add(gray("Redstone-Lampen im Umkreis gehen mit an."));
      } else if ("NEUBAU".equals(o.id)) {
         icon = new ItemStack(Material.POLISHED_BLACKSTONE_BRICKS);
         price = this.neubauPrice(d);
         ItemMeta m = icon.getItemMeta();
         m.displayName(Msg.c("<yellow>Neuer Wohnturm").decoration(TextDecoration.ITALIC, false));
         icon.setItemMeta(m);
         lore.add(gray("Wird sofort auf dem nächsten"));
         lore.add(gray("freien Bauplatz gebaut."));
         lore.add(gray("Bauplätze ohne Turm: " + this.plugin.plan().lotsWithoutTower(d)));
      } else if (o.id.startsWith("WARE:")) {
         icon = button(o.symbol, o.model, o.name, o.lore);
      } else {
         icon = TechCoreBridge.item(o.id, Math.max(1, Math.min(64, o.amount)));
         if (icon == null) {
            this.plugin.getLogger().warning("Shop: Gegenstand nicht gefunden: " + o.id);
            return null;
         }

         icon = icon.clone();
      }

      ItemMeta meta = icon.getItemMeta();
      List<Component> all = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
      all.addAll(lore);
      all.add(Component.empty());
      if (!o.id.startsWith("WARE:") && !"NEUBAU".equals(o.id)) {
         all.add(Msg.c("<gray>Menge: <white>" + o.amount).decoration(TextDecoration.ITALIC, false));
      }

      String color = TechCoreBridge.kiezmark(d.uuid) >= (long)price ? "<green>" : "<red>";
      all.add(Msg.c(color + "Preis: " + price + " Kiezmark").decoration(TextDecoration.ITALIC, false));
      if (clickHint) {
         all.add(Msg.c("<dark_gray>Klick zum Kaufen").decoration(TextDecoration.ITALIC, false));
      }

      meta.lore(all);
      icon.setItemMeta(meta);
      return icon;
   }

   private ItemStack lockedIcon(Offer o) {
      return button(Material.GRAY_DYE, "kiez:schloss", "<dark_gray>??? <gray>(gesperrt)", List.of("<gray>Kommt in <white>Kapitel " + o.chapter + "<gray>."));
   }

   private ItemStack accountIcon(PlayerData d) {
      return button(Material.GOLD_NUGGET, "kiez:kiezmark", "<yellow>Kontostand: " + TechCoreBridge.kiezmark(d.uuid) + " Kiezmark",
         List.of("<gray>Einwohner: <white>" + d.residents, "<gray>Steuern gesamt: <white>" + d.taxTotal, "<dark_gray>Geld gibt es für Aufträge und Steuern."));
   }

   private static ItemStack button(Material material, String model, String name, List<String> lines) {
      ItemStack item = new ItemStack(material);
      ItemMeta meta = item.getItemMeta();
      meta.displayName(Msg.c(name).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
      List<Component> lore = new ArrayList<>();
      for (String l : lines) {
         lore.add(Msg.c(l).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
      }

      meta.lore(lore);
      if (model != null && !model.isBlank()) {
         NamespacedKey key = NamespacedKey.fromString(model);
         if (key != null) {
            meta.setItemModel(key);
         }
      }

      item.setItemMeta(meta);
      return item;
   }

   private static Component gray(String s) {
      return Msg.c("<gray>" + s).decoration(TextDecoration.ITALIC, false);
   }

   // ---------------- Klicks ----------------

   @EventHandler
   public void onClick(InventoryClickEvent e) {
      InventoryHolder holder = e.getView().getTopInventory().getHolder(false);
      if (!(holder instanceof Page) && !(holder instanceof Buy)) {
         return;
      }

      e.setCancelled(true);
      if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) {
         return;
      }

      int slot = e.getRawSlot();
      if (holder instanceof Page page) {
         if (slot == SLOT_BACK && page.inv.getItem(slot) != null) {
            click(p);
            this.openPage(p, page.page - 1);
         } else if (slot == SLOT_NEXT && page.inv.getItem(slot) != null) {
            click(p);
            this.openPage(p, page.page + 1);
         } else {
            Offer o = page.shown.get(slot);
            if (o != null) {
               PlayerData d = this.plugin.store().get(p);
               if (o.chapter > d.chapter) {
                  p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7F, 1.0F);
               } else {
                  click(p);
                  this.openBuy(p, o, page.page);
               }
            }
         }
      } else if (holder instanceof Buy buy) {
         for (int s : SLOTS_CANCEL) {
            if (s == slot) {
               click(p);
               this.openPage(p, buy.fromPage);
               return;
            }
         }

         for (int s : SLOTS_BUY) {
            if (s == slot) {
               this.buy(p, buy);
               return;
            }
         }
      }
   }

   @EventHandler
   public void onDrag(InventoryDragEvent e) {
      InventoryHolder h = e.getView().getTopInventory().getHolder(false);
      if (h instanceof Page || h instanceof Buy) {
         e.setCancelled(true);
      }

   }

   private static void click(Player p) {
      p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.4F, 1.2F);
   }

   private void buy(Player p, Buy buy) {
      PlayerData d = this.plugin.store().get(p);
      Offer o = buy.offer;
      if (o.chapter > d.chapter) {
         return;
      }

      boolean done;
      if ("NEUBAU".equals(o.id)) {
         done = this.buyHouse(p, d, buy.price);
      } else if ("HAUSANSCHLUSS".equals(o.id)) {
         done = TechCoreBridge.debit(d.uuid, (long)o.price, "Ottos Kiosk: Hausanschluss");
         if (done) {
            p.getInventory().addItem(this.plugin.anschlussItem(o.amount)).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
            Msg.send(p, "<green>Gekauft: Hausanschluss.</green> <gray>Stell ihn an dein selbst gebautes Gebäude und leg ein Kabel dran.");
         }
      } else if (o.id.startsWith("WARE:")) {
         done = TechCoreBridge.debit(d.uuid, (long)o.price, "Ottos Kiosk: " + this.plainName(o, d));
         if (done) {
            for (String cmd : o.commands) {
               Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%spieler%", p.getName()));
            }

            Msg.send(p, "<green>Gekauft:</green> <white>" + Msg.escape(this.plainName(o, d)) + "</white> <gray>für <gold>" + o.price + " Kiezmark");
         }
      } else {
         ItemStack stack = TechCoreBridge.item(o.id, o.amount);
         if (stack == null) {
            return;
         }

         done = TechCoreBridge.debit(d.uuid, (long)o.price, "Ottos Kiosk: " + o.amount + "x " + QuestManager.plainName(stack));
         if (done) {
            p.getInventory().addItem(stack).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
            Msg.send(p, "<green>Gekauft:</green> <white>" + o.amount + "x " + QuestManager.plainName(stack) + "</white> <gray>für <gold>" + o.price + " Kiezmark");
         }
      }

      if (done) {
         p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.2F);
         this.plugin.store().save(d);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (p.isOnline()) {
               this.openPage(p, buy.fromPage);
            }
         });
      } else if (!"NEUBAU".equals(o.id)) {
         p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7F, 1.0F);
         Msg.send(p, "<red>Otto: Dafür reichen deine Kiezmark nicht.");
      }
   }

   /** Neuer Wohnturm auf dem nächsten freien Bauplatz der Stadt. */
   private boolean buyHouse(Player p, PlayerData d, int shown) {
      World w = this.plugin.cityWorld(d);
      if (w == null || !this.plugin.inOwnWorld(p, d)) {
         Msg.send(p, "<red>Neue Wohntürme kannst du nur in deiner eigenen Stadt kaufen.");
         return false;
      }

      House h = this.plugin.plan().nextFreeLot(w, d);
      if (h == null) {
         Msg.send(p, "<red>Kein Bauplatz ist mehr ganz frei. Räum einen Bauplatz leer oder bau dir dort selbst etwas (Hausanschluss im Kiosk).");
         return false;
      }

      String blocked = TowerBuilder.blocked(w, h);
      if (blocked != null) {
         Msg.send(p, "<red>Der nächste Bauplatz ist nicht frei: " + Msg.escape(blocked) + ". Räum ihn erst, sonst reißt der Neubau es ab.");
         return false;
      }

      int price = this.neubauPrice(d);
      if (shown >= 0 && price != shown) {
         Msg.send(p, "<yellow>Der Preis für den nächsten Wohnturm ist jetzt <gold>" + price + " Kiezmark</gold>. Klick noch einmal, um zu kaufen.");
         return false;
      }

      if (!TechCoreBridge.debit(d.uuid, (long)price, "Neuer Wohnturm")) {
         Msg.send(p, "<red>Ein neuer Wohnturm kostet " + price + " Kiezmark.");
         p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0F, 1.0F);
         return false;
      }

      ++d.lotsUsed;
      ++d.neubauten;
      TowerBuilder.build(w, h, new Random(), 10 + new Random().nextInt(3), false);
      d.houses.add(h);
      this.plugin.city().marker(w, h);
      p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0F, 1.2F);
      Msg.send(p, "<green>Neuer Wohnturm gebaut!</green> <gray>Schließ ihn noch an den Strom an (Hausanschluss vorne rechts).");
      Msg.send(p, "<gray>Position: <white>" + h.ax + " / " + h.ay + " / " + h.az + "</white> – oder <white>/techcore anschluss");
      return true;
   }

   // ---------------- Daten ----------------

   public static class Offer {
      String id;
      int amount;
      int price;
      int chapter;
      String name;
      Material symbol;
      String model;
      List<String> lore = List.of();
      List<String> commands = List.of();
   }

   static final class Page implements InventoryHolder {
      final int page;
      final Map<Integer, Offer> shown = new HashMap<>();
      Inventory inv;

      Page(int page) {
         this.page = page;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   static final class Buy implements InventoryHolder {
      final Offer offer;
      final int fromPage;
      int price;
      Inventory inv;

      Buy(Offer offer, int fromPage) {
         this.offer = offer;
         this.fromPage = fromPage;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }
}
