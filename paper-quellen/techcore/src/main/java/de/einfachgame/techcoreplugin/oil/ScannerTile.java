package de.einfachgame.techcoreplugin.oil;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public class ScannerTile extends Tile {
   public static final int COST = 2000;
   private static final int RADIUS = 5;

   public ScannerTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 4000;
   }

   public void tick(long time) {
      if (time % 20L == 0L) {
         this.showActive(this.energy >= 2000);
      }

   }

   public List<Component> status() {
      int var10000 = this.energy;
      return List.of(Component.text("Energie: " + var10000 + " / " + this.capacity()));
   }

   public void open(Player p) {
      if (this.energy < 2000) {
         p.sendMessage(Component.text("Zu wenig Energie (eine Messung braucht 2000, da sind " + this.energy + ").", NamedTextColor.RED));
      } else {
         this.energy -= 2000;
         int cx = this.x >> 4;
         int cz = this.z >> 4;
         int best = 0;
         int bx = cx;
         int bz = cz;
         int count = 0;

         for(int dx = -5; dx <= 5; ++dx) {
            for(int dz = -5; dz <= 5; ++dz) {
               int left = OilDeposits.remaining(this.world, cx + dx, cz + dz);
               if (left > 0) {
                  ++count;
               }

               if (left > best) {
                  best = left;
                  bx = cx + dx;
                  bz = cz + dz;
               }
            }
         }

         p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0F, 1.4F);
         p.sendMessage(Component.text("Öl in diesem Chunk: " + OilDeposits.remaining(this.world, cx, cz) / 1000 + " Eimer", NamedTextColor.GOLD));
         if (best > 0) {
            int tx = bx * 16 + 8;
            int tz = bz * 16 + 8;
            int dist = (int)Math.round(Math.hypot((double)(tx - this.x), (double)(tz - this.z)));
            p.sendMessage(Component.text("Größtes Vorkommen: " + best / 1000 + " Eimer, " + dist + " Blöcke Richtung " + direction(tx - this.x, tz - this.z) + " (bei X " + tx + ", Z " + tz + ")", NamedTextColor.GOLD));
         }

         int total = 121;
         p.sendMessage(Component.text(count + " von " + total + " Chunks in der Nähe haben Öl.", NamedTextColor.GRAY));
      }
   }

   private static String direction(int dx, int dz) {
      if (dx == 0 && dz == 0) {
         return "hier";
      } else {
         String[] names = new String[]{"Osten", "Südosten", "Süden", "Südwesten", "Westen", "Nordwesten", "Norden", "Nordosten"};
         double a = Math.toDegrees(Math.atan2((double)dz, (double)dx));
         int i = (int)Math.round((a + (double)360.0F) % (double)360.0F / (double)45.0F) % 8;
         return names[i];
      }
   }
}
