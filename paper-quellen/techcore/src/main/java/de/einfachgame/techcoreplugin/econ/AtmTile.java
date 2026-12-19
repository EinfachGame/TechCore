package de.einfachgame.techcoreplugin.econ;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.ui.Menu;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class AtmTile extends Tile {
   public AtmTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 0;
   }

   public void tick(long time) {
   }

   public List<Component> status() {
      return List.of(Component.text("Bankautomat"));
   }

   public void open(Player p) {
      Bank.rememberName(p.getUniqueId(), p.getName());
      (new Menu(p, "Bankautomat") {
         {
            Objects.requireNonNull(AtmTile.this);
         }

         protected void draw() {
            this.button(4, Material.GOLD_BLOCK, "Kontostand: " + Bank.balance(this.player.getUniqueId()) + " Kiezmark", (Consumer)null, new String[]{"Kiezmark: Spielgeld, gilt nur im TechCore-Modus"});
            ItemStack hand = this.player.getInventory().getItemInMainHand();
            int v = (Integer)Bank.VALUES.getOrDefault(hand.getType(), 0);
            this.button(20, Material.HOPPER, v > 0 ? "Hand verkaufen: " + hand.getAmount() + "x = " + v * hand.getAmount() + " Kiezmark" : "Hand verkaufen", (c) -> AtmTile.this.sell(this.player, false), new String[]{v > 0 ? "Den Stapel in der Hand verkaufen" : "Dieser Gegenstand wird nicht angekauft"});
            this.button(22, Material.CHEST, "Alles verkaufen", (c) -> AtmTile.this.sell(this.player, true), new String[]{"Alle ankaufbaren Erze und Barren aus dem Inventar"});
            List<String> rates = new ArrayList();
            int n = 0;

            for(Map.Entry<Material, Integer> e : Bank.VALUES.entrySet()) {
               if (n++ < 18) {
                  String var10001 = ((Material)e.getKey()).name().toLowerCase();
                  rates.add(var10001 + ": " + String.valueOf(e.getValue()) + " Kiezmark");
               }
            }

            this.button(24, Material.PAPER, "Kurse", (Consumer)null, (String[])rates.toArray(new String[0]));
            List<String> h = new ArrayList(Bank.history(this.player.getUniqueId()));
            Collections.reverse(h);
            this.button(31, Material.BOOK, "Kontoauszug", (Consumer)null, h.isEmpty() ? new String[]{"Noch keine Buchungen"} : (String[])h.subList(0, Math.min(12, h.size())).toArray(new String[0]));
         }
      }).open();
   }

   private void sell(Player p, boolean all) {
      long total = 0L;
      ItemStack[] inv = p.getInventory().getStorageContents();

      for(int i = 0; i < inv.length; ++i) {
         ItemStack s = inv[i];
         if (s != null && (all || i == p.getInventory().getHeldItemSlot())) {
            int v = (Integer)Bank.VALUES.getOrDefault(s.getType(), 0);
            if (v > 0 && !s.hasItemMeta()) {
               total += (long)v * (long)s.getAmount();
               p.getInventory().setItem(i, (ItemStack)null);
            }
         }
      }

      if (total > 0L) {
         Bank.add(p.getUniqueId(), total, "Bankautomat: Ankauf");
         p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.2F);
         p.sendActionBar(Component.text("+" + total + " Kiezmark", NamedTextColor.GOLD));
      } else {
         p.sendActionBar(Component.text("Nichts zum Verkaufen.", NamedTextColor.GRAY));
      }

   }
}
