package de.einfachgame.kiezstory;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.persistence.PersistentDataType;

public class CityManager implements Runnable {
   public static final int PERIOD_SECONDS = 5;
   private final KiezStoryPlugin plugin;

   public CityManager(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   public void run() {
      World w = this.plugin.kiezWorld();
      if (w != null) {
         for(Player p : w.getPlayers()) {
            PlayerData d = this.plugin.store().get(p);
            if (d.built) {
               this.update(p, d, w);
            }
         }

      }
   }

   public int residentsOf(House h, PlayerData d) {
      int base = h.custom ? this.plugin.getConfig().getInt("einwohner-pro-eigenbau", 8) : (h.neubau ? this.plugin.getConfig().getInt("einwohner-pro-neubau", 20) : this.plugin.getConfig().getInt("einwohner-pro-haus", 12));
      return base + 2 * d.completedChapters();
   }

   private void update(Player p, PlayerData d, World w) {
      int need = this.plugin.getConfig().getInt("haus-strom-pro-pruefung", 60);
      int powered = 0;
      int residents = 0;
      int customPowered = 0;

      for(House h : d.houses) {
         Block a = h.anschluss(w);
         if (w.isChunkLoaded(a.getX() >> 4, a.getZ() >> 4)) {
            boolean on = TechCoreBridge.supply(a, need);
            if (on != h.powered || !d.cityReady) {
               h.powered = on;
               if (h.custom && on) {
                  this.findLamps(w, h);
               }

               for(Block lamp : h.lamps(w)) {
                  light(lamp, on);
               }

               for(int[] n : h.neon) {
                  Build.neonSwitch(w, n, on);
               }

               this.marker(w, h);
            }
         }

         if (h.powered) {
            ++powered;
            residents += this.residentsOf(h, d);
            if (h.custom) {
               ++customPowered;
            }
         }
      }

      if (!d.cityReady) {
         d.cityReady = true;
      } else if (residents > d.residents) {
         int diff = residents - d.residents;
         Msg.send(p, "<aqua>" + diff + (diff == 1 ? " neuer Einwohner ist" : " neue Einwohner sind") + " eingezogen!");
         p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_CELEBRATE, 1.0F, 1.0F);
      } else if (residents < d.residents) {
         int var10001 = d.residents - residents;
         Msg.send(p, "<red>Stromausfall! " + var10001 + " Einwohner sitzen im Dunkeln und zahlen keine Steuern.");
      }

      d.powered = powered;
      d.residents = residents;
      d.customPowered = customPowered;
      boolean cityOn = powered >= 3;
      if (cityOn != d.cityOn || !d.cityLightsSet) {
         d.cityOn = cityOn;
         d.cityLightsSet = true;

         for(Block lamp : TownBuilder.streetLamps(w, d.plot)) {
            if (w.isChunkLoaded(lamp.getX() >> 4, lamp.getZ() >> 4)) {
               light(lamp, cityOn);
            }
         }

         if (d.cityNeon != null) {
            for(int[] n : d.cityNeon) {
               if (w.isChunkLoaded(n[0] >> 4, n[2] >> 4)) {
                  Build.neonSwitch(w, n, cityOn);
               }
            }
         }

         if (cityOn) {
            Msg.send(p, "<light_purple>Neo-Kiez leuchtet wieder!</light_purple> <gray>Straßenlaternen, Hochbahn und Werbetafeln sind an.");
         }
      }

      int interval = Math.max(10, this.plugin.getConfig().getInt("steuer-intervall-sekunden", 300));
      if (d.taxSeconds < 0 || d.taxSeconds > interval) {
         d.taxSeconds = interval;
      }

      d.taxSeconds -= 5;
      if (d.taxSeconds <= 0) {
         d.taxSeconds = interval;
         long tax = (long)residents * (long)this.plugin.getConfig().getInt("steuer-pro-einwohner", 1);
         if (tax > 0L) {
            TechCoreBridge.creditMerged(d.uuid, tax, "Steuern deiner Einwohner");
            d.taxTotal += tax;
            Msg.send(p, "<gold>Steuern:</gold> <white>Deine " + residents + " Einwohner zahlen dir <gold>" + tax + " Kiezmark</gold>.");
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.4F);
         }
      }

   }

   private void findLamps(World w, House h) {
      h.lamps.clear();

      for(int dx = -8; dx <= 8; ++dx) {
         for(int dy = -3; dy <= 12; ++dy) {
            for(int dz = -8; dz <= 8; ++dz) {
               Block b = w.getBlockAt(h.ax + dx, h.ay + dy, h.az + dz);
               if (b.getType() == Material.REDSTONE_LAMP) {
                  h.lamps.add(new int[]{b.getX(), b.getY(), b.getZ()});
               }
            }
         }
      }

   }

   static void light(Block lamp, boolean on) {
      if (lamp.getType() == Material.REDSTONE_LAMP) {
         BlockData var3 = lamp.getBlockData();
         if (var3 instanceof Lightable) {
            Lightable l = (Lightable)var3;
            if (l.isLit() != on) {
               l.setLit(on);
               lamp.setBlockData(l, false);
            }
         }

      }
   }

   private Location markerSpot(World w, House h) {
      return new Location(w, (double)h.ax + (double)0.5F, (double)h.ay + 2.6, (double)h.az + (double)0.5F);
   }

   public void marker(World w, House h) {
      Location loc = this.markerSpot(w, h);
      if (w.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
         TextDisplay td = null;

         for(Entity e : w.getNearbyEntities(loc, 0.6, 0.6, 0.6)) {
            if (e instanceof TextDisplay) {
               TextDisplay t = (TextDisplay)e;
               if (t.getPersistentDataContainer().has(this.plugin.keyNpc(), PersistentDataType.STRING)) {
                  td = t;
               }
            }
         }

         if (td == null) {
            td = (TextDisplay)w.spawn(loc, TextDisplay.class, (tx) -> {
               tx.setBillboard(Billboard.CENTER);
               tx.setPersistent(true);
               tx.setShadowed(true);
               tx.setSeeThrough(false);
               tx.setBackgroundColor(Color.fromARGB(150, 0, 0, 0));
               tx.getPersistentDataContainer().set(this.plugin.keyNpc(), PersistentDataType.STRING, "marker");
            });
         }

         String kind = h.custom ? "Eigenes Gebäude" : (h.neubau ? "Neuer Wohnturm" : "Wohnturm");
         Component text = h.powered ? Msg.c("<green><bold>⚡ HAUSANSCHLUSS ⚡</bold></green>\n<gray>" + kind + " – <green>Strom da") : Msg.c("<red><bold>⚡ HAUSANSCHLUSS ⚡</bold></red>\n<gray>" + kind + " – <yellow>Kabel hier anlegen");
         td.text(text);
      }
   }

   public void removeMarker(World w, House h) {
      for(Entity e : w.getNearbyEntities(this.markerSpot(w, h), 0.6, 0.6, 0.6)) {
         if (e instanceof TextDisplay && e.getPersistentDataContainer().has(this.plugin.keyNpc(), PersistentDataType.STRING)) {
            e.remove();
         }
      }

   }

   public void sparks(Player p, PlayerData d) {
      World w = p.getWorld();

      for(House h : d.houses) {
         if (!h.powered) {
            Location loc = new Location(w, (double)h.ax + (double)0.5F, (double)h.ay + 1.2, (double)h.az + (double)0.5F);
            if (loc.distanceSquared(p.getLocation()) < (double)4096.0F) {
               p.spawnParticle(Particle.END_ROD, loc, 6, 0.15, 0.6, 0.15, 0.01);
               p.spawnParticle(Particle.ELECTRIC_SPARK, loc, 8, 0.3, 0.3, 0.3, 0.05);
            }
         }
      }

   }

   public House nearestUnpowered(Player p, PlayerData d) {
      House best = null;
      double bestD = Double.MAX_VALUE;

      for(House h : d.houses) {
         if (!h.powered) {
            double dist = p.getLocation().distanceSquared(new Location(p.getWorld(), (double)h.ax, (double)h.ay, (double)h.az));
            if (dist < bestD) {
               bestD = dist;
               best = h;
            }
         }
      }

      return best;
   }
}
