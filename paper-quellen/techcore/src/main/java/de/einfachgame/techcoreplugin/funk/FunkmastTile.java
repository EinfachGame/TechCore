package de.einfachgame.techcoreplugin.funk;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.tile.Owned;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Funkmast (wie in der TechCore-Mod): 3 Blöcke hoch, braucht 40 Strom pro Sekunde (2 pro Tick).
 * Mit Strom haben alle PCs in Reichweite Netz. Der Strom kommt über ein Kabel am untersten Block.
 */
public class FunkmastTile extends Tile implements Owned {
   public static final int VERBRAUCH_PRO_TICK = 2;
   private static final NamespacedKey K_BESITZER = new NamespacedKey("techcore", "besitzer");
   private boolean laeuft;
   private UUID besitzer;

   public FunkmastTile(BlockDef def, Block block) {
      super(def, block);
   }

   @Override
   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   @Override
   public int capacity() {
      return 400;
   }

   @Override
   public void tick(long time) {
      this.laeuft = this.energy >= VERBRAUCH_PRO_TICK;
      if (this.laeuft) {
         this.energy -= VERBRAUCH_PRO_TICK;
      }

      if ((time + this.x + this.z) % 200L == 0L) {
         Funkmast.pruefeAnzeige(this);
      }

      if (this.laeuft && (time + this.x) % 40L == 0L) {
         Location spitze = new Location(this.world, this.x + 0.5, this.y + 2.95, this.z + 0.5);
         this.world.spawnParticle(Particle.DUST, spitze, 1, 0.0, 0.0, 0.0, 0.0, new Particle.DustOptions(Color.RED, 1.2F));
      }
   }

   public boolean laeuft() {
      return this.laeuft;
   }

   public UUID besitzer() {
      return this.besitzer;
   }

   @Override
   public void setOwner(UUID id) {
      this.besitzer = id;
   }

   @Override
   public List<Component> status() {
      return List.of(
         this.laeuft
            ? Component.text("Sendet – PCs in Reichweite haben Netz", NamedTextColor.GREEN)
            : Component.text("Kein Strom – kein Netz", NamedTextColor.RED),
         Component.text("Energie: " + this.energy + " / " + this.capacity()),
         Component.text("Verbrauch: 40 Strom pro Sekunde"),
         Component.text("Reichweite: " + Funkmast.reichweite(this.world) + " Blöcke")
      );
   }

   @Override
   public void save(PersistentDataContainer c) {
      super.save(c);
      if (this.besitzer != null) {
         c.set(K_BESITZER, PersistentDataType.STRING, this.besitzer.toString());
      }
   }

   @Override
   public void load(PersistentDataContainer c) {
      super.load(c);
      String b = c.get(K_BESITZER, PersistentDataType.STRING);
      if (b != null) {
         try {
            this.besitzer = UUID.fromString(b);
         } catch (IllegalArgumentException ignored) {
            this.besitzer = null;
         }
      }
   }
}
