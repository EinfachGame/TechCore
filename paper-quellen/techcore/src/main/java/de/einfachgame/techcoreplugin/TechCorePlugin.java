package de.einfachgame.techcoreplugin;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.BlockListener;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.block.Kind;
import de.einfachgame.techcoreplugin.car.CarManager;
import de.einfachgame.techcoreplugin.dev.Browser;
import de.einfachgame.techcoreplugin.dev.ComputerTile;
import de.einfachgame.techcoreplugin.dev.DevNet;
import de.einfachgame.techcoreplugin.dev.Sites;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.econ.Inbox;
import de.einfachgame.techcoreplugin.energy.EnergyGrid;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.gas.GasDeposits;
import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.oil.OilDeposits;
import de.einfachgame.techcoreplugin.pack.PackServer;
import de.einfachgame.techcoreplugin.reactor.ControllerTile;
import de.einfachgame.techcoreplugin.reactor.CrystalOrePopulator;
import de.einfachgame.techcoreplugin.security.Keypad;
import de.einfachgame.techcoreplugin.security.Lockable;
import de.einfachgame.techcoreplugin.security.NukeExplosion;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import de.einfachgame.techcoreplugin.ui.Ask;
import de.einfachgame.techcoreplugin.ui.Menu;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldInitEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class TechCorePlugin extends JavaPlugin implements Listener {
   private static TechCorePlugin instance;
   private TileStore store;
   private final EnergyGrid grid = new EnergyGrid();
   private CarManager cars;
   private PackServer pack;
   private long time;
   private final BlockPopulator orePopulator = new CrystalOrePopulator();

   public static TechCorePlugin get() {
      return instance;
   }

   public void onEnable() {
      instance = this;
      this.saveDefaultConfig();
      Worlds.load(this.getConfig());
      de.einfachgame.techcoreplugin.dev.Preisgarantie.load(this.getConfig());
      de.einfachgame.techcoreplugin.econ.Steuer.load(this.getConfig());

      try {
         InputStream in = this.getResource("content.json");

         try {
            Content.load(in);
         } catch (Throwable var10) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var8) {
                  var10.addSuppressed(var8);
               }
            }

            throw var10;
         }

         if (in != null) {
            in.close();
         }
      } catch (RuntimeException | IOException ex) {
         this.getLogger().severe("TechCore: content.json fehlt oder ist kaputt: " + String.valueOf(ex));
         this.getServer().getPluginManager().disablePlugin(this);
         return;
      }

      // KiezCraft: TechCore schützt seine Blöcke selbst (BlockListener.onPhysics, nur in TechCore-Welten).
      // Papers serverweites disable-noteblock-updates ist nicht mehr nötig und friert sonst alle Notenblöcke ein.
      if (this.ensureNoteblockSetting()) {
         this.getLogger().info("TechCore: Hinweis: 'disable-noteblock-updates: true' in config/paper-global.yml ist nicht mehr nötig"
            + " (TechCore schützt seine Blöcke selbst). Die Einstellung friert alle Notenblöcke auf dem Server ein.");
      }

      this.store = new TileStore(this.getLogger());
      File data = this.getDataFolder();
      Bank.load(data);
      Inbox.load(data);
      Sites.load(data);
      // KiezCraft: App Store und Abos sind ausgebaut (Christoph 13.12.2026), apps.json und abos.json bleiben liegen.
      Ask.init(this);
      this.getServer().getPluginManager().registerEvents(new Menu.Events(), this);
      this.getServer().getPluginManager().registerEvents(this, this);
      this.getServer().getPluginManager().registerEvents(new BlockListener(), this);
      this.getServer().getPluginManager().registerEvents(new de.einfachgame.techcoreplugin.funk.FunkmastListener(), this);
      this.getServer().getPluginManager().registerEvents(new Gui(), this);
      this.getServer().getPluginManager().registerEvents(new Keypad(), this);
      this.cars = new CarManager();
      this.getServer().getPluginManager().registerEvents(this.cars, this);
      // KiezCraft: die Rezepte der gewachsten Kupfertüren bleiben, sie werden in den anderen Welten gebraucht.
      this.registerRecipes();
      if (this.getConfig().getBoolean("ressourcenpaket.aktiv", true)) {
         try {
            InputStream in = this.getResource("techcore-pack.zip");

            try {
               // KiezCraft: getIp() = server-ip aus der server.properties, der Webserver bindet dann nur dort (Nitrado)
               this.pack = new PackServer(in, this.getConfig().getInt("ressourcenpaket.port", 8163), this.getServer().getIp(), this.getConfig().getString("ressourcenpaket.url", ""), this.getConfig().getString("ressourcenpaket.adresse", ""), this.getConfig().getBoolean("ressourcenpaket.pflicht", false), this.getConfig().getBoolean("ressourcenpaket.bloecke-nur-in-techcore-welt", true), this.getLogger());
               this.pack.start();
               this.getServer().getPluginManager().registerEvents(this.pack, this);
            } catch (Throwable var11) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var9) {
                     var11.addSuppressed(var9);
                  }
               }

               throw var11;
            }

            if (in != null) {
               in.close();
            }
         } catch (IOException ex) {
            this.getLogger().warning("TechCore: Ressourcenpaket fehlt: " + String.valueOf(ex));
         }
      }

      for(World w : Bukkit.getWorlds()) {
         if (Worlds.active(w)) {
            for(Chunk c : w.getLoadedChunks()) {
               this.store.loadChunk(c);
            }
         }

         this.addPopulator(w);
      }

      this.cars.restoreLoaded();
      this.getServer().getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
      Logger var10000 = this.getLogger();
      String var10001 = this.getPluginMeta().getVersion();
      var10000.info("TechCore " + var10001 + " bereit: " + Content.BLOCKS.size() + " Blöcke, aktiv in den Welten " + Worlds.names() + ".");
   }

   public void onDisable() {
      if (this.store != null) {
         this.store.saveAll();
      }

      if (this.cars != null) {
         this.cars.saveAll();
      }

      OilDeposits.saveAll();
      GasDeposits.saveAll();
      this.saveData(true);
      if (this.pack != null) {
         this.pack.stop();
      }

   }

   private void saveData(boolean all) {
      if (all) {
         Bank.save();
      } else {
         Bank.saveIfDirty();
      }

      Inbox.saveIfDirty();
      Sites.saveIfDirty();
   }

   private void tick() {
      ++this.time;
      DevNet.tick(this.time);
      // KiezCraft: Ein Fehler beim Speichern darf nicht den ganzen TechCore-Takt abbrechen.
      if (this.time % 200L == 0L) {
         try {
            this.saveData(false);
         } catch (RuntimeException ex) {
            this.getLogger().warning("TechCore: Fehler beim Speichern: " + String.valueOf(ex));
         }
      }

      for(Tile t : this.store.all()) {
         try {
            t.tick(this.time);
         } catch (RuntimeException ex) {
            Logger var10000 = this.getLogger();
            String var10001 = t.def().id();
            var10000.warning("TechCore: Fehler in Maschine " + var10001 + " bei " + String.valueOf(t.block().getLocation()) + ": " + String.valueOf(ex));
         }
      }

      if (this.time % 5L == 0L) {
         this.grid.tick();
      }

      this.cars.tick();
      NukeExplosion.tickAll();
      if (this.time % 10L == 0L) {
         this.players();
      }

      if (this.time % 10L == 0L) {
         for(Tile t : this.store.all()) {
            if (t.getInventory() != null && !t.getInventory().getViewers().isEmpty()) {
               Gui.refresh(t);
            }
         }
      }

   }

   private boolean ensureNoteblockSetting() {
      Path file = Path.of("config", "paper-global.yml");

      try {
         String text = Files.readString(file);
         // KiezCraft: nur lesen, nie umschreiben. Die Einstellung gilt für den ganzen Server.
         return text.contains("disable-noteblock-updates: true");
      } catch (IOException ex) {
         return false;
      }
   }

   private void registerRecipes() {
      for(Content.RecipeInfo r : Content.RECIPES) {
         ItemStack result = Items.create(r.result(), r.count());
         if (result != null) {
            ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, r.result()), result);
            recipe.shape((String[])r.pattern().toArray(new String[0]));
            boolean ok = true;

            for(Map.Entry<Character, String> k : r.key().entrySet()) {
               String id = (String)k.getValue();
               if (id.startsWith("techcore:")) {
                  ItemStack item = Items.create(id.substring(9), 1);
                  if (item == null) {
                     ok = false;
                     break;
                  }

                  recipe.setIngredient((Character)k.getKey(), new RecipeChoice.ExactChoice(item));
               } else {
                  Material m = Material.matchMaterial(id);
                  if (m == null) {
                     ok = false;
                     break;
                  }

                  recipe.setIngredient((Character)k.getKey(), m);
               }
            }

            if (ok) {
               Bukkit.addRecipe(recipe);
            } else {
               this.getLogger().warning("TechCore: Rezept für " + r.result() + " übersprungen (unbekannte Zutat).");
            }
         }
      }

   }

   /** KiezCraft: Namen beim Betreten merken, damit Überweisungen an einen Namen beim richtigen Spieler ankommen. */
   @EventHandler
   public void onJoin(PlayerJoinEvent e) {
      Bank.rememberName(e.getPlayer().getUniqueId(), e.getPlayer().getName());
   }

   @EventHandler
   public void onChunkLoad(ChunkLoadEvent e) {
      if (Worlds.active(e.getWorld())) {
         this.store.loadChunk(e.getChunk());
      }

   }

   @EventHandler
   public void onChunkUnload(ChunkUnloadEvent e) {
      if (Worlds.active(e.getWorld())) {
         this.store.unloadChunk(e.getChunk());
      }

   }

   @EventHandler
   public void onWorldSave(WorldSaveEvent e) {
      this.store.saveAll();
      this.cars.saveAll();
      OilDeposits.saveAll();
      GasDeposits.saveAll();
   }

   /**
    * Eine Welt wird entladen (z. B. eine Spielerwelt von KiezStory, in der niemand mehr ist):
    * alle Maschinen dieser Welt speichern und aus dem Speicher nehmen, solange die Chunks noch geladen sind.
    */
   @EventHandler
   public void onWorldUnload(WorldUnloadEvent e) {
      if (Worlds.active(e.getWorld())) {
         this.store.unloadWorld(e.getWorld());
      }

   }

   @EventHandler
   public void onWorldInit(WorldInitEvent e) {
      this.addPopulator(e.getWorld());
   }

   private void addPopulator(World w) {
      // KiezCraft: Reaktorkristall-Erz nur in neuen Chunks der TechCore-Welt, nicht mehr in Farmwelt und Co.
      if (Worlds.active(w) && w.getEnvironment() == Environment.NORMAL && !w.getPopulators().contains(this.orePopulator)) {
         w.getPopulators().add(this.orePopulator);
      }

   }

   private void players() {
      for(Player p : Bukkit.getOnlinePlayers()) {
         if (!Worlds.active(p.getWorld())) {
            continue;
         }

         Block under = p.getLocation().subtract((double)0.0F, 0.2, (double)0.0F).getBlock();
         BlockDef d = Blocks.defOf(under);
         if (d != null) {
            if (d.id().equals("asphalt")) {
               p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 15, 0, true, false, false));
            } else if (d.id().equals("reactor_debris")) {
               p.damage((double)1.0F);
               p.setFireTicks(Math.max(p.getFireTicks(), 40));
            }
         }
      }

   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      // KiezCraft: Team-Werkzeuge für Spielertexte (webseiten, webseite, posteingang).
      if (args.length != 0 && sender.hasPermission("techcore.admin") && de.einfachgame.techcoreplugin.dev.Moderation.handle(sender, args)) {
         return true;
      }

      if (args.length != 0 && !args[0].equalsIgnoreCase("liste")) {
         if (args[0].equalsIgnoreCase("konto") && sender instanceof Player) {
            Player p = (Player)sender;
            Bank.rememberName(p.getUniqueId(), p.getName());
            sender.sendMessage(Component.text("Kontostand: " + Bank.balance(p.getUniqueId()) + " Kiezmark (Spielgeld, gilt nur im TechCore-Modus)", NamedTextColor.GOLD));
            return true;
         } else {
            if (args[0].equalsIgnoreCase("web") && sender instanceof Player) {
               Player p = (Player)sender;
               if (args.length > 1) {
                  Browser.open(p, args[1]);
                  return true;
               }
            }

            if (args[0].equalsIgnoreCase("geld")) {
               if (sender.hasPermission("techcore.admin") && args.length >= 3) {
                  OfflinePlayer op = Bukkit.getOfflinePlayer(args[1]);
                  Bank.rememberName(op.getUniqueId(), op.getName() == null ? args[1] : op.getName());

                  long amount;
                  try {
                     amount = Long.parseLong(args[2]);
                  } catch (NumberFormatException var15) {
                     amount = 0L;
                  }

                  boolean ok = Bank.add(op.getUniqueId(), amount, "Admin-Buchung");
                  sender.sendMessage(Component.text(ok ? "Gebucht. Neuer Stand: " + Bank.balance(op.getUniqueId()) + " Kiezmark" : "Nicht möglich (Konto würde negativ).", NamedTextColor.AQUA));
                  return true;
               } else {
                  sender.sendMessage(Component.text("/techcoreadmin geld <Spieler> <Betrag>", NamedTextColor.GRAY));
                  return true;
               }
            } else if (Boolean.getBoolean("techcore.debug") && args[0].equalsIgnoreCase("debugprog") && args.length >= 6) {
               World w = (World)Bukkit.getWorlds().get(0);
               Tile t = this.store.at(w.getBlockAt(parse0(args[1]), parse0(args[2]), parse0(args[3])));
               if (t instanceof ComputerTile) {
                  ComputerTile c = (ComputerTile)t;
                  c.programs().put(args[4], String.join(" ", (CharSequence[])Arrays.copyOfRange(args, 5, args.length)));
                  String var55 = c.startProgram(args[4]);
                  sender.sendMessage("Start: " + var55);
               }

               return true;
            } else if (Boolean.getBoolean("techcore.debug") && args[0].equalsIgnoreCase("debugstatus") && args.length >= 4) {
               World w = (World)Bukkit.getWorlds().get(0);
               Tile t = this.store.at(w.getBlockAt(parse0(args[1]), parse0(args[2]), parse0(args[3])));
               if (t instanceof ComputerTile) {
                  ComputerTile c = (ComputerTile)t;
                  if (c.vm() != null) {
                     String var54 = String.valueOf(c.vm().console());
                     sender.sendMessage("Konsole: " + var54 + " vars=" + String.valueOf(c.vm().vars()) + " Schritte=" + c.vm().steps() + " läuft=" + c.vm().running());
                     return true;
                  }
               }

               if (t != null) {
                  t.status().forEach(sender::sendMessage);
               }

               return true;
            } else if (Boolean.getBoolean("techcore.debug") && args[0].equalsIgnoreCase("debugfluid") && args.length >= 6) {
               World w = (World)Bukkit.getWorlds().get(0);
               Tile t = this.store.at(w.getBlockAt(parse0(args[1]), parse0(args[2]), parse0(args[3])));
               if (t instanceof FluidHolder) {
                  FluidHolder h = (FluidHolder)t;
                  int var53 = h.fill(FluidType.valueOf(args[4]), parse0(args[5]), BlockFace.UP, false);
                  sender.sendMessage("Gefüllt: " + var53);
               }

               return true;
            } else if (Boolean.getBoolean("techcore.debug") && args[0].equalsIgnoreCase("debuggas")) {
               World w = (World)Bukkit.getWorlds().get(0);

               for(int r = 0; r < 60; ++r) {
                  for(int dx = -r; dx <= r; ++dx) {
                     for(int dz = -r; dz <= r; ++dz) {
                        int cap = GasDeposits.capacity(w, dx, dz);
                        if (cap > 0) {
                           sender.sendMessage("Gas bei Chunk " + dx + " " + dz + " = Block " + (dx * 16 + 4) + " " + (dz * 16 + 6) + " Kapazität " + cap);
                           return true;
                        }
                     }
                  }
               }

               return true;
            } else if (args[0].equalsIgnoreCase("pack")) {
               // KiezCraft: "pack info" zeigt Port und Adresse, "pack port <zahl>" wechselt den Port bis zum Neustart
               // (auch von der Konsole, um auf Nitrado einen erreichbaren Port zu finden).
               if (args.length >= 2 && (args[1].equalsIgnoreCase("info") || args[1].equalsIgnoreCase("port"))) {
                  if (this.pack == null) {
                     sender.sendMessage(Component.text("Das Ressourcenpaket ist aus (ressourcenpaket.aktiv in der config.yml).", NamedTextColor.RED));
                  } else if (args[1].equalsIgnoreCase("info")) {
                     sender.sendMessage(Component.text(this.pack.info(), NamedTextColor.AQUA));
                  } else if (args.length < 3) {
                     sender.sendMessage(Component.text("/techcoreadmin pack port <Port>", NamedTextColor.GRAY));
                  } else {
                     int port = parse0(args[2]);
                     String fehler = this.pack.moveTo(port);
                     sender.sendMessage(fehler == null ? Component.text("Paket-Webserver läuft jetzt auf Port " + port + ". Gilt bis zum Neustart, dauerhaft über ressourcenpaket.port in der config.yml. Spieler holen das Paket mit /techcore pack neu.", NamedTextColor.AQUA) : Component.text("Port " + args[2] + " geht nicht: " + fehler + ".", NamedTextColor.RED));
                  }
               } else if (sender instanceof Player) {
                  Player p = (Player)sender;
                  if (this.pack != null) {
                     this.pack.send(p);
                     sender.sendMessage(Component.text("Ressourcenpaket wird neu geschickt.", NamedTextColor.AQUA));
                  }
               }

               return true;
            } else if (args[0].equalsIgnoreCase("give")) {
               if (!sender.hasPermission("techcore.admin")) {
                  sender.sendMessage(Component.text("Dafür brauchst du Admin-Rechte.", NamedTextColor.RED));
                  return true;
               } else if (args.length < 3) {
                  sender.sendMessage(Component.text("/techcoreadmin give <Spieler> <Block> [Anzahl]", NamedTextColor.GRAY));
                  return true;
               } else {
                  Player target = Bukkit.getPlayerExact(args[1]);
                  ItemStack item = Items.create(args[2].replace("techcore:", ""), args.length > 3 ? parse(args[3]) : 1);
                  if (target != null && item != null) {
                     target.getInventory().addItem(new ItemStack[]{item}).values().forEach((rest) -> target.getWorld().dropItem(target.getLocation(), rest));
                     int var10001 = item.getAmount();
                     sender.sendMessage(Component.text(var10001 + "× " + args[2] + " an " + target.getName() + " gegeben.", NamedTextColor.AQUA));
                     return true;
                  } else {
                     sender.sendMessage(Component.text("Spieler oder Block unbekannt.", NamedTextColor.RED));
                     return true;
                  }
               }
            } else if (args[0].equalsIgnoreCase("setzen") || args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("fuellen") || args[0].equalsIgnoreCase("debugklick") && Boolean.getBoolean("techcore.debug")) {
               if (!sender.hasPermission("techcore.admin")) {
                  sender.sendMessage(Component.text("Dafür brauchst du Admin-Rechte.", NamedTextColor.RED));
                  return true;
               } else {
                  boolean set = args[0].equalsIgnoreCase("setzen");
                  boolean debugClick = args[0].equalsIgnoreCase("debugklick");
                  int o = !set && !debugClick ? 1 : 2;
                  if (args.length < o + 3) {
                     sender.sendMessage(Component.text(set ? "/techcoreadmin setzen <Block> <x> <y> <z> [Welt]" : "/techcoreadmin info <x> <y> <z> [Welt]", NamedTextColor.GRAY));
                     return true;
                  } else {
                     World var10000;
                     if (args.length > o + 3) {
                        var10000 = Bukkit.getWorld(args[o + 3]);
                     } else if (sender instanceof Player) {
                        Player p = (Player)sender;
                        var10000 = p.getWorld();
                     } else {
                        var10000 = Bukkit.getWorlds().stream().filter(Worlds::active).findFirst().orElse((World)Bukkit.getWorlds().get(0));
                     }

                     World world = var10000;
                     if (!Worlds.active(world)) {
                        sender.sendMessage(Component.text("Das geht nur in einer TechCore-Welt " + Worlds.names() + ".", NamedTextColor.RED));
                        return true;
                     }

                     Block b;
                     try {
                        b = world.getBlockAt(Integer.parseInt(args[o]), Integer.parseInt(args[o + 1]), Integer.parseInt(args[o + 2]));
                     } catch (RuntimeException var16) {
                        sender.sendMessage(Component.text("Ungültige Position oder Welt.", NamedTextColor.RED));
                        return true;
                     }

                     if (debugClick) {
                        Tile t = this.store.at(b);
                        if (t instanceof Lockable) {
                           Lockable l = (Lockable)t;
                           if (args[1].equals("-1")) {
                              l.onUnlocked((Player)null);
                              return true;
                           }
                        }

                        if (t != null) {
                           t.click(Integer.parseInt(args[1]), (Player)null);
                           t.status().forEach(sender::sendMessage);
                        }

                        return true;
                     } else if (args[0].equalsIgnoreCase("fuellen")) {
                        Tile t = this.store.at(b);
                        if (t == null) {
                           sender.sendMessage(Component.text("Keine Maschine.", NamedTextColor.RED));
                           return true;
                        } else {
                           t.addEnergy(t.capacity());
                           if (t instanceof ControllerTile) {
                              for(int s : t.openSlots()) {
                                 if (t.getInventory().getItem(s) == null) {
                                    t.getInventory().setItem(s, Items.create("reactor_fuel_cell", 1));
                                 }
                              }
                           }

                           sender.sendMessage(Component.text(t.def().name() + " aufgefüllt.", NamedTextColor.AQUA));
                           return true;
                        }
                     } else if (!set || !args[1].replace("techcore:", "").equals("sports_car") && !args[1].replace("techcore:", "").equals("f1_car")) {
                        if (set) {
                           BlockDef def = (BlockDef)Content.BLOCKS.get(args[1].replace("techcore:", ""));
                           if (def == null) {
                              sender.sendMessage(Component.text("Unbekannter Block.", NamedTextColor.RED));
                              return true;
                           }

                           Tile old = Blocks.forget(b);
                           if (old != null) {
                              sender.sendMessage(Component.text("Alte Maschine ersetzt.", NamedTextColor.GRAY));
                           }

                           if (def.kind() == Kind.DOOR) {
                              sender.sendMessage(Component.text("Türen bitte per Hand setzen.", NamedTextColor.RED));
                              return true;
                           }

                           Tile placed = Blocks.place(b, def, BlockFace.SOUTH);
                           if (placed instanceof Lockable) {
                              Lockable l = (Lockable)placed;
                              if (sender instanceof Player) {
                                 Player p = (Player)sender;
                                 l.lock().claim(p);
                              }
                           }

                           sender.sendMessage(Component.text(def.name() + " gesetzt.", NamedTextColor.AQUA));
                        } else {
                           BlockDef def = Blocks.defOf(b);
                           Tile t = this.store.at(b);
                           sender.sendMessage(Component.text(def == null ? "Kein TechCore-Block." : def.name() + " (" + def.id() + ")", NamedTextColor.AQUA));
                           if (t != null) {
                              t.status().forEach(sender::sendMessage);
                           }
                        }

                        return true;
                     } else {
                        boolean f1 = args[1].endsWith("f1_car");
                        this.cars.spawn(b.getLocation().add((double)0.5F, (double)0.0F, (double)0.5F), 0, f1);
                        sender.sendMessage(Component.text((f1 ? "Formel-1-Wagen" : "Sportwagen") + " aufgestellt.", NamedTextColor.AQUA));
                        return true;
                     }
                  }
               }
            } else {
               return false;
            }
         }
      } else {
         sender.sendMessage(Component.text("TechCore-Blöcke: " + String.join(", ", Content.ITEMS.keySet()), NamedTextColor.AQUA));
         sender.sendMessage(Component.text("/techcoreadmin give <Spieler> <Block> [Anzahl] · pack [info | port <Port>] · setzen <Block> <x> <y> <z> [Welt] · info <x> <y> <z> [Welt] · fuellen <x> <y> <z> · geld <Spieler> <Betrag> · konto", NamedTextColor.GRAY));
         sender.sendMessage(Component.text("Aufräumen: webseiten · webseite <adresse> loeschen|seite <seite> loeschen|gaestebuch leeren|titel <Titel> · posteingang <Spieler> leeren", NamedTextColor.GRAY));
         return true;
      }
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      List<String> out = new ArrayList();
      if (args.length == 1) {
         out.addAll(List.of("give", "pack", "liste", "setzen", "info", "fuellen", "konto", "web", "geld"));
      } else if (args.length == 2 && args[0].equalsIgnoreCase("pack")) {
         out.addAll(List.of("info", "port"));
      } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
         Bukkit.getOnlinePlayers().forEach((p) -> out.add(p.getName()));
      } else if (args.length == 2 && args[0].equalsIgnoreCase("setzen") || args.length == 3 && args[0].equalsIgnoreCase("give")) {
         out.addAll(Content.ITEMS.keySet());
      }

      String last = args[args.length - 1].toLowerCase();
      out.removeIf((s) -> !s.toLowerCase().startsWith(last));
      return out;
   }

   private static int parse0(String s) {
      try {
         return Integer.parseInt(s.trim());
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private static int parse(String s) {
      try {
         return Math.max(1, Math.min(6400, Integer.parseInt(s)));
      } catch (NumberFormatException var2) {
         return 1;
      }
   }

   public static BlockDef block(String id) {
      return (BlockDef)Content.BLOCKS.get(id);
   }

   /** Der eingebaute Paket-Server, null wenn das Ressourcenpaket ausgeschaltet ist. */
   public PackServer pack() {
      return this.pack;
   }
}
