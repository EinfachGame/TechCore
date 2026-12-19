package de.einfachgame.techcoreplugin.security;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class NukeExplosion {
   public static final int RADIUS = 36;
   private static final int CHANGES_PER_TICK = 5000;
   private static final int CHECKS_PER_TICK = 60000;
   private static final List<NukeExplosion> ACTIVE = new ArrayList();
   private final World world;
   /** KiezCraft: Ursprung für den Feldschutz (nichts außerhalb des eigenen Feldes zerstören). */
   private final Location origin;
   private final int cx;
   private final int cy;
   private final int cz;
   private final Random rnd;
   private int ix = -36;
   private int iy = -36;
   private int iz = -36;
   private int phase;
   private int cloud;

   private NukeExplosion(Location c) {
      this.world = c.getWorld();
      this.origin = c.clone();
      this.cx = c.getBlockX();
      this.cy = c.getBlockY();
      this.cz = c.getBlockZ();
      this.rnd = new Random((long)c.hashCode());
   }

   public static void start(Location c) {
      NukeExplosion n = new NukeExplosion(c);
      ACTIVE.add(n);
      World w = c.getWorld();
      w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 20.0F, 0.5F);
      w.playSound(c, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 20.0F, 0.6F);
      w.spawnParticle(Particle.EXPLOSION_EMITTER, c, 20, (double)6.0F, (double)6.0F, (double)6.0F, (double)0.0F);

      for(Entity e : w.getNearbyEntities(c, (double)72.0F, (double)72.0F, (double)72.0F)) {
         if (e instanceof LivingEntity le && Worlds.guard().canAffect(c, e.getLocation().getBlock())) {
            double d = e.getLocation().distance(c);
            if (d < (double)36.0F) {
               le.damage((double)1000.0F);
            } else {
               le.damage((double)40.0F * ((double)1.0F - (d - (double)36.0F) / (double)36.0F));
            }
         }
      }

      for(Player p : w.getPlayers()) {
         if (p.getLocation().distanceSquared(c) < Math.pow((double)144.0F, (double)2.0F) && Worlds.guard().canAffect(c, p.getLocation().getBlock())) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 200, 0));
         }
      }

   }

   public static void tickAll() {
      Iterator<NukeExplosion> it = ACTIVE.iterator();

      while(it.hasNext()) {
         if (((NukeExplosion)it.next()).tick()) {
            it.remove();
         }
      }

   }

   private boolean tick() {
      switch (this.phase) {
         case 0 -> this.carve();
         case 1 -> this.scorch();
         default -> {
            return this.mushroom();
         }
      }

      return false;
   }

   private void carve() {
      int changes = 0;
      int checks = 0;

      while(checks < 60000 && changes < 5000) {
         ++checks;
         double dy = this.iy < 0 ? (double)this.iy * 1.6 : (double)this.iy;
         double dist = Math.sqrt((double)(this.ix * this.ix) + dy * dy + (double)(this.iz * this.iz));
         double edge = (double)36.0F * (0.85 + 0.15 * noise(this.ix, this.iy, this.iz));
         if (dist <= edge) {
            int y = this.cy + this.iy;
            if (y >= this.world.getMinHeight() && y < this.world.getMaxHeight()) {
               Block b = this.world.getBlockAt(this.cx + this.ix, y, this.cz + this.iz);
               Material m = b.getType();
               if (!m.isAir() && m.getHardness() >= 0.0F && m != Material.BARRIER && Worlds.guard().canAffect(this.origin, b)) {
                  if (m == Material.NOTE_BLOCK || Content.DOOR_BY_CARRIER.containsKey(m)) {
                     Tile t = Blocks.forget(b);
                     if (t != null) {
                        t.removed();
                     }
                  }

                  b.setType(Material.AIR, false);
                  ++changes;
               }
            }
         }

         if (++this.iz > 36) {
            this.iz = -36;
            if (++this.iy > 36) {
               this.iy = -36;
               if (++this.ix > 36) {
                  this.phase = 1;
                  return;
               }
            }
         }
      }

   }

   private void scorch() {
      for(int i = 0; i < 4000; ++i) {
         double a = this.rnd.nextDouble() * Math.PI * (double)2.0F;
         double r = (double)36.0F * (0.9 + this.rnd.nextDouble() * 0.6);
         int x = this.cx + (int)Math.round(Math.cos(a) * r);
         int z = this.cz + (int)Math.round(Math.sin(a) * r);
         Block top = this.world.getHighestBlockAt(x, z);
         if (top.getY() >= this.cy - 36 && top.getY() <= this.cy + 36 && !(top.getType().getHardness() < 0.0F) && Worlds.guard().canAffect(this.origin, top)) {
            top.setType(this.rnd.nextInt(3) == 0 ? Material.BLACKSTONE : Material.COARSE_DIRT, false);
            Block above = top.getRelative(0, 1, 0);
            if (above.getType().isAir() && this.rnd.nextInt(4) == 0) {
               above.setType(Material.FIRE, false);
            }
         }
      }

      this.phase = 2;
   }

   private boolean mushroom() {
      Location base = new Location(this.world, (double)this.cx + (double)0.5F, (double)this.cy, (double)this.cz + (double)0.5F);
      double h = Math.min((double)60.0F, (double)this.cloud * (double)0.5F);
      this.world.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, base.clone().add((double)0.0F, h * (double)0.5F, (double)0.0F), 12, (double)2.0F, h * (double)0.25F, (double)2.0F, 0.02);
      this.world.spawnParticle(Particle.LARGE_SMOKE, base.clone().add((double)0.0F, h, (double)0.0F), 30, (double)10.0F, (double)3.0F, (double)10.0F, 0.05);
      this.world.spawnParticle(Particle.FLAME, base.clone().add((double)0.0F, h, (double)0.0F), 10, (double)8.0F, (double)2.0F, (double)8.0F, 0.02);
      return ++this.cloud > 200;
   }

   private static double noise(int x, int y, int z) {
      double n = Math.sin((double)x * 0.31 + (double)z * 0.17) * Math.cos((double)z * 0.23 - (double)y * 0.11) + Math.sin((double)(x + y + z) * 0.07);
      return Math.max((double)-1.0F, Math.min((double)1.0F, n * 0.6));
   }
}
