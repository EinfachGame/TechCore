package de.einfachgame.techcoreplugin.funk;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.TechCorePlugin;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.block.Kind;
import de.einfachgame.techcoreplugin.dev.ComputerTile;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/**
 * Alles rund um den Funkmast.
 * Der Mast besteht aus 3 unsichtbaren Barriere-Blöcken (Hitbox). Darin schweben 3 Anzeigen
 * mit den Original-Modellen aus der Mod (radio_tower, radio_tower_mid, radio_tower_top).
 * Nur der unterste Block hat eine Maschine (FunkmastTile) und nimmt Strom aus Kabeln.
 */
public final class Funkmast {
   public static final String ID = "radio_tower";
   public static final int HOEHE = 3;
   private static final String[] MODELLE = new String[]{"radio_tower", "radio_tower_mid", "radio_tower_top"};
   private static final NamespacedKey K_TEIL = new NamespacedKey("techcore", "funkmast");
   private static BlockDef def;

   private Funkmast() {
   }

   // ---------------- Block-Definition ----------------

   public static BlockDef def() {
      if (def == null) {
         Content.ItemInfo info = Content.ITEMS.get(ID);
         def = new BlockDef(ID, Kind.RADIO_TOWER, info != null ? info.name() : "Funkmast", info != null ? info.lore() : "");
      }

      return def;
   }

   /** Für Blocks.defOf: Ist hier der unterste Block eines Funkmasts? Dann die Funkmast-Definition, sonst null. */
   public static BlockDef defAn(Block block) {
      TileStore store = TileStore.get();
      return store != null && store.at(block) instanceof FunkmastTile ? def() : null;
   }

   /** Für das Laden aus dem Chunk: gespeicherter Funkmast und Barriere am Platz. */
   public static boolean istBasis(BlockDef d, Block block) {
      return d != null && d.kind() == Kind.RADIO_TOWER && block.getType() == Material.BARRIER;
   }

   /** Findet den Funkmast zu einem seiner 3 Blöcke (unten, Mitte, oben). */
   public static FunkmastTile turmAn(Block block) {
      TileStore store = TileStore.get();
      if (store == null) {
         return null;
      }

      for (int i = 0; i < HOEHE; i++) {
         Block b = block.getRelative(BlockFace.DOWN, i);
         if (b.getType() != Material.BARRIER) {
            return null;
         }

         if (store.at(b) instanceof FunkmastTile t) {
            return t;
         }
      }

      return null;
   }

   // ---------------- Einstellungen ----------------

   /** Reichweite in Blöcken. config.yml: funkmast.reichweite (Standard 400), pro Welt: funkmast.welten.<name> */
   public static int reichweite(World welt) {
      FileConfiguration c = TechCorePlugin.get().getConfig();
      int standard = c.getInt("funkmast.reichweite", 400);
      // Eigene Spielerwelten von KiezStory (kiez_<Name>) teilen sich einen Wert.
      if (!c.isSet("funkmast.welten." + welt.getName()) && welt.getName().toLowerCase(java.util.Locale.ROOT).startsWith("kiez_")) {
         standard = c.getInt("funkmast.kiez-welten", standard);
      }

      return Math.max(1, c.getInt("funkmast.welten." + welt.getName(), standard));
   }

   public static boolean pcBrauchtNetz() {
      return TechCorePlugin.get().getConfig().getBoolean("funkmast.pc-braucht-netz", true);
   }

   // ---------------- Netz ----------------

   /** Nächster Funkmast mit Strom, der diese Stelle erreicht, oder null. */
   public static FunkmastTile mastMitNetz(World welt, double x, double y, double z) {
      TileStore store = TileStore.get();
      if (store == null) {
         return null;
      }

      double r = reichweite(welt);
      double r2 = r * r;
      FunkmastTile best = null;
      double bestD = Double.MAX_VALUE;

      for (Tile t : store.all()) {
         if (t instanceof FunkmastTile f && f.laeuft() && f.world().equals(welt)) {
            Location c = f.center();
            double dx = c.getX() - x;
            double dy = c.getY() - y;
            double dz = c.getZ() - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d <= r2 && d < bestD) {
               bestD = d;
               best = f;
            }
         }
      }

      return best;
   }

   /** true, wenn an diesem Block Netz von einem Funkmast mit Strom ist. Auch für andere Plugins (z. B. KiezStory). */
   public static boolean netzBei(Block block) {
      return mastMitNetz(block.getWorld(), block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5) != null;
   }

   /** Server laufen auch ohne Funkmast, PCs, Laptops und Terminals brauchen Netz. */
   public static boolean brauchtNetz(ComputerTile pc) {
      return pcBrauchtNetz() && pc.model() != ComputerTile.Model.SERVER;
   }

   // ---------------- Aufstellen ----------------

   /** Stellt einen Funkmast auf. base = unterster Block. true, wenn es geklappt hat. */
   public static boolean aufstellen(Player p, ItemStack hand, EquipmentSlot slot, Block geklickt, Block base) {
      for (int i = 0; i < HOEHE; i++) {
         if (!frei(base.getRelative(BlockFace.UP, i))) {
            p.sendActionBar(net.kyori.adventure.text.Component.text(
               "Kein Platz: Der Funkmast ist 3 Blöcke hoch.", net.kyori.adventure.text.format.NamedTextColor.RED));
            return false;
         }
      }

      BlockState vorher = base.getState();
      base.setType(Material.BARRIER, false);
      BlockPlaceEvent place = new BlockPlaceEvent(base, vorher, geklickt, hand, p, true, slot);
      if (!place.callEvent() || !place.canBuild()) {
         vorher.update(true, false);
         return false;
      }

      for (int i = 1; i < HOEHE; i++) {
         base.getRelative(BlockFace.UP, i).setType(Material.BARRIER, false);
      }

      Tile t = TileStore.get().create(base, def());
      TileStore.get().touch();
      if (t instanceof FunkmastTile f) {
         f.setOwner(p.getUniqueId());
         zeigeAnzeige(f);
      }

      Blocks.updateArmsAround(base);
      if (p.getGameMode() != GameMode.CREATIVE) {
         hand.setAmount(hand.getAmount() - 1);
      }

      p.swingHand(slot);
      base.getWorld().playSound(base.getLocation().add(0.5, 1.0, 0.5), Sound.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, 1.0F, 0.8F);
      return true;
   }

   private static boolean frei(Block b) {
      World w = b.getWorld();
      if (!b.isReplaceable() || b.getY() >= w.getMaxHeight() || b.getY() < w.getMinHeight()) {
         return false;
      }

      BoundingBox box = BoundingBox.of(b);
      for (Entity ent : w.getNearbyEntities(box)) {
         if (ent instanceof LivingEntity && ent.getBoundingBox().overlaps(box)) {
            return false;
         }
      }

      return true;
   }

   // ---------------- Abbauen ----------------

   public static boolean darfAbbauen(Player p, FunkmastTile t) {
      return t.besitzer() == null || t.besitzer().equals(p.getUniqueId()) || p.hasPermission("techcore.admin");
   }

   /** Baut den ganzen Funkmast ab. drop = Funkmast-Gegenstand fallen lassen. */
   public static void abbauen(FunkmastTile t, boolean drop) {
      Block base = t.block();
      Blocks.forget(base);
      entferneAnzeige(t);

      for (int i = 0; i < HOEHE; i++) {
         Block b = base.getRelative(BlockFace.UP, i);
         if (b.getType() == Material.BARRIER) {
            b.setType(Material.AIR, false);
         }
      }

      if (drop) {
         ItemStack item = Items.create(ID, 1);
         if (item != null) {
            base.getWorld().dropItemNaturally(base.getLocation().add(0.5, 0.5, 0.5), item);
         }
      }

      base.getWorld().playSound(base.getLocation().add(0.5, 1.0, 0.5), Sound.BLOCK_METAL_BREAK, SoundCategory.BLOCKS, 1.0F, 0.8F);
      Bukkit.getScheduler().runTask(TechCorePlugin.get(), () -> Blocks.updateArmsAround(base));
   }

   // ---------------- Anzeige (Original-Modell) ----------------

   private static String schluessel(Block base) {
      return base.getWorld().getName() + ";" + base.getX() + ";" + base.getY() + ";" + base.getZ();
   }

   static void zeigeAnzeige(FunkmastTile t) {
      Block base = t.block();
      World w = base.getWorld();
      String key = schluessel(base);

      for (int i = 0; i < HOEHE; i++) {
         final String modell = MODELLE[i];
         Location ort = new Location(w, base.getX() + 0.5, base.getY() + i + 0.5, base.getZ() + 0.5);
         w.spawn(ort, ItemDisplay.class, d -> {
            ItemStack bild = new ItemStack(Material.PAPER);
            bild.editMeta(m -> m.setItemModel(new NamespacedKey("techcore", modell)));
            d.setItemStack(bild);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setPersistent(true);
            d.getPersistentDataContainer().set(K_TEIL, PersistentDataType.STRING, key);
         });
      }
   }

   static List<Entity> anzeigen(FunkmastTile t) {
      Block base = t.block();
      String key = schluessel(base);
      BoundingBox box = new BoundingBox(base.getX(), base.getY(), base.getZ(), base.getX() + 1, base.getY() + HOEHE, base.getZ() + 1);
      return new ArrayList<>(base.getWorld().getNearbyEntities(box, e -> e instanceof ItemDisplay
         && key.equals(e.getPersistentDataContainer().get(K_TEIL, PersistentDataType.STRING))));
   }

   static void entferneAnzeige(FunkmastTile t) {
      for (Entity e : anzeigen(t)) {
         e.remove();
      }
   }

   /** Falls eine Anzeige fehlt (z. B. /kill), alles neu aufbauen. */
   static void pruefeAnzeige(FunkmastTile t) {
      Block base = t.block();
      if (!base.getWorld().isChunkLoaded(base.getX() >> 4, base.getZ() >> 4)) {
         return;
      }

      if (anzeigen(t).size() != HOEHE) {
         entferneAnzeige(t);
         zeigeAnzeige(t);
      }
   }
}
