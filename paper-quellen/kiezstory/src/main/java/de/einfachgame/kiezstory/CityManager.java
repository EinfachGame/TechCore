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

   /** Alle 5 Sekunden: Städte der Spieler, die gerade in ihrer eigenen Welt sind (nur dann gibt es Steuern). */
   public void run() {
      for(Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
         if (!this.plugin.welten().isCityWorld(p.getWorld())) {
            continue;
         }

         PlayerData d = this.plugin.store().get(p);
         if (d.built && this.plugin.inOwnWorld(p, d)) {
            this.update(p, d, p.getWorld());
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

      // Bedürfnisse (Baustein Bedarf): Wasser und Gas über Rohre, direkt nach der Stromprüfung
      de.einfachgame.kiezstory.bedarf.BedarfPruefer bedarf = this.plugin.bedarf();
      if (bedarf != null) {
         bedarf.pruefe(d, w);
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

      if (residents != d.residents || !d.cityLightsSet) {
         // Stadtleben (KiezMap): etwa jeder vierte Einwohner läuft sichtbar über die Gehwege
         this.plugin.map().setPopulation(d.uuid.toString(), Math.min(this.plugin.map().maxCitizens(), residents / 4));
      }

      d.powered = powered;
      d.residents = residents;
      d.customPowered = customPowered;
      boolean cityOn = powered >= 3;
      if (cityOn != d.cityOn || !d.cityLightsSet) {
         boolean announce = d.cityLightsSet && cityOn;
         d.cityOn = cityOn;
         d.cityLightsSet = true;
         // Laternen, Neon und Hochbahn kommen mit den Stufen der Stadt (KiezMap), nicht mehr einzeln.
         if (announce) {
            Msg.send(p, "<light_purple>Neo-Kiez flackert wieder auf!</light_purple> <gray>Drei Häuser haben Strom. Mit jedem geschafften Kapitel wird die Stadt heller und größer.");
         }
      }

      int interval = Math.max(10, this.plugin.getConfig().getInt("steuer-intervall-sekunden", 300));
      if (d.taxSeconds < 0 || d.taxSeconds > interval) {
         d.taxSeconds = interval;
      }

      d.taxSeconds -= 5;
      if (d.taxSeconds <= 0) {
         d.taxSeconds = interval;
         int perResident = this.plugin.getConfig().getInt("steuer-pro-einwohner", 1);
         de.einfachgame.kiezstory.netz.KiezNetz netz = this.plugin.netz();
         long tax = 0L;
         int withNet = 0;
         for(House h : d.houses) {
            if (!h.powered) {
               continue;
            }

            // Steuer pro Haus: mehr erfüllte Bedürfnisse = mehr Steuer (Bedarf), Internet = Zuschlag (Netz)
            long t = bedarf != null ? bedarf.steuerFuerHaus(h, d, this.residentsOf(h, d), perResident) : (long)this.residentsOf(h, d) * (long)perResident;
            if (netz != null && netz.hatInternet(h, w)) {
               t += Math.round((double)t * (double)netz.internetBonusProzent() / 100.0);
               ++withNet;
            }

            tax += t;
         }

         int cut = netz == null ? 0 : netz.veraltetAbzugProzent(d.uuid);
         if (cut > 0) {
            tax -= Math.round((double)tax * (double)cut / 100.0);
         }

         d.lastTax = tax;
         if (tax > 0L) {
            TechCoreBridge.creditMerged(d.uuid, tax, "Steuern deiner Einwohner");
            d.taxTotal += tax;
            StringBuilder extra = new StringBuilder();
            if (bedarf != null && bedarf.freigeschaltet(de.einfachgame.kiezstory.bedarf.Bedarf.WASSER, d)) {
               extra.append(" · Wasser ").append(bedarf.haeuserMit(de.einfachgame.kiezstory.bedarf.Bedarf.WASSER, d)).append("/").append(powered);
            }

            if (bedarf != null && bedarf.freigeschaltet(de.einfachgame.kiezstory.bedarf.Bedarf.GAS, d)) {
               extra.append(" · Gas ").append(bedarf.haeuserMit(de.einfachgame.kiezstory.bedarf.Bedarf.GAS, d)).append("/").append(powered);
            }

            if (withNet > 0) {
               extra.append(" · Internet ").append(withNet).append("/").append(powered);
            }

            if (cut > 0) {
               extra.append(" · Webseite veraltet −").append(cut).append(" %");
            }

            Msg.send(p, "<gold>Steuern:</gold> <white>Deine " + residents + " Einwohner zahlen dir <gold>" + tax + " Kiezmark</gold>." + (extra.length() == 0 ? "" : " <gray>(" + extra.substring(3) + ")"));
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
