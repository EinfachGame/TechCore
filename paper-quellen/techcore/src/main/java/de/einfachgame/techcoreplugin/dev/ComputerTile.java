package de.einfachgame.techcoreplugin.dev;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.tile.Owned;
import de.einfachgame.techcoreplugin.tile.Packed;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ComputerTile extends Tile implements Owned {
   public static final int MAX_PROGRAMS = 8;
   private static final NamespacedKey K_PC = new NamespacedKey("techcore", "rechner");
   private final Model model;
   private UUID owner;
   private boolean running;
   private long uptime;
   private final Map<String, String> programs = new LinkedHashMap();
   private ProgramVm vm;
   private String autostart = "";

   public ComputerTile(BlockDef def, Block block) {
      super(def, block);
      Model var10001;
      switch (def.id()) {
         case "industrial_computer" -> var10001 = ComputerTile.Model.INDUSTRIAL;
         case "laptop" -> var10001 = ComputerTile.Model.LAPTOP;
         case "programming_terminal" -> var10001 = ComputerTile.Model.PROGRAMMING_TERMINAL;
         case "internet_terminal" -> var10001 = ComputerTile.Model.INTERNET_TERMINAL;
         case "server_rack" -> var10001 = ComputerTile.Model.SERVER;
         default -> var10001 = ComputerTile.Model.PC;
      }

      this.model = var10001;
   }

   public Model model() {
      return this.model;
   }

   public void setOwner(UUID id) {
      this.owner = id;
   }

   public UUID owner() {
      return this.owner;
   }

   public boolean running() {
      return this.running;
   }

   public Map<String, String> programs() {
      return this.programs;
   }

   public ProgramVm vm() {
      return this.vm;
   }

   public boolean mayProgram(Player p) {
      if (this.owner == null) {
         this.owner = p.getUniqueId();
      }

      return this.owner.equals(p.getUniqueId());
   }

   /** KiezCraft: Besitzer oder Admin; anders als {@link #mayProgram} übernimmt das keinen Rechner ohne Besitzer. */
   public boolean mayControl(Player p) {
      return this.owner != null && this.owner.equals(p.getUniqueId()) || p.hasPermission("techcore.admin");
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 400;
   }

   public void tick(long time) {
      this.running = this.energy >= this.model.power;
      if (this.running) {
         this.energy -= this.model.power;
         ++this.uptime;
      } else {
         this.uptime = 0L;
      }

      if (!this.autostart.isEmpty() && (this.vm == null || !this.vm.running()) && this.running && this.uptime > 40L) {
         this.startProgram(this.autostart);
      }

      if (this.vm != null && this.vm.running()) {
         if (!this.running) {
            this.vm.stop("kein Strom – startet neu, sobald wieder Strom da ist");
         } else {
            // KiezCraft: Rechengrenze je Spieler und für alle zusammen (DevNet.opsLeft); reicht sie nicht, wartet das
            // Programm einen Takt.
            int ops = DevNet.opsLeft(this.owner, this.model.ops);
            if (ops > 0) {
               DevNet.opsUsed(this.owner, this.vm.tick(ops, (v, type, args) -> DevNet.action(this, v, type, args)));
            }

            if (!this.vm.running()) {
               this.autostart = "";
            }
         }
      }

   }

   public String startProgram(String name) {
      String json = (String)this.programs.get(name);
      if (json == null) {
         this.autostart = "";
         return "Programm nicht gefunden: " + name;
      } else if (this.model.ops <= 0) {
         return "Auf diesem Gerät laufen keine Programme.";
      } else {
         try {
            if (this.vm != null && this.vm.running()) {
               this.vm.stop("ersetzt");
            }

            this.vm = ProgramVm.compile(name, json);
            this.vm.start();
            this.autostart = name;
            return null;
         } catch (RuntimeException e) {
            this.autostart = "";
            this.vm = null;
            return e.getMessage() == null ? "Programm fehlerhaft" : e.getMessage();
         }
      }
   }

   public void stopProgram() {
      this.autostart = "";
      if (this.vm != null) {
         this.vm.stop("angehalten");
      }

   }

   public void open(Player p) {
      Bank.rememberName(p.getUniqueId(), p.getName());
      if (!this.running) {
         p.sendActionBar(Component.text("Der Rechner hat keinen Strom (" + this.model.power + " je Tick)."));
      } else {
         (new Desktop(p, this)).open();
      }
   }

   public List<Component> status() {
      String var10000 = this.def.name();
      return List.of(Component.text(var10000 + ": " + (this.running ? "läuft" : "kein Strom") + " · Programm " + (this.vm != null && this.vm.running() ? this.vm.name() : "-")));
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      JsonObject o = new JsonObject();
      if (this.owner != null) {
         o.addProperty("owner", this.owner.toString());
      }

      JsonObject p = new JsonObject();
      this.programs.forEach(p::addProperty);
      o.add("programs", p);
      o.addProperty("autostart", this.vm != null && this.vm.running() ? this.vm.name() : this.autostart);
      Packed.write(c, K_PC, o.toString());
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      String raw = Packed.read(c, K_PC);
      if (raw != null) {
         try {
            JsonObject o = JsonParser.parseString(raw).getAsJsonObject();
            this.owner = o.has("owner") ? UUID.fromString(o.get("owner").getAsString()) : null;
            o.getAsJsonObject("programs").entrySet().forEach((e) -> this.programs.put((String)e.getKey(), ((JsonElement)e.getValue()).getAsString()));
            this.autostart = o.get("autostart").getAsString();
         } catch (RuntimeException ex) {
            // KiezCraft: Nicht leer weitermachen. Sonst stand der Rechner ohne Besitzer da (der Nächste übernahm ihn)
            // und das nächste Speichern überschrieb die Daten. TileStore behält die Rohdaten (Maschine lädt nicht).
            throw new IllegalStateException("Rechnerdaten unlesbar", ex);
         }

      }
   }

   public static enum Model {
      PC(5, 40),
      INDUSTRIAL(12, 200),
      LAPTOP(2, 25),
      PROGRAMMING_TERMINAL(6, 100),
      INTERNET_TERMINAL(3, 0),
      SERVER(15, 400);

      public final int power;
      public final int ops;

      private Model(int power, int ops) {
         this.power = power;
         this.ops = ops;
      }
   }
}
