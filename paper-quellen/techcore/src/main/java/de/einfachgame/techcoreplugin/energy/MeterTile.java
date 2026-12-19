package de.einfachgame.techcoreplugin.energy;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.tile.Owned;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.ui.Ask;
import de.einfachgame.techcoreplugin.ui.Menu;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class MeterTile extends Tile implements Owned {
   public static final int[] PRESETS = new int[]{1, 5, 10, 25, 50, 100, 250, 500, 1000};
   public static final int MAX_RATE = 10000;
   public static final int UNIT = 100;
   private static final NamespacedKey K = new NamespacedKey("techcore", "zaehler");
   private static final NamespacedKey K_OWNER = new NamespacedKey("techcore", "zaehler_besitzer");
   private static final NamespacedKey K_CUST = new NamespacedKey("techcore", "zaehler_kunde");
   private UUID owner;
   private UUID customer;
   private int rate = 200;
   private int minRate;
   private boolean enabled = true;
   private int priority = 1;
   private boolean selfMode;
   private int price = 5;
   /** Preis, zu dem der laufende Vertrag geschlossen wurde; Preisänderungen gelten erst für den nächsten Vertrag. */
   private int contractPrice = 5;
   private long owed;
   private long used;
   private long paid;
   private int peak;
   private int window;
   private int lastSecond;
   private int capped;
   private boolean overload;
   private boolean under;
   private String state = "bereit";

   public MeterTile(BlockDef def, Block block) {
      super(def, block);
   }

   public void setOwner(UUID id) {
      this.owner = id;
   }

   public UUID owner() {
      return this.owner;
   }

   public void setRateFromProgram(int r) {
      this.setRate(r);
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return Math.max(400, this.rate * 2);
   }

   public void tick(long time) {
      int moved = 0;
      BlockFace out = this.facing();
      BlockFace in = out.getOppositeFace();
      if (this.owner != null && (this.selfMode || this.customer != null)) {
         if (this.enabled && !this.redstoneStop()) {
            if (!this.selfMode && this.owed >= 100L && !this.charge()) {
               this.state = "Kunde hat kein Geld";
            } else {
               this.pull(EnergyGrid.tilesFrom(this.block().getRelative(in)));
               moved = this.push(EnergyGrid.tilesFrom(this.block().getRelative(out)), (int)Math.min((long)this.rate, this.affordable()));
               if (moved > 0) {
                  this.used += (long)moved;
                  if (!this.selfMode) {
                     this.owed += (long)moved;

                     while(this.owed >= 100L && this.charge()) {
                     }
                  }

                  this.state = "liefert";
               } else {
                  this.state = this.under ? "Quelle zu schwach (Mindestabgabe)" : "bereit";
               }
            }
         } else {
            this.state = "aus";
         }
      } else {
         this.state = "kein Vertrag";
      }

      this.peak = Math.max(this.peak, moved);
      this.window += moved;
      if (moved >= this.rate) {
         ++this.capped;
      }

      if (time % 20L == 0L) {
         this.lastSecond = this.window;
         this.window = 0;
         this.overload = this.capped >= 15;
         this.capped = 0;
      }

   }

   private void pull(List<Tile> net) {
      long have = 0L;
      long cap = 0L;

      for(Tile t : net) {
         if (t.role() == Tile.Role.PRODUCER || t.role() == Tile.Role.STORAGE) {
            have += (long)t.energy();
            cap += (long)t.capacity();
         }
      }

      double fill = cap <= 0L ? (double)0.0F : (double)have / (double)cap;
      this.under = this.minRate > 0 && have < (long)this.minRate;
      if (!this.under && !(fill < (double)(this.priority - 1) * 0.2)) {
         for(Tile.Role r : new Tile.Role[]{Tile.Role.PRODUCER, Tile.Role.STORAGE}) {
            for(Tile t : net) {
               if (t.role() == r && t != this) {
                  int want = Math.min(this.rate, this.freeSpace());
                  if (want <= 0) {
                     return;
                  }

                  int got = Math.min(want, t.energy());
                  t.addEnergy(-got);
                  this.energy += got;
               }
            }
         }

      }
   }

   /** Wie viel Strom der Kunde noch bezahlen kann (geliefert wird erst, was gedeckt ist). */
   private long affordable() {
      if (!this.selfMode && this.contractPrice > 0 && this.customer != null) {
         return Math.max(0L, Bank.balance(this.customer) / (long)this.contractPrice * 100L - this.owed);
      } else {
         return Long.MAX_VALUE;
      }
   }

   private int push(List<Tile> net, int limit) {
      int budget = Math.min(limit, this.energy);
      int done = 0;

      for(Tile.Role r : new Tile.Role[]{Tile.Role.CONSUMER, Tile.Role.STORAGE}) {
         for(Tile t : net) {
            if (t.role() == r && t != this && budget > 0) {
               int n = Math.min(budget, t.freeSpace());
               if (n > 0) {
                  t.addEnergy(n);
                  budget -= n;
                  done += n;
               }
            }
         }
      }

      this.energy -= done;
      return done;
   }

   private boolean charge() {
      if (this.contractPrice <= 0) {
         this.owed -= 100L;
         return true;
      } else if (!Bank.transfer(this.customer, this.owner, (long)this.contractPrice, "Strom von " + Bank.nameOf(this.owner), "Strom an " + Bank.nameOf(this.customer))) {
         return false;
      } else {
         this.owed -= 100L;
         this.paid += (long)this.contractPrice;
         return true;
      }
   }

   public List<Component> status() {
      TextComponent var10000 = Component.text("Status: " + this.state + (this.overload ? " · ÜBERLAST" : ""));
      TextComponent var10001 = Component.text("Abgabe: " + this.rate + " je Tick · jetzt " + this.lastSecond / 20 + " · Spitze " + this.peak);
      TextComponent var10002 = Component.text("Geliefert: " + this.used + " · bezahlt " + this.paid + " Kiezmark");
      String var10003 = this.owner == null ? "-" : Bank.nameOf(this.owner);
      return List.of(var10000, var10001, var10002, Component.text("Besitzer: " + var10003 + " · Kunde: " + (this.selfMode ? "Eigenbetrieb" : (this.customer == null ? "-" : Bank.nameOf(this.customer)))));
   }

   public void open(Player p) {
      Bank.rememberName(p.getUniqueId(), p.getName());
      if (this.owner == null) {
         this.owner = p.getUniqueId();
      }

      (new MeterMenu(p)).open();
   }

   private void setRate(int r) {
      this.rate = Math.max(1, Math.min(10000, r));
      this.minRate = Math.min(this.minRate, this.rate);
   }

   private static int parse(String s, int def) {
      try {
         return Integer.parseInt(s.trim());
      } catch (NumberFormatException var3) {
         return def;
      }
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      c.set(K, PersistentDataType.LONG_ARRAY, new long[]{(long)this.rate, (long)this.minRate, this.enabled ? 1L : 0L, (long)this.priority, this.selfMode ? 1L : 0L, (long)this.price, this.owed, this.used, this.paid, (long)this.peak, (long)this.contractPrice});
      if (this.owner != null) {
         c.set(K_OWNER, PersistentDataType.STRING, this.owner.toString());
      }

      if (this.customer != null) {
         c.set(K_CUST, PersistentDataType.STRING, this.customer.toString());
      } else {
         c.remove(K_CUST);
      }

   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      long[] v = (long[])c.get(K, PersistentDataType.LONG_ARRAY);
      if (v != null && v.length >= 10) {
         this.rate = (int)v[0];
         this.minRate = (int)v[1];
         this.enabled = v[2] == 1L;
         this.priority = (int)v[3];
         this.selfMode = v[4] == 1L;
         this.price = (int)v[5];
         this.owed = v[6];
         this.used = v[7];
         this.paid = v[8];
         this.peak = (int)v[9];
         this.contractPrice = v.length >= 11 ? (int)v[10] : this.price;
      }

      String o = (String)c.get(K_OWNER, PersistentDataType.STRING);
      this.owner = o == null ? null : UUID.fromString(o);
      String cu = (String)c.get(K_CUST, PersistentDataType.STRING);
      this.customer = cu == null ? null : UUID.fromString(cu);
   }

   private static ClickType unused() {
      return ClickType.LEFT;
   }

   private final class MeterMenu extends Menu {
      MeterMenu(Player p) {
         Objects.requireNonNull(MeterTile.this);
         super(p, "Stromzähler");
      }

      private boolean isOwner() {
         return this.player.getUniqueId().equals(MeterTile.this.owner);
      }

      protected void draw() {
         Material var10002 = MeterTile.this.overload ? Material.REDSTONE_BLOCK : Material.REDSTONE;
         String var10003 = MeterTile.this.state;
         var10003 = "Status: " + var10003;
         String[] var10005 = new String[3];
         int var10008 = MeterTile.this.lastSecond / 20;
         var10005[0] = "Abgabe jetzt: " + var10008 + " je Tick (Spitze " + MeterTile.this.peak + ")";
         var10005[1] = MeterTile.this.overload ? "Überlast: Abnehmer wollen mehr als eingestellt" : "Keine Überlast";
         var10005[2] = "Geliefert: " + MeterTile.this.used + " Strom · bezahlt: " + MeterTile.this.paid + " Kiezmark";
         this.button(4, var10002, var10003, (Consumer)null, var10005);
         if (!this.isOwner()) {
            UUID me = this.player.getUniqueId();
            if (MeterTile.this.selfMode) {
               this.button(22, Material.BARRIER, "Eigener Regler von " + Bank.nameOf(MeterTile.this.owner), (Consumer)null, new String[]{"Hier sind keine Verträge möglich."});
            } else if (me.equals(MeterTile.this.customer)) {
               this.button(22, Material.RED_CONCRETE, "Vertrag kündigen", (c) -> {
                  // Offenen Rest abrechnen, sonst ließe sich Strom durch Kündigen und neu Abschließen umsonst beziehen.
                  long cost = (MeterTile.this.owed * (long)MeterTile.this.contractPrice + 99L) / 100L;
                  if (cost > 0L && !Bank.transfer(me, MeterTile.this.owner, cost, "Strom von " + Bank.nameOf(MeterTile.this.owner), "Strom an " + Bank.nameOf(me))) {
                     this.player.sendActionBar(Component.text("Erst die offene Rechnung bezahlen: " + cost + " Kiezmark.", NamedTextColor.RED));
                     return;
                  }

                  MeterTile.this.paid += cost;
                  MeterTile.this.customer = null;
                  MeterTile.this.owed = 0L;
                  this.player.sendActionBar(Component.text("Vertrag gekündigt."));
               }, new String[]{"Du bekommst dann keinen Strom mehr.", "Vertragspreis: " + MeterTile.this.contractPrice + " Kiezmark je 100 Strom"});
            } else if (MeterTile.this.customer == null) {
               this.button(22, Material.LIME_CONCRETE, "Vertrag abschließen: " + MeterTile.this.price + " Kiezmark je 100 Strom", (c) -> {
                  MeterTile.this.customer = me;
                  MeterTile.this.owed = 0L;
                  MeterTile.this.contractPrice = MeterTile.this.price;
                  this.player.sendMessage(Component.text("Vertrag mit " + Bank.nameOf(MeterTile.this.owner) + ": " + MeterTile.this.price + " Kiezmark je 100 Strom.", NamedTextColor.GREEN));
               }, new String[]{"Abgerechnet wird nur, was wirklich ankommt.", "Kündigen geht jederzeit."});
            } else {
               this.button(22, Material.GRAY_CONCRETE, "Belegt von " + Bank.nameOf(MeterTile.this.customer), (Consumer)null, new String[0]);
            }

         } else {
            this.button(10, Material.RED_DYE, "-10", (c) -> MeterTile.this.setRate(MeterTile.this.rate - 10), new String[]{"Abgabe verringern"});
            this.button(11, Material.RED_DYE, "-1", (c) -> MeterTile.this.setRate(MeterTile.this.rate - 1), new String[]{"Abgabe verringern"});
            this.button(13, Material.LIGHTNING_ROD, "Abgabe: " + MeterTile.this.rate + " je Tick", (c) -> Ask.open(this.player, "Abgabe je Tick", "Eigener Wert von 1 bis 10000", List.of(new Ask.Field("v", "Strom je Tick", String.valueOf(MeterTile.this.rate), 5)), (v) -> {
                  MeterTile.this.setRate(MeterTile.parse((String)v.get("v"), MeterTile.this.rate));
                  this.open();
               }), new String[]{"Klicken: eigenen Wert eingeben"});
            this.button(15, Material.LIME_DYE, "+1", (c) -> MeterTile.this.setRate(MeterTile.this.rate + 1), new String[]{"Abgabe erhöhen"});
            this.button(16, Material.LIME_DYE, "+10", (c) -> MeterTile.this.setRate(MeterTile.this.rate + 10), new String[]{"Abgabe erhöhen"});
            this.button(19, Material.COMPARATOR, "Regler", (c) -> {
               int i = this.presetIndex();
               MeterTile.this.setRate(MeterTile.PRESETS[Math.max(0, Math.min(MeterTile.PRESETS.length - 1, i + (c.isRightClick() ? 1 : -1)))]);
            }, new String[]{"Linksklick: eine Stufe runter", "Rechtsklick: eine Stufe hoch"});

            for(int i = 0; i < MeterTile.PRESETS.length && i < 7; ++i) {
               int v = MeterTile.PRESETS[i];
               this.button(20 + i, MeterTile.this.rate == v ? Material.CYAN_CONCRETE : Material.LIGHT_BLUE_STAINED_GLASS, String.valueOf(v), (c) -> MeterTile.this.setRate(v), new String[]{"Voreinstellung: " + v + " je Tick"});
            }

            this.button(28, MeterTile.this.rate == 500 ? Material.CYAN_CONCRETE : Material.LIGHT_BLUE_STAINED_GLASS, "500", (c) -> MeterTile.this.setRate(500), new String[]{"Voreinstellung: 500 je Tick"});
            this.button(29, MeterTile.this.rate == 1000 ? Material.CYAN_CONCRETE : Material.LIGHT_BLUE_STAINED_GLASS, "1000", (c) -> MeterTile.this.setRate(1000), new String[]{"Voreinstellung: 1000 je Tick"});
            this.button(31, Material.HOPPER, "Mindestabgabe: " + MeterTile.this.minRate, (c) -> MeterTile.this.minRate = Math.max(0, Math.min(MeterTile.this.rate, MeterTile.this.minRate + (c.isRightClick() ? 10 : -10))), new String[]{"Liefert erst, wenn die Quelle so viel hat", "Links -10 · Rechts +10"});
            int var6 = MeterTile.this.priority;
            this.button(32, Material.NAME_TAG, "Priorität " + var6 + (MeterTile.this.priority == 1 ? " (höchste)" : (MeterTile.this.priority == 5 ? " (nur Überschuss)" : "")), (c) -> MeterTile.this.priority = Math.max(1, Math.min(5, MeterTile.this.priority + (c.isRightClick() ? 1 : -1))), new String[]{"Niedrige Priorität nimmt nur, wenn die Quelle gut gefüllt ist", "Links höher · Rechts niedriger"});
            this.button(33, Material.GOLD_NUGGET, MeterTile.this.selfMode ? "Preis: (Eigenbetrieb)" : "Preis: " + MeterTile.this.price + " Kiezmark je 100 Strom", (c) -> MeterTile.this.price = Math.max(0, Math.min(1000, MeterTile.this.price + (c.isRightClick() ? 1 : -1))), new String[]{"Links -1 · Rechts +1", "Gilt erst für den nächsten Vertrag"});
            this.button(34, MeterTile.this.enabled ? Material.LIME_CONCRETE : Material.RED_CONCRETE, MeterTile.this.enabled ? "An" : "Aus", (c) -> MeterTile.this.enabled = !MeterTile.this.enabled, new String[]{"Zähler ein- oder ausschalten (Redstone schaltet auch aus)"});
            this.button(37, MeterTile.this.selfMode ? Material.CHEST : Material.EMERALD, MeterTile.this.selfMode ? "Betrieb: eigener Regler" : "Betrieb: Verkauf", (c) -> {
               MeterTile.this.selfMode = !MeterTile.this.selfMode;
               if (MeterTile.this.selfMode) {
                  MeterTile.this.customer = null;
                  MeterTile.this.owed = 0L;
               }

            }, new String[]{"Verkauf an einen Kunden oder eigener Regler ohne Abrechnung"});
            var10002 = Material.BOOK;
            var10005 = new String[]{"Jetzt: " + MeterTile.this.lastSecond / 20 + " je Tick", "Spitze: " + MeterTile.this.peak, "Geliefert: " + MeterTile.this.used, "Bezahlt: " + MeterTile.this.paid + " Kiezmark", null};
            String var8 = MeterTile.this.customer == null ? "-" : Bank.nameOf(MeterTile.this.customer);
            var10005[4] = "Kunde: " + var8;
            this.button(38, var10002, "Statistik", (Consumer)null, var10005);
            this.button(39, Material.WATER_BUCKET, "Statistik zurücksetzen", (c) -> {
               MeterTile.this.peak = 0;
               MeterTile.this.used = 0L;
               MeterTile.this.paid = 0L;
            }, new String[0]);
         }
      }

      private int presetIndex() {
         int best = 0;

         for(int i = 0; i < MeterTile.PRESETS.length; ++i) {
            if (MeterTile.PRESETS[i] <= MeterTile.this.rate) {
               best = i;
            }
         }

         return best;
      }
   }
}
