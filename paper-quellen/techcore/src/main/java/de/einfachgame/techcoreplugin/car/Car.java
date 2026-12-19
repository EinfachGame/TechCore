package de.einfachgame.techcoreplugin.car;

import de.einfachgame.techcoreplugin.Worlds;
import io.papermc.paper.entity.TeleportFlag;
import io.papermc.paper.entity.TeleportFlag.EntityState;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Car {
   public static final int TANK = 8000;
   static final NamespacedKey K_CAR = new NamespacedKey("techcore", "auto");
   static final NamespacedKey K_FUEL = new NamespacedKey("techcore", "benzin");
   static final NamespacedKey K_PARTS = new NamespacedKey("techcore", "teile");
   static final NamespacedKey K_TYPE = new NamespacedKey("techcore", "autotyp");
   public static final int F1_TANK = 6000;
   final boolean formula;
   private static final double MAX_SPEED = (double)1.25F;
   private static final double ACCEL = 0.03;
   private static final float SCALE = 0.8F;
   static final double SEAT_HEIGHT = (double)0.25F;
   private static final float[][] WHEELS = new float[][]{{0.86F, 0.375F, 1.4F}, {-0.86F, 0.375F, 1.4F}, {0.86F, 0.375F, -1.4F}, {-0.86F, 0.375F, -1.4F}};
   final ArmorStand seat;
   final Interaction hitbox;
   final ItemDisplay front;
   final ItemDisplay rear;
   final ItemDisplay[] wheels;
   private double speed;
   private double vy;
   private float yaw;
   private float steer;
   private float wheelRot;
   private double fuel;
   private int hud;
   private int sound;
   private boolean dirty = true;

   Car(ArmorStand seat, Interaction hitbox, ItemDisplay front, ItemDisplay rear, ItemDisplay[] wheels) {
      this.seat = seat;
      this.hitbox = hitbox;
      this.front = front;
      this.rear = rear;
      this.wheels = wheels;
      this.yaw = seat.getLocation().getYaw();
      this.fuel = (double)(Integer)seat.getPersistentDataContainer().getOrDefault(K_FUEL, PersistentDataType.INTEGER, 0);
      this.formula = "f1".equals(seat.getPersistentDataContainer().get(K_TYPE, PersistentDataType.STRING));
   }

   public int tank() {
      return this.formula ? 6000 : 8000;
   }

   private double maxSpeed() {
      return this.formula ? 1.95 : (double)1.25F;
   }

   private double accel() {
      return this.formula ? 0.055 : 0.03;
   }

   public int fuel() {
      return (int)this.fuel;
   }

   public int refuel(int mb) {
      int n = (int)Math.min((double)mb, (double)this.tank() - this.fuel);
      this.fuel += (double)n;
      this.save();
      return n;
   }

   public Location location() {
      return this.seat.getLocation().subtract((double)0.0F, (double)0.25F, (double)0.0F);
   }

   boolean valid() {
      return this.seat.isValid() && this.hitbox.isValid() && this.front.isValid() && this.rear.isValid();
   }

   void save() {
      this.seat.getPersistentDataContainer().set(K_FUEL, PersistentDataType.INTEGER, (int)this.fuel);
   }

   List<Entity> entities() {
      return List.of(this.seat, this.hitbox, this.front, this.rear, this.wheels[0], this.wheels[1], this.wheels[2], this.wheels[3]);
   }

   Player driver() {
      for(Entity e : this.seat.getPassengers()) {
         if (e instanceof Player p) {
            return p;
         }
      }

      return null;
   }

   void tick() {
      Player driver = this.driver();
      boolean engine = driver != null && this.fuel > (double)0.0F;
      float steerInput = 0.0F;
      if (driver != null) {
         Input in = driver.getCurrentInput();
         if (in.isForward() && this.fuel > (double)0.0F) {
            this.speed = Math.min(this.maxSpeed(), this.speed + this.accel() * (double)(this.speed < (double)0.0F ? 3 : 1));
         } else if (in.isBackward() && this.fuel > (double)0.0F) {
            this.speed = Math.max(-0.3, this.speed - this.accel() * (double)(this.speed > (double)0.0F ? 3 : 1));
         } else {
            this.speed *= 0.97;
         }

         if (in.isJump()) {
            this.speed *= 0.82;
         }

         steerInput = in.isLeft() ? -1.0F : (in.isRight() ? 1.0F : 0.0F);
      } else {
         this.speed *= 0.9;
      }

      if (Math.abs(this.speed) < 0.003) {
         this.speed = (double)0.0F;
      }

      this.steer += (steerInput - this.steer) * 0.35F;
      double grip = Math.min((double)1.0F, Math.abs(this.speed) / (double)0.25F);
      this.yaw = (float)((double)this.yaw + (double)(this.steer * 4.5F) * grip * (double)(this.speed < (double)0.0F ? -1 : 1));
      Location loc = this.location();
      World w = loc.getWorld();
      double rad = Math.toRadians((double)this.yaw);
      Vector dir = new Vector(-Math.sin(rad), (double)0.0F, Math.cos(rad));
      double nx = loc.getX() + dir.getX() * this.speed;
      double nz = loc.getZ() + dir.getZ() * this.speed;
      double ny = loc.getY();
      // KiezCraft: Autos bleiben im eigenen Feld, die Feldgrenze wirkt wie eine Wand.
      if (this.speed != (double)0.0F && !Worlds.guard().canDrive(loc, new Location(w, nx + dir.getX() * (this.speed > (double)0.0F ? 1.3 : -1.3), ny, nz + dir.getZ() * (this.speed > (double)0.0F ? 1.3 : -1.3)))) {
         this.speed = -this.speed * 0.2;
         nx = loc.getX();
         nz = loc.getZ();
      } else if (this.speed != (double)0.0F) {
         double probe = this.speed > (double)0.0F ? 1.3 : -1.3;
         Block ahead = w.getBlockAt((int)Math.floor(nx + dir.getX() * probe), (int)Math.floor(ny + 0.05), (int)Math.floor(nz + dir.getZ() * probe));
         if (!ahead.isPassable()) {
            double top = ahead.getBoundingBox().getMaxY();
            boolean free = ahead.getRelative(0, 1, 0).isPassable() && ahead.getRelative(0, 2, 0).isPassable();
            if (top - ny <= 1.05 && free && this.vy == (double)0.0F) {
               ny = top;
            } else {
               this.speed = -this.speed * 0.2;
               nx = loc.getX();
               nz = loc.getZ();
            }
         }
      }

      Block below = w.getBlockAt((int)Math.floor(nx), (int)Math.floor(ny - 0.01), (int)Math.floor(nz));
      double ground = below.isPassable() ? Double.NEGATIVE_INFINITY : below.getBoundingBox().getMaxY();
      if (ny - ground > 0.01) {
         this.vy = Math.max((double)-1.5F, this.vy - 0.08);
         ny += this.vy;
         Block land = w.getBlockAt((int)Math.floor(nx), (int)Math.floor(ny), (int)Math.floor(nz));
         if (!land.isPassable()) {
            ny = land.getBoundingBox().getMaxY();
            this.vy = (double)0.0F;
         }
      } else {
         this.vy = (double)0.0F;
      }

      if (below.isLiquid()) {
         this.speed *= 0.8;
      }

      double moved = Math.hypot(nx - loc.getX(), nz - loc.getZ());
      if (moved > (double)0.0F) {
         this.fuel = Math.max((double)0.0F, this.fuel - moved * (this.formula ? (double)1.0F : 0.6));
      }

      this.wheelRot += (float)(this.speed / 0.35);
      boolean changed = moved > 5.0E-4 || Math.abs(ny - loc.getY()) > 5.0E-4 || Math.abs(steerInput) > 0.0F || this.dirty;
      if (changed) {
         Location to = new Location(w, nx, ny, nz, this.yaw, 0.0F);
         this.seat.teleport(to.clone().add((double)0.0F, (double)0.25F, (double)0.0F), new TeleportFlag[]{EntityState.RETAIN_PASSENGERS});
         this.hitbox.teleport(to);
         this.pose(to);
         this.dirty = false;
      }

      if (driver != null && ++this.hud >= 10) {
         this.hud = 0;
         int kmh = (int)Math.round(Math.abs(this.speed) * (double)20.0F * 3.6);
         driver.sendActionBar(Component.text(kmh + " km/h · Benzin " + (int)(this.fuel * (double)100.0F / (double)this.tank()) + " %", this.fuel > (double)0.0F ? NamedTextColor.AQUA : NamedTextColor.RED));
      }

      if (engine && ++this.sound >= 40) {
         this.sound = 0;
         float pitch = (float)(0.6 + 1.1 * Math.min((double)1.0F, Math.abs(this.speed) / this.maxSpeed()));
         w.playSound(this.seat, "techcore:car_engine", SoundCategory.NEUTRAL, 0.8F, pitch);
      }

      if (moved > (double)0.0F && (int)(this.fuel / (double)50.0F) != (int)((this.fuel + moved * 0.6) / (double)50.0F)) {
         this.save();
      }

   }

   void pose(Location at) {
      Quaternionf rot = (new Quaternionf()).rotateY((float)Math.toRadians((double)(-this.yaw)));
      place(this.front, at, rot, new Vector3f(-0.4375F, 0.5F, 0.8125F), new Quaternionf());
      place(this.rear, at, rot, new Vector3f(-0.5F, 0.5F, -1.5F), new Quaternionf());

      for(int i = 0; i < 4; ++i) {
         Quaternionf local = new Quaternionf();
         if (i < 2) {
            local.rotateY((float)Math.toRadians((double)(-this.steer * 25.0F)));
         }

         local.rotateX(this.wheelRot);
         if (this.formula) {
            place(this.wheels[i], at, rot, new Vector3f(WHEELS[i][0] * 1.08F, WHEELS[i][1] + 0.07F, WHEELS[i][2]), local, 1.0F);
         } else {
            place(this.wheels[i], at, rot, new Vector3f(WHEELS[i][0], WHEELS[i][1], WHEELS[i][2]), local);
         }
      }

   }

   private static void place(ItemDisplay d, Location at, Quaternionf rot, Vector3f offset, Quaternionf local) {
      place(d, at, rot, offset, local, 0.8F);
   }

   private static void place(ItemDisplay d, Location at, Quaternionf rot, Vector3f offset, Quaternionf local, float scale) {
      Vector3f t = (new Vector3f(offset)).mul(0.8F);
      rot.transform(t);
      Quaternionf left = (new Quaternionf(rot)).mul(local);
      if (d.getLocation().distanceSquared(at) > 1.0E-6) {
         d.teleport(at);
      }

      d.setInterpolationDelay(0);
      d.setTransformation(new Transformation(t, left, new Vector3f(scale, scale, scale), new Quaternionf()));
   }
}
