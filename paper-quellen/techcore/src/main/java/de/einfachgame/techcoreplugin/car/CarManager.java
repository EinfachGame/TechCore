package de.einfachgame.techcoreplugin.car;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.oil.Canister;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class CarManager implements Listener {
   private static CarManager instance;
   private final Map<UUID, Car> cars = new HashMap();
   private static final NamespacedKey K_PART = new NamespacedKey("techcore", "autoteil");

   public CarManager() {
      instance = this;
   }

   public static CarManager get() {
      return instance;
   }

   public void tick() {
      List<UUID> dead = new ArrayList();

      for(Map.Entry<UUID, Car> e : this.cars.entrySet()) {
         Car c = (Car)e.getValue();
         if (!c.valid()) {
            dead.add((UUID)e.getKey());
         } else {
            c.tick();
         }
      }

      Map var10001 = this.cars;
      Objects.requireNonNull(var10001);
      dead.forEach(var10001::remove);
   }

   public Car nearest(Location at, double radius) {
      Car best = null;
      double bd = radius * radius;

      for(Car c : this.cars.values()) {
         if (c.location().getWorld() == at.getWorld()) {
            double d = c.location().distanceSquared(at);
            if (d <= bd) {
               bd = d;
               best = c;
            }
         }
      }

      return best;
   }

   @EventHandler
   public void onUseItem(PlayerInteractEvent e) {
      if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && ("sports_car".equals(Items.id(e.getItem())) || "f1_car".equals(Items.id(e.getItem())))) {
         // KiezCraft: Autos nur in der TechCore-Welt, und nicht, wenn ein Schutz (fremdes Feld) den Klick gesperrt hat.
         boolean allowed = Worlds.active(e.getClickedBlock()) && e.useItemInHand() != org.bukkit.event.Event.Result.DENY;
         e.setCancelled(true);
         if (!allowed) {
            if (e.getHand() == EquipmentSlot.HAND && !Worlds.active(e.getClickedBlock())) {
               e.getPlayer().sendActionBar(Component.text(Worlds.HINT, NamedTextColor.RED));
            }

            return;
         }

         if (e.getHand() == EquipmentSlot.HAND) {
            Location at = e.getClickedBlock().getRelative(e.getBlockFace()).getLocation().add((double)0.5F, (double)0.0F, (double)0.5F);
            if (at.getBlock().isPassable() && at.clone().add((double)0.0F, (double)1.0F, (double)0.0F).getBlock().isPassable()) {
               Player p = e.getPlayer();
               ItemStack item = e.getItem();
               int fuel = (Integer)item.getItemMeta().getPersistentDataContainer().getOrDefault(Car.K_FUEL, PersistentDataType.INTEGER, 0);
               at.setYaw(p.getLocation().getYaw());
               this.spawn(at, fuel, "f1_car".equals(Items.id(item)));
               if (p.getGameMode() != GameMode.CREATIVE) {
                  item.setAmount(item.getAmount() - 1);
               }

            }
         }
      }
   }

   public Car spawn(Location at, int fuel) {
      return this.spawn(at, fuel, false);
   }

   public Car spawn(Location at, int fuel, boolean formula) {
      World w = at.getWorld();
      Location ground = at.clone();
      ground.setPitch(0.0F);
      ArmorStand seat = (ArmorStand)w.spawn(ground.clone().add((double)0.0F, (double)0.25F, (double)0.0F), ArmorStand.class, (s) -> {
         s.setInvisible(true);
         s.setMarker(true);
         s.setGravity(false);
         s.setInvulnerable(true);
         s.setSilent(true);
         s.setPersistent(true);
         s.getPersistentDataContainer().set(Car.K_CAR, PersistentDataType.BOOLEAN, true);
         s.getPersistentDataContainer().set(Car.K_FUEL, PersistentDataType.INTEGER, fuel);
         if (formula) {
            s.getPersistentDataContainer().set(Car.K_TYPE, PersistentDataType.STRING, "f1");
         }

      });
      Interaction hit = (Interaction)w.spawn(ground, Interaction.class, (ix) -> {
         ix.setInteractionWidth(2.2F);
         ix.setInteractionHeight(1.3F);
         ix.setResponsive(true);
         ix.setPersistent(true);
         ix.getPersistentDataContainer().set(K_PART, PersistentDataType.STRING, seat.getUniqueId().toString());
      });
      String kind = formula ? "car_f1_" : "car_sports_";
      ItemDisplay front = display(w, ground, kind + "front", seat);
      ItemDisplay rear = display(w, ground, kind + "rear", seat);
      ItemDisplay[] wheels = new ItemDisplay[4];

      for(int i = 0; i < 4; ++i) {
         wheels[i] = display(w, ground, kind + "wheel", seat);
      }

      String var10002 = String.valueOf(hit.getUniqueId());
      StringBuilder ids = new StringBuilder(var10002 + ";" + String.valueOf(front.getUniqueId()) + ";" + String.valueOf(rear.getUniqueId()));

      for(ItemDisplay d : wheels) {
         ids.append(';').append(d.getUniqueId());
      }

      seat.getPersistentDataContainer().set(Car.K_PARTS, PersistentDataType.STRING, ids.toString());
      Car car = new Car(seat, hit, front, rear, wheels);
      car.pose(ground);
      this.cars.put(seat.getUniqueId(), car);
      return car;
   }

   private static ItemDisplay display(World w, Location at, String model, ArmorStand seat) {
      return (ItemDisplay)w.spawn(at, ItemDisplay.class, (d) -> {
         ItemStack s = new ItemStack(Material.PAPER);
         s.editMeta((m) -> m.setItemModel(new NamespacedKey("techcore", model)));
         d.setItemStack(s);
         d.setItemDisplayTransform(ItemDisplayTransform.NONE);
         d.setTeleportDuration(2);
         d.setInterpolationDuration(2);
         d.setBrightness((Display.Brightness)null);
         d.setBillboard(Billboard.FIXED);
         d.setPersistent(true);
         d.getPersistentDataContainer().set(K_PART, PersistentDataType.STRING, seat.getUniqueId().toString());
      });
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onClickCar(PlayerInteractEntityEvent e) {
      String seatId = (String)e.getRightClicked().getPersistentDataContainer().get(K_PART, PersistentDataType.STRING);
      if (seatId != null) {
         e.setCancelled(true);
         if (e.getHand() == EquipmentSlot.HAND) {
            Car car = (Car)this.cars.get(UUID.fromString(seatId));
            if (car != null) {
               Player p = e.getPlayer();
               ItemStack hand = p.getInventory().getItemInMainHand();
               if (Canister.is(hand) && hand.getAmount() != 1) {
                  p.sendActionBar(Component.text("Nur einen Kanister in die Hand nehmen.", NamedTextColor.RED));
               } else if (Canister.is(hand)) {
                  int moved = car.refuel(Math.min(Canister.amount(hand), Canister.fluid(hand) == FluidType.GASOLINE ? Canister.amount(hand) : 0));
                  Canister.pour(hand, FluidType.GASOLINE, moved);
                  p.sendActionBar(Component.text(moved > 0 ? "Getankt: " + moved + " mB (jetzt " + car.fuel() + "/" + car.tank() + ")" : "Der Sportwagen braucht Benzin.", NamedTextColor.AQUA));
               } else if (p.isSneaking()) {
                  if (car.driver() == null) {
                     ItemStack item = Items.create(car.formula ? "f1_car" : "sports_car", 1);
                     int fuel = car.fuel();
                     item.editMeta((m) -> m.getPersistentDataContainer().set(Car.K_FUEL, PersistentDataType.INTEGER, fuel));
                     p.getInventory().addItem(new ItemStack[]{item}).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
                     this.remove(car);
                  }
               } else {
                  if (car.driver() == null) {
                     car.seat.addPassenger(p);
                     p.sendActionBar(Component.text("W/S fahren, A/D lenken, Leertaste bremst, Schleichen steigt aus.", NamedTextColor.AQUA));
                  }

               }
            }
         }
      }
   }

   private void remove(Car car) {
      this.cars.remove(car.seat.getUniqueId());
      car.entities().forEach(Entity::remove);
   }

   @EventHandler
   public void onLoad(EntitiesLoadEvent e) {
      for(Entity en : e.getEntities()) {
         if (en instanceof ArmorStand s) {
            if (s.getPersistentDataContainer().has(Car.K_CAR)) {
               this.restore(s);
            }
         }
      }

   }

   @EventHandler
   public void onUnload(EntitiesUnloadEvent e) {
      for(Entity en : e.getEntities()) {
         Car c = (Car)this.cars.remove(en.getUniqueId());
         if (c != null) {
            c.save();
         }
      }

   }

   public void restoreLoaded() {
      for(World w : Bukkit.getWorlds()) {
         for(ArmorStand s : w.getEntitiesByClass(ArmorStand.class)) {
            if (s.getPersistentDataContainer().has(Car.K_CAR)) {
               this.restore(s);
            }
         }
      }

   }

   public void saveAll() {
      this.cars.values().forEach(Car::save);
   }

   private void restore(ArmorStand seat) {
      if (!this.cars.containsKey(seat.getUniqueId())) {
         String ids = (String)seat.getPersistentDataContainer().getOrDefault(Car.K_PARTS, PersistentDataType.STRING, "");
         String[] p = ids.split(";");
         Entity[] parts = new Entity[7];
         boolean ok = p.length == 7;

         for(int i = 0; ok && i < 7; ++i) {
            parts[i] = Bukkit.getEntity(UUID.fromString(p[i]));
            ok = parts[i] != null;
         }

         if (ok) {
            Car car = new Car(seat, (Interaction)parts[0], (ItemDisplay)parts[1], (ItemDisplay)parts[2], new ItemDisplay[]{(ItemDisplay)parts[3], (ItemDisplay)parts[4], (ItemDisplay)parts[5], (ItemDisplay)parts[6]});
            this.cars.put(seat.getUniqueId(), car);
         } else {
            for(int i = 0; i < 7 && i < p.length; ++i) {
               try {
                  Entity old = Bukkit.getEntity(UUID.fromString(p[i]));
                  if (old != null) {
                     old.remove();
                  }
               } catch (IllegalArgumentException var9) {
               }
            }

            int fuel = (Integer)seat.getPersistentDataContainer().getOrDefault(Car.K_FUEL, PersistentDataType.INTEGER, 0);
            boolean f1 = "f1".equals(seat.getPersistentDataContainer().get(Car.K_TYPE, PersistentDataType.STRING));
            Location at = seat.getLocation().subtract((double)0.0F, (double)0.25F, (double)0.0F);
            seat.remove();
            this.spawn(at, fuel, f1);
         }
      }
   }
}
