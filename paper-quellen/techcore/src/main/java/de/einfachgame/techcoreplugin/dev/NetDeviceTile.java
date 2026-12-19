package de.einfachgame.techcoreplugin.dev;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.tile.Owned;
import de.einfachgame.techcoreplugin.tile.Packed;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import de.einfachgame.techcoreplugin.ui.Ask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class NetDeviceTile extends Tile implements Owned {
   public static final int MAX_DB = 200;
   public static final int MAX_PROGRAMS = 32;
   private static final NamespacedKey K_DEV = new NamespacedKey("techcore", "netzgeraet");
   /** KiezCraft: Markierung an der Monitor-Anzeige (Blockschlüssel des Monitors), damit es keine doppelten gibt. */
   private static final NamespacedKey K_SCREEN = new NamespacedKey("techcore", "monitor");
   public final Type type;
   private boolean powered;
   private UUID owner;
   private int channel;
   private String name = "";
   private String text = "";
   private UUID display;
   private boolean textDirty = true;
   private final Map<String, String> db = new LinkedHashMap();
   private final Map<String, String> programs = new LinkedHashMap();

   public NetDeviceTile(BlockDef def, Block block) {
      super(def, block);
      Type var10001;
      switch (def.id()) {
         case "network_switch" -> var10001 = NetDeviceTile.Type.SWITCH;
         case "monitor" -> var10001 = NetDeviceTile.Type.MONITOR;
         case "keyboard" -> var10001 = NetDeviceTile.Type.KEYBOARD;
         case "mouse" -> var10001 = NetDeviceTile.Type.MOUSE;
         case "database" -> var10001 = NetDeviceTile.Type.DATABASE;
         case "program_storage" -> var10001 = NetDeviceTile.Type.PROGRAM_STORAGE;
         default -> var10001 = NetDeviceTile.Type.ROUTER;
      }

      this.type = var10001;
      String var5 = this.type == NetDeviceTile.Type.DATABASE ? "db" : "speicher";
      this.name = var5 + Math.floorMod(this.x * 31 + this.z * 17 + this.y, 1000);
   }

   public void setOwner(UUID id) {
      this.owner = id;
   }

   public UUID owner() {
      return this.owner;
   }

   public boolean powered() {
      return this.powered;
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return this.type.power > 0 ? 400 : 0;
   }

   public void tick(long time) {
      this.powered = this.type.power == 0 || this.energy >= this.type.power;
      if (this.powered && this.type.power > 0) {
         this.energy -= this.type.power;
      }

      if (this.type == NetDeviceTile.Type.MONITOR && (time + (long)this.x) % 20L == 0L) {
         this.updateDisplay();
      }

   }

   private void updateDisplay() {
      Entity e = this.display == null ? null : this.world.getEntity(this.display);
      if (!this.powered) {
         if (e != null) {
            e.remove();
            this.display = null;
         }

      } else {
         if (!(e instanceof TextDisplay)) {
            BlockFace f = this.facing();
            Location loc = new Location(this.world, (double)this.x + (double)0.5F + (double)f.getModX() * 0.52, (double)this.y + (double)0.25F, (double)this.z + (double)0.5F + (double)f.getModZ() * 0.52);
            loc.setYaw(yaw(f));
            // KiezCraft: Entities laden nach dem Chunk. Vorher entstand dann eine zweite Anzeige, sobald getEntity noch
            // nichts fand. Jetzt erst warten, bis die Entities da sind, und eine vorhandene Anzeige übernehmen.
            int cx = loc.getBlockX() >> 4;
            int cz = loc.getBlockZ() >> 4;
            if (!this.world.isChunkLoaded(cx, cz) || !this.world.getChunkAt(cx, cz).isEntitiesLoaded()) {
               return;
            }

            TextDisplay found = null;

            for(TextDisplay old : this.world.getNearbyEntitiesByType(TextDisplay.class, loc, 0.3)) {
               Long owner = (Long)old.getPersistentDataContainer().get(K_SCREEN, PersistentDataType.LONG);
               if (owner != null && owner == this.key()) {
                  if (found == null) {
                     found = old;
                  } else {
                     old.remove();
                  }
               }
            }

            if (found == null) {
               found = (TextDisplay)this.world.spawn(loc, TextDisplay.class, (t) -> {
                  t.setLineWidth(120);
                  t.setBackgroundColor(Color.fromARGB(224, 8, 20, 32));
                  t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.32F, 0.32F, 0.32F), new AxisAngle4f()));
                  t.setPersistent(true);
                  t.getPersistentDataContainer().set(K_SCREEN, PersistentDataType.LONG, this.key());
               });
            }

            this.display = found.getUniqueId();
            this.textDirty = true;
            e = found;
         }

         if (this.textDirty) {
            ((TextDisplay)e).text(Component.text(this.text.isEmpty() ? "TechCore Monitor\nKanal " + this.channel : this.text));
            this.textDirty = false;
         }

      }
   }

   private static float yaw(BlockFace f) {
      float var10000;
      switch (f) {
         case SOUTH -> var10000 = 0.0F;
         case WEST -> var10000 = 90.0F;
         case NORTH -> var10000 = 180.0F;
         default -> var10000 = 270.0F;
      }

      return var10000;
   }

   public void showText(String t) {
      String c = (t.length() > 240 ? t.substring(0, 240) : t).replace("\\n", "\n");
      if (!c.equals(this.text)) {
         this.text = c;
         this.textDirty = true;
      }

   }

   public void removed() {
      if (this.display != null) {
         Entity e = this.world.getEntity(this.display);
         if (e != null) {
            e.remove();
         }
      }

      if (this.type == NetDeviceTile.Type.ROUTER) {
         DevNet.forget(this);
      }

   }

   public int channel() {
      return this.channel;
   }

   public String name() {
      return this.name;
   }

   public String dbGet(String k) {
      return (String)this.db.getOrDefault(k, "");
   }

   public boolean dbSet(String key, String value) {
      String k = key.length() > 40 ? key.substring(0, 40) : key;
      if (value.isEmpty()) {
         this.db.remove(k);
         return true;
      } else if (!this.db.containsKey(k) && this.db.size() >= 200) {
         return false;
      } else {
         this.db.put(k, value.length() > 256 ? value.substring(0, 256) : value);
         return true;
      }
   }

   public Map<String, String> programs() {
      return this.programs;
   }

   public boolean putProgram(String n, String json) {
      if (json.length() <= 12000 && (this.programs.containsKey(n) || this.programs.size() < 32)) {
         this.programs.put(n, json);
         return true;
      } else {
         return false;
      }
   }

   public void open(Player p) {
      switch (this.type.ordinal()) {
         case 2:
            this.channel = Math.floorMod(this.channel + (p.isSneaking() ? -1 : 1), 64);
            this.textDirty = true;
            p.sendActionBar(Component.text("Monitor-Kanal: " + this.channel));
            break;
         case 3:
         case 4:
            for(int dx = -2; dx <= 2; ++dx) {
               for(int dy = -1; dy <= 1; ++dy) {
                  for(int dz = -2; dz <= 2; ++dz) {
                     Tile t = TileStore.get().at(this.world.getBlockAt(this.x + dx, this.y + dy, this.z + dz));
                     if (t instanceof ComputerTile c) {
                        c.open(p);
                        return;
                     }
                  }
               }
            }

            p.sendActionBar(Component.text("Kein Rechner direkt daneben.", NamedTextColor.RED));
            break;
         case 5:
         case 6:
            if (this.owner != null && !this.owner.equals(p.getUniqueId())) {
               p.sendMessage(Component.text(this.describe(), NamedTextColor.AQUA));
               return;
            }

            Ask.open(p, this.def.name(), this.describe(), List.of(new Ask.Field("name", "Name im Netz", this.name, 20)), (v) -> {
               String c = ((String)v.get("name")).toLowerCase().replaceAll("[^a-z0-9_-]", "");
               if (!c.isEmpty()) {
                  this.name = c;
                  p.sendActionBar(Component.text("Neuer Name: " + this.name));
               }

            });
            break;
         default:
            p.sendMessage(Component.text(this.describe(), NamedTextColor.AQUA));
      }

   }

   public String describe() {
      String var10000;
      switch (this.type.ordinal()) {
         case 0:
            var10000 = "Router: " + (this.powered ? "läuft" : "kein Strom") + " · Bandbreite " + DevNet.bandwidth(this) + " Anfragen/s (gerade " + DevNet.used(this) + ") · Reichweite 48 Blöcke";
            break;
         case 1:
            var10000 = "Netzwerk-Switch: " + (this.powered ? "läuft" : "kein Strom") + " · +10 Anfragen/s";
            break;
         case 2:
         case 3:
         case 4:
         default:
            var10000 = this.def.name();
            break;
         case 5:
            var10000 = "Datenbank \"" + this.name + "\": " + this.db.size() + " von 200 Einträgen" + (this.owner == null ? "" : " · Besitzer " + Bank.nameOf(this.owner));
            break;
         case 6:
            var10000 = "Programmspeicher \"" + this.name + "\": " + this.programs.size() + " von 32 · " + String.join(", ", this.programs.keySet());
      }

      return var10000;
   }

   public List<Component> status() {
      return List.of(Component.text(this.describe()));
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      JsonObject o = new JsonObject();
      if (this.owner != null) {
         o.addProperty("owner", this.owner.toString());
      }

      o.addProperty("channel", this.channel);
      o.addProperty("name", this.name);
      o.addProperty("text", this.text);
      if (this.display != null) {
         o.addProperty("display", this.display.toString());
      }

      JsonObject d = new JsonObject();
      this.db.forEach(d::addProperty);
      o.add("db", d);
      JsonObject pr = new JsonObject();
      this.programs.forEach(pr::addProperty);
      o.add("programs", pr);
      Packed.write(c, K_DEV, o.toString());
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      String raw = Packed.read(c, K_DEV);
      if (raw != null) {
         try {
            JsonObject o = JsonParser.parseString(raw).getAsJsonObject();
            this.owner = o.has("owner") ? UUID.fromString(o.get("owner").getAsString()) : null;
            this.channel = o.get("channel").getAsInt();
            this.name = o.get("name").getAsString();
            this.text = o.get("text").getAsString();
            this.display = o.has("display") ? UUID.fromString(o.get("display").getAsString()) : null;
            o.getAsJsonObject("db").entrySet().forEach((e) -> this.db.put((String)e.getKey(), ((JsonElement)e.getValue()).getAsString()));
            o.getAsJsonObject("programs").entrySet().forEach((e) -> this.programs.put((String)e.getKey(), ((JsonElement)e.getValue()).getAsString()));
         } catch (RuntimeException ex) {
            // KiezCraft: wie beim Rechner: Rohdaten behalten statt leer weitermachen und überschreiben.
            throw new IllegalStateException("Gerätedaten unlesbar", ex);
         }

      }
   }

   public static enum Type {
      ROUTER(4),
      SWITCH(2),
      MONITOR(1),
      KEYBOARD(0),
      MOUSE(0),
      DATABASE(2),
      PROGRAM_STORAGE(1);

      final int power;

      private Type(int power) {
         this.power = power;
      }
   }
}
