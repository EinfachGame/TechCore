package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.TechCorePlugin;
import de.einfachgame.techcoreplugin.dev.Browser;
import de.einfachgame.techcoreplugin.econ.Bank;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/**
 * KiezCraft: /techcore, der Befehl des Spielmodus (vorher /kiez).
 * Ohne Zusatz in die eigene Stadt, sonst: verlassen, besuchen, besuch an|aus, shop, auftrag, anschluss,
 * info, konto, pack, web, hilfe und admin (Team).
 */
public class TechCoreCommand implements TabExecutor {
   private static final List<String> SUB = List.of("verlassen", "besuchen", "besuch", "shop", "auftrag", "anschluss", "info", "konto", "pack", "web", "hilfe");
   private static final List<String> ADMIN_SUB = List.of("geld", "kapitel", "auftrag", "figuren", "welt", "stufe", "neuladen");
   private final KiezStoryPlugin plugin;

   public TechCoreCommand(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   private boolean inWorld(Player p) {
      return this.plugin.welten().isCityWorld(p.getWorld());
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
         return this.admin(sender, args);
      } else if (!(sender instanceof Player)) {
         sender.sendMessage("Nur im Spiel nutzbar. Für die Konsole: /techcore admin ...");
         return true;
      } else {
         Player p = (Player)sender;
         PlayerData d = this.plugin.store().get(p);
         switch (args.length == 0 ? "" : args[0].toLowerCase()) {
            case "":
            case "start":
            case "heim":
               this.plugin.enter(p);
               break;
            case "verlassen":
            case "raus":
               if (!this.inWorld(p)) {
                  Msg.send(p, "<gray>Du bist gerade nicht in der TechCore-Welt.");
               } else {
                  this.plugin.leave(p);
               }
               break;
            case "besuchen":
            case "visit":
               if (args.length < 2) {
                  this.visitList(p);
               } else {
                  this.visit(p, args[1]);
               }
               break;
            case "besuch":
               this.visits(p, d, args.length < 2 ? "" : args[1].toLowerCase());
               break;
            case "shop":
            case "haendler":
            case "händler":
               if (this.plugin.inOwnWorld(p, d) && d.built) {
                  this.plugin.shop().open(p);
               } else {
                  Msg.send(p, "<red>Ottos Kiosk gibt es nur in deiner eigenen Stadt. Geh mit <white>/techcore</white> hin.");
               }
               break;
            case "auftrag":
               QuestManager.Quest q = this.plugin.quests().current(d);
               if (q == null) {
                  Msg.send(p, "<gray>Gerade gibt es keinen Auftrag – neue Kapitel folgen.");
               } else {
                  Msg.send(p, "<yellow>Kapitel " + d.chapter + " – " + this.plugin.quests().chapterName(d));
                  int done = this.plugin.inOwnWorld(p, d) ? this.plugin.quests().progress(p, d, q) : Math.max(0, d.lastProgress);
                  Msg.send(p, "<yellow>Auftrag:</yellow> <white>" + q.title + "</white> <gray>(" + Math.min(done, q.target) + "/" + q.target + ")");
                  q.text.forEach((line) -> Msg.otto(p, line));
               }
               break;
            case "anschluss":
               if (!this.plugin.inOwnWorld(p, d) || !d.built) {
                  Msg.send(p, "<red>Das geht nur in deiner eigenen Stadt (/techcore).");
               } else {
                  House h = this.plugin.city().nearestUnpowered(p, d);
                  if (h == null) {
                     Msg.send(p, "<green>Alle deine Gebäude haben Strom!");
                  } else {
                     Location target = new Location(p.getWorld(), (double)h.ax + (double)0.5F, (double)h.ay, (double)h.az + (double)0.5F);
                     p.setCompassTarget(target);
                     int dist = (int)p.getLocation().distance(target);
                     Msg.send(p, "<yellow>Nächster Hausanschluss ohne Strom:</yellow> <white>" + h.ax + " / " + h.ay + " / " + h.az + "</white> <gray>(" + dist + " Blöcke " + direction(p, target) + ")");
                     Msg.send(p, h.mapHouse ? "<gray>Er liegt unter dem Haus in der Hausanschluss-Kammer des Versorgungsgangs (Einstieg: Falltür an jeder Kreuzung). Er funkelt und hat ein Schild darüber. Dein Kompass zeigt jetzt dorthin." : "<gray>Er funkelt und hat ein Schild darüber. Dein Kompass zeigt jetzt dorthin.");
                  }
               }
               break;
            case "info":
               Msg.send(p, "<gold>Deine TechCore-Stadt</gold> <gray>(" + (d.plot < 0 ? "noch keine eigene Welt" : "eigene Welt " + this.plugin.welten().name(d.uuid)) + ", Besuch " + (d.visitsOff ? "abgelehnt" : "erlaubt") + ")");
               Msg.send(p, "<gray>Kiezmark: <gold>" + TechCoreBridge.kiezmark(p.getUniqueId()));
               Msg.send(p, "<gray>Kapitel: <white>" + d.chapter + " – " + this.plugin.quests().chapterName(d));
               Msg.send(p, "<gray>Einwohner: <aqua>" + d.residents + "</aqua>  Häuser mit Strom: <white>" + d.powered + "/" + d.houses.size());
               Msg.send(p, "<gray>Steuern bisher: <white>" + d.taxTotal + "</white>  Neubauten: <white>" + d.neubauten);
               break;
            case "konto":
               Bank.rememberName(p.getUniqueId(), p.getName());
               Msg.send(p, "<gold>Kontostand: " + TechCoreBridge.kiezmark(p.getUniqueId()) + " Kiezmark</gold> <gray>(Spielgeld, gilt nur im TechCore-Modus)");
               List<String> h = new ArrayList<>(Bank.history(p.getUniqueId()));
               for(int i = h.size() - 1; i >= Math.max(0, h.size() - 5); --i) {
                  Msg.send(p, "<gray>" + Msg.escape((String)h.get(i)));
               }
               break;
            case "pack":
               if (TechCorePlugin.get() != null && TechCorePlugin.get().pack() != null) {
                  TechCorePlugin.get().pack().send(p);
                  Msg.send(p, "<aqua>Das TechCore-Ressourcenpaket kommt noch einmal.");
               } else {
                  Msg.send(p, "<red>Das Ressourcenpaket ist auf diesem Server ausgeschaltet.");
               }
               break;
            case "web":
               if (!this.inWorld(p)) {
                  Msg.send(p, "<red>Das TechCore-Netz gibt es nur in den Städten (/techcore).");
               } else if (args.length < 2) {
                  Msg.send(p, "<gray>/techcore web <adresse> – öffnet eine Seite im TechCore-Netz.");
               } else {
                  Browser.open(p, args[1]);
               }
               break;
            default:
               this.help(p);
         }

         return true;
      }
   }

   // ---- Besuche ------------------------------------------------------------------------------------

   private void visitList(Player p) {
      List<Component> names = new ArrayList<>();

      for(Player o : Bukkit.getOnlinePlayers()) {
         if (!o.equals(p)) {
            PlayerData od = this.plugin.store().get(o);
            if (od.built && (!od.visitsOff || FieldGuard.team(p))) {
               names.add(Component.text("[" + o.getName() + "]", NamedTextColor.GREEN).clickEvent(ClickEvent.runCommand("/techcore besuchen " + o.getName())));
            }
         }
      }

      if (names.isEmpty()) {
         Msg.send(p, "<gray>Gerade ist niemand mit offener Stadt online. Offline-Spieler besuchst du mit <white>/techcore besuchen <Name></white>.");
      } else {
         Component line = Msg.c("<dark_gray>[<gold>TechCore</gold>]</dark_gray> <gray>Besuchen (anklicken oder <white>/techcore besuchen <Name></white>): ");

         for(Component c : names) {
            line = line.append(c).append(Component.space());
         }

         p.sendMessage(line);
      }
   }

   private void visit(Player p, String name) {
      Player online = Bukkit.getPlayerExact(name);
      PlayerData target = online != null ? this.plugin.store().get(online) : this.plugin.store().byName(name);
      if (target == null) {
         Msg.send(p, "<red>" + name + " hat keine TechCore-Stadt.");
      } else if (target.uuid.equals(p.getUniqueId())) {
         this.plugin.enter(p);
      } else if (target.plot >= 0 && target.built) {
         if (target.visitsOff && !FieldGuard.team(p)) {
            Msg.send(p, "<red>" + target.name + " möchte gerade keinen Besuch.");
         } else {
            if (!this.inWorld(p)) {
               this.plugin.rememberBack(d(p), p.getLocation());
            }

            // Die Welt des anderen wird bei Bedarf geladen.
            p.teleportAsync(this.plugin.spawn(target));
         }
      } else {
         Msg.send(p, "<red>" + target.name + " hat noch keine fertige Stadt.");
      }
   }

   private PlayerData d(Player p) {
      return this.plugin.store().get(p);
   }

   private void visits(Player p, PlayerData d, String arg) {
      boolean off;
      if (arg.equals("aus") || arg.equals("off")) {
         off = true;
      } else if (arg.equals("an") || arg.equals("on")) {
         off = false;
      } else {
         off = !d.visitsOff;
      }

      if (off) {
         this.plugin.guard().visitsOff(p, d);
         Msg.send(p, "<green>Besuche abgelehnt.</green> <gray>Gäste in deiner Stadt wurden nach Hause geschickt. Das Team kann trotzdem vorbeischauen.");
      } else {
         d.visitsOff = false;
         this.plugin.store().save(d);
         Msg.send(p, "<green>Andere dürfen deine Stadt wieder besuchen</green> <gray>(/techcore besuchen " + p.getName() + ").");
      }

   }

   private static String direction(Player p, Location t) {
      double dx = t.getX() - p.getLocation().getX();
      double dz = t.getZ() - p.getLocation().getZ();
      String ns = dz < (double)-3.0F ? "Norden" : (dz > (double)3.0F ? "Süden" : "");
      String ew = dx > (double)3.0F ? "Osten" : (dx < (double)-3.0F ? "Westen" : "");
      String dir = ns.isEmpty() ? ew : (ew.isEmpty() ? ns : ns.replace("en", "") + ew.toLowerCase());
      return dir.isEmpty() ? "direkt hier" : "Richtung " + dir;
   }

   private void help(CommandSender s) {
      Msg.send(s, "<gold>TechCore</gold> <gray>– Befehle:");
      Msg.send(s, "<white>/techcore</white> <gray>– in deine Stadt (beim ersten Mal wird sie gebaut)");
      Msg.send(s, "<white>/techcore verlassen</white> <gray>– zurück, wo du vorher warst");
      Msg.send(s, "<white>/techcore besuchen [Spieler]</white> <gray>– eine andere Stadt ansehen");
      Msg.send(s, "<white>/techcore besuch an|aus</white> <gray>– Besuche erlauben oder ablehnen");
      Msg.send(s, "<white>/techcore shop</white> <gray>– Ottos Kiosk öffnen");
      Msg.send(s, "<white>/techcore auftrag</white> <gray>– aktueller Auftrag");
      Msg.send(s, "<white>/techcore anschluss</white> <gray>– zum nächsten Hausanschluss ohne Strom");
      Msg.send(s, "<white>/techcore info</white> <gray>– Übersicht über deine Stadt");
      Msg.send(s, "<white>/techcore konto</white> <gray>– Kiezmark und letzte Buchungen");
      Msg.send(s, "<white>/techcore pack</white> <gray>– Ressourcenpaket neu laden (wenn Blöcke falsch aussehen)");
      if (s.hasPermission(FieldGuard.ADMIN)) {
         Msg.send(s, "<white>/techcore admin</white> <gray>– Befehle für das Team");
      }

   }

   // ---- Team ---------------------------------------------------------------------------------------

   private boolean admin(CommandSender s, String[] a) {
      if (!s.hasPermission(FieldGuard.ADMIN)) {
         Msg.send(s, "<red>Dafür hast du keine Rechte.");
         return true;
      } else if (a.length < 2) {
         Msg.send(s, "<white>/techcore admin geld <spieler> <betrag></white> <gray>– Kiezmark geben (oder abziehen mit -)");
         Msg.send(s, "<white>/techcore admin kapitel <spieler> <nummer></white> <gray>– Kapitel setzen");
         Msg.send(s, "<white>/techcore admin auftrag <spieler></white> <gray>– aktuellen Auftrag überspringen");
         Msg.send(s, "<white>/techcore admin figuren <spieler></white> <gray>– Otto und Händler neu aufstellen");
         Msg.send(s, "<white>/techcore admin welt <spieler></white> <gray>– Welt, Stadt und Besuch eines Spielers");
         Msg.send(s, "<white>/techcore admin stufe <spieler></white> <gray>– Stadt auf die Stufe des Kapitels bringen");
         Msg.send(s, "<white>/techcore admin neuladen</white> <gray>– quests.yml, shop.yml und config.yml neu laden");
         Msg.send(s, "<gray>Im Kreativ- oder Zuschauermodus gilt für das Team kein Feldschutz. Maschinen: <white>/techcoreadmin");
         return true;
      } else {
         String sub = a[1].toLowerCase();
         if (sub.equals("neuladen")) {
            this.plugin.reloadConfig();
            this.plugin.quests().load();
            this.plugin.shop().load();
            Msg.send(s, "<green>Neu geladen.");
            return true;
         } else if (a.length < 3) {
            Msg.send(s, "<red>Spielername fehlt.");
            return true;
         } else {
            Player online = Bukkit.getPlayerExact(a[2]);
            PlayerData d = online != null ? this.plugin.store().get(online) : this.plugin.store().byName(a[2]);
            if (d == null) {
               Msg.send(s, "<red>Spieler nicht gefunden (er muss schon einmal in der TechCore-Welt gewesen sein).");
               return true;
            } else {
               switch (sub) {
                  case "geld":
                     long amount = a.length > 3 ? parse(a[3]) : 0L;
                     TechCoreBridge.credit(d.uuid, d.name, amount, "Team-Buchung");
                     Msg.send(s, "<green>" + d.name + " hat jetzt " + TechCoreBridge.kiezmark(d.uuid) + " Kiezmark.");
                     break;
                  case "kapitel":
                     d.chapter = Math.max(1, (int)(a.length > 3 ? parse(a[3]) : 1L));
                     d.quest = 0;
                     d.progress = 0;
                     d.questStarted = false;
                     Msg.send(s, "<green>" + d.name + " ist jetzt in Kapitel " + d.chapter + ". Die Stadt wächst mit, sobald er in seiner Stadt ist (oder /techcore admin stufe).");
                     break;
                  case "auftrag":
                     QuestManager.Quest q = this.plugin.quests().current(d);
                     if (q != null) {
                        d.progress = q.target;
                        if (q.type != QuestManager.Type.GESPRAECH && q.type != QuestManager.Type.LIEFERN) {
                           ++d.quest;
                           d.progress = 0;
                           d.questStarted = false;
                        }

                        Msg.send(s, "<green>Auftrag „" + q.title + "“ übersprungen.");
                     }
                     break;
                  case "figuren":
                     if (d.built && this.plugin.cityWorld(d) != null) {
                        this.plugin.spawnNpcs(d);
                        Msg.send(s, "<green>Otto und der Kiosk stehen wieder.");
                     } else {
                        Msg.send(s, "<red>Die Welt von " + d.name + " ist gerade nicht geladen.");
                     }
                     break;
                  case "feld":
                  case "welt":
                     if (d.plot < 0) {
                        Msg.send(s, "<gray>" + d.name + " hat noch keine eigene Welt.");
                     } else {
                        de.einfachgame.kiezstory.map.City c = this.plugin.plan().existingCity(d);
                        boolean loaded = this.plugin.cityWorld(d) != null;
                        Msg.send(s, "<gray>" + d.name + ": Welt <white>" + this.plugin.welten().name(d.uuid) + "</white> (" + (loaded ? "geladen" : "nicht geladen") + "), Stadt " + (d.built ? "fertig" : "noch nicht gebaut") + ", Stadtstufe " + (c == null ? "-" : c.stage()) + ", Kapitel " + d.chapter + ", Besuch " + (d.visitsOff ? "abgelehnt" : "erlaubt") + ", Häuser " + d.houses.size());
                     }
                     break;
                  case "stufe":
                     if (this.plugin.cityWorld(d) == null) {
                        Msg.send(s, "<red>Die Welt von " + d.name + " ist gerade nicht geladen. Das passiert von selbst, wenn er seine Stadt betritt.");
                     } else {
                        this.plugin.syncStage(online, d);
                        Msg.send(s, "<green>Stadt von " + d.name + " wird auf Stufe " + Stadtplan.targetStage(d) + " gebracht (falls nötig).");
                     }
                     break;
                  default:
                     Msg.send(s, "<red>Unbekannter Admin-Befehl.");
               }

               this.plugin.store().save(d);
               return true;
            }
         }
      }
   }

   private static long parse(String s) {
      try {
         return Long.parseLong(s);
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      List<String> out = new ArrayList();
      if (args.length == 1) {
         for(String s : SUB) {
            if (s.startsWith(args[0].toLowerCase())) {
               out.add(s);
            }
         }

         if (sender.hasPermission(FieldGuard.ADMIN) && "admin".startsWith(args[0].toLowerCase())) {
            out.add("admin");
         }
      } else if (args.length == 2 && args[0].equalsIgnoreCase("besuch")) {
         for(String s : List.of("an", "aus")) {
            if (s.startsWith(args[1].toLowerCase())) {
               out.add(s);
            }
         }
      } else if (args.length == 2 && args[0].equalsIgnoreCase("besuchen")) {
         for(Player o : Bukkit.getOnlinePlayers()) {
            if (o.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
               out.add(o.getName());
            }
         }
      } else if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission(FieldGuard.ADMIN)) {
         for(String s : ADMIN_SUB) {
            if (s.startsWith(args[1].toLowerCase())) {
               out.add(s);
            }
         }
      } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
         return null;
      }

      return out;
   }

}
