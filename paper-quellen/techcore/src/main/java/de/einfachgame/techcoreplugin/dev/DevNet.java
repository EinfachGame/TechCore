package de.einfachgame.techcoreplugin.dev;

import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.econ.Inbox;
import de.einfachgame.techcoreplugin.energy.MeterTile;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Powerable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.MetadataValue;

public final class DevNet {
   public static final int ROUTER_RANGE = 48;
   public static final int ACTION_RANGE = 32;
   public static final int ACTION_ENERGY = 5;
   private static final Map<Long, Integer> USED = new HashMap();
   /** KiezCraft: Postfächer je Router (Router → Kanal → Nachrichten), höchstens 64 Kanäle je Router. */
   private static final Map<Long, Map<String, Deque<String>>> MAILBOX = new HashMap();
   private static final int CHANNELS_PER_ROUTER = 64;
   /**
    * KiezCraft: Rechenschritte je Takt. Ein Server-Rack macht bis zu 400; ohne Obergrenze konnten viele Racks in
    * Endlosschleifen den ganzen Server bremsen. Je Spieler 1200 (drei Racks voll), alle zusammen 8000.
    */
   private static final int OPS_PER_PLAYER = 1200;
   private static final int OPS_TOTAL = 8000;
   private static final Map<UUID, Integer> OPS = new HashMap();
   private static int opsTotal;

   private DevNet() {
   }

   public static void tick(long time) {
      OPS.clear();
      opsTotal = 0;
      if (time % 20L == 0L) {
         USED.clear();
      }

   }

   /** KiezCraft: Wie viele Rechenschritte darf ein Rechner von {@code owner} in diesem Takt noch machen? */
   static int opsLeft(UUID owner, int want) {
      int mine = owner == null ? 0 : (Integer)OPS.getOrDefault(owner, 0);
      return Math.max(0, Math.min(want, Math.min(OPS_TOTAL - opsTotal, OPS_PER_PLAYER - mine)));
   }

   static void opsUsed(UUID owner, int used) {
      opsTotal += used;
      if (owner != null) {
         OPS.merge(owner, used, Integer::sum);
      }

   }

   /** KiezCraft: Router abgebaut: seine Postfächer wegwerfen (vorher blieben sie bis zum Neustart im Speicher). */
   static void forget(NetDeviceTile router) {
      MAILBOX.remove(router.key());
   }

   public static NetDeviceTile routerFor(Tile near) {
      NetDeviceTile best = null;
      double bd = (double)2304.0F;

      for(Tile t : TileStore.get().all()) {
         if (t instanceof NetDeviceTile n) {
            if (n.type == NetDeviceTile.Type.ROUTER && n.powered() && t.world() == near.world() && Worlds.guard().canAffect(near.center(), t.block())) {
               double d = t.center().distanceSquared(near.center());
               if (d <= bd) {
                  bd = d;
                  best = n;
               }
            }
         }
      }

      return best;
   }

   public static int bandwidth(NetDeviceTile router) {
      int switches = 0;

      for(Tile t : TileStore.get().all()) {
         if (t instanceof NetDeviceTile n) {
            if (n.type == NetDeviceTile.Type.SWITCH && n.powered() && t.world() == router.world() && t.center().distanceSquared(router.center()) <= (double)256.0F) {
               ++switches;
            }
         }
      }

      return 20 + Math.min(4, switches) * 10;
   }

   public static int used(NetDeviceTile router) {
      return (Integer)USED.getOrDefault(router.key(), 0);
   }

   static boolean consume(NetDeviceTile router) {
      int u = used(router);
      if (u >= bandwidth(router)) {
         return false;
      } else {
         USED.put(router.key(), u + 1);
         return true;
      }
   }

   public static NetDeviceTile find(NetDeviceTile router, NetDeviceTile.Type type, String name, int channel) {
      for(Tile t : TileStore.get().all()) {
         if (t instanceof NetDeviceTile n) {
            // KiezCraft: Erst die Entfernung zum Router prüfen (billig), dann routerFor (geht alle Maschinen durch).
            // Vorher lief routerFor für jedes passende Gerät auf dem ganzen Server.
            if (n.type == type && n.powered() && t.world() == router.world() && t.center().distanceSquared(router.center()) <= (double)2304.0F && (name == null || n.name().equalsIgnoreCase(name)) && (channel < 0 || n.channel() == channel) && routerFor(n) == router) {
               return n;
            }
         }
      }

      return null;
   }

   static Deque<String> mailbox(NetDeviceTile router, String channel) {
      String ch = channel.trim().toLowerCase();
      String key = ch.length() > 32 ? ch.substring(0, 32) : ch;
      Map<String, Deque<String>> boxes = (Map)MAILBOX.computeIfAbsent(router.key(), (k) -> new HashMap());
      Deque<String> q = (Deque)boxes.get(key);
      if (q == null) {
         // Programme können beliebig viele Kanalnamen erzeugen: leere Postfächer aufräumen und oberhalb der Grenze
         // Nachrichten verwerfen. KiezCraft: Grenze je Router, damit ein Spieler nicht die Postfächer aller füllt.
         if (boxes.size() >= CHANNELS_PER_ROUTER) {
            boxes.values().removeIf(Deque::isEmpty);
         }

         q = new ArrayDeque();
         if (boxes.size() < CHANNELS_PER_ROUTER) {
            boxes.put(key, q);
         }
      }

      return q;
   }

   private static String a(String[] args, int i) {
      return i < args.length ? args[i] : "";
   }

   /** KiezCraft: übliche Markierung von Vanish-Plugins. */
   private static boolean isVanished(Player p) {
      for(MetadataValue v : p.getMetadata("vanished")) {
         if (v.asBoolean()) {
            return true;
         }
      }

      return false;
   }

   private static boolean on(String s) {
      String t = s.trim().toLowerCase();
      return t.equals("an") || t.equals("ein") || t.equals("on") || t.equals("1") || t.equals("wahr");
   }

   private static Block coords(ComputerTile pc, String x, String y, String z) {
      Block base = pc.block();
      int px = coord(x, base.getX());
      int py = coord(y, base.getY());
      int pz = coord(z, base.getZ());
      if (!pc.world().isChunkLoaded(px >> 4, pz >> 4)) {
         // KiezCraft: sonst lädt der Zugriff den Chunk sofort nach (bis zu 400-mal je Takt bei schnellen Bausteinen).
         throw new IllegalArgumentException("Dort ist die Welt gerade nicht geladen");
      }

      Block b = pc.world().getBlockAt(px, py, pz);
      if (b.getLocation().distanceSquared(base.getLocation()) > (double)1024.0F) {
         throw new IllegalArgumentException("Zu weit weg (höchstens 32 Blöcke vom Rechner)");
      } else if (!Worlds.guard().canAffect(pc.center(), b)) {
         throw new IllegalArgumentException("Das liegt nicht auf deinem Feld");
      } else {
         return b;
      }
   }

   private static int coord(String s, int base) {
      String t = s.trim();
      return t.startsWith("~") ? base + (int)ProgramVm.num(t.substring(1).isEmpty() ? "0" : t.substring(1)) : (int)Math.floor(ProgramVm.num(t));
   }

   private static BlockFace side(String s) {
      BlockFace var10000;
      switch (s.trim().toLowerCase()) {
         case "nord":
         case "norden":
         case "north":
         case "n":
            var10000 = BlockFace.NORTH;
            break;
         case "süd":
         case "sued":
         case "süden":
         case "south":
         case "s":
            var10000 = BlockFace.SOUTH;
            break;
         case "ost":
         case "osten":
         case "east":
         case "o":
         case "e":
            var10000 = BlockFace.EAST;
            break;
         case "west":
         case "westen":
         case "w":
            var10000 = BlockFace.WEST;
            break;
         case "oben":
         case "up":
         case "hoch":
            var10000 = BlockFace.UP;
            break;
         case "unten":
         case "down":
         case "runter":
            var10000 = BlockFace.DOWN;
            break;
         default:
            throw new IllegalArgumentException("Unbekannte Seite: " + s);
      }

      return var10000;
   }

   private static Object net(ComputerTile pc) {
      NetDeviceTile r = routerFor(pc);
      if (r == null) {
         return "Kein Router mit Strom in 48 Blöcken";
      } else {
         return consume(r) ? r : "WAIT";
      }
   }

   public static String action(ComputerTile pc, ProgramVm vm, String type, String[] args) {
      boolean cheap = type.equals("redstone_in") || type.equals("receive") || type.equals("user") || type.equals("monitor");
      if (!cheap) {
         if (pc.energy() < 5) {
            return "WAIT";
         }

         pc.addEnergy(-5);
      }

      switch (type) {
         case "machine":
         case "conveyor": {
            Tile t = TileStore.get().at(coords(pc, a(args, 0), a(args, 1), a(args, 2)));
            if (t == null) {
               return "Dort ist keine TechCore-Maschine";
            }

            t.remoteOff = !on(a(args, 3));
            break;
         }
         case "redstone_out": {
            Block b = coords(pc, a(args, 0), a(args, 1), a(args, 2));
            if (b.getType() != Material.LEVER) {
               return "Dort ist kein Hebel";
            }

            BlockData var51 = b.getBlockData();
            if (!(var51 instanceof Powerable)) {
               return "Dort ist kein Hebel";
            }

            Powerable pw = (Powerable)var51;
            pw.setPowered(on(a(args, 3)));
            b.setBlockData(pw, true);
            break;
         }
         case "redstone_in": {
            Block b = coords(pc, a(args, 0), a(args, 1), a(args, 2));
            vm.setVar(ProgramVm.varName(a(args, 3)), b.getBlockPower() > 0 ? "wahr" : "falsch");
            break;
         }
         case "read_energy": {
            Tile t = TileStore.get().at(coords(pc, a(args, 0), a(args, 1), a(args, 2)));
            vm.setVar(ProgramVm.varName(a(args, 3)), String.valueOf(t == null ? -1 : t.energy()));
            break;
         }
         case "transfer_energy": {
            Tile t = TileStore.get().at(coords(pc, a(args, 0), a(args, 1), a(args, 2)));
            if (!(t instanceof MeterTile)) {
               return "Dort steht kein Stromzähler";
            }

            MeterTile m = (MeterTile)t;
            if (pc.owner() == null || !pc.owner().equals(m.owner())) {
               return "Der Zähler gehört jemand anderem";
            }

            m.setRateFromProgram((int)ProgramVm.num(a(args, 3)));
            break;
         }
         case "read_tank": {
            Tile t = TileStore.get().at(coords(pc, a(args, 0), a(args, 1), a(args, 2)));
            int total = -1;
            String kind = "";
            if (t instanceof FluidHolder h) {
               total = 0;

               for(Tank tk : h.tanks()) {
                  total += tk.amount();
                  if (tk.amount() > 0 && kind.isEmpty()) {
                     kind = tk.type().name().toLowerCase();
                  }
               }
            }

            String var = ProgramVm.varName(a(args, 3));
            vm.setVar(var, String.valueOf(total));
            vm.setVar(var + "_art", kind);
            break;
         }
         case "transfer_fluid": {
            BlockFace from = side(a(args, 0));
            BlockFace to = side(a(args, 1));
            int max = (int)Math.max((double)1.0F, Math.min((double)1000.0F, ProgramVm.num(a(args, 2))));
            Tile s = TileStore.get().at(pc.block().getRelative(from));
            Tile d = TileStore.get().at(pc.block().getRelative(to));
            if (!(s instanceof FluidHolder)) {
               return "Neben dem Rechner fehlt ein Tank";
            }

            FluidHolder src = (FluidHolder)s;
            if (!(d instanceof FluidHolder)) {
               return "Neben dem Rechner fehlt ein Tank";
            }

            FluidHolder dst = (FluidHolder)d;

            for(Tank t : src.tanks()) {
               if (t.amount() > 0) {
                  int fits = dst.fill(t.type(), Math.min(max, t.amount()), from, true);
                  int took = src.drain(t.type(), fits, false);
                  dst.fill(t.type(), took, from, false);
                  vm.setVar("gepumpt", String.valueOf(took));
                  return null;
               }
            }
            break;
         }
         case "detect_item":
         case "read_inventory": {
            Block b = coords(pc, a(args, 0), a(args, 1), a(args, 2));
            BlockState max = b.getState();
            if (!(max instanceof Container)) {
               return "Dort ist kein Inventar";
            }

            Container c = (Container)max;
            Inventory inv = c.getInventory();
            if (type.equals("detect_item")) {
               Material m = Material.matchMaterial(a(args, 3).trim());
               if (m == null) {
                  return "Unbekannter Gegenstand: " + a(args, 3);
               }

               int n = 0;

               for(ItemStack st : inv.getContents()) {
                  if (st != null && st.getType() == m) {
                     n += st.getAmount();
                  }
               }

               vm.setVar(ProgramVm.varName(a(args, 4)), String.valueOf(n));
            } else {
               int items = 0;
               int used = 0;

               for(ItemStack st : inv.getContents()) {
                  if (st != null && !st.getType().isAir()) {
                     ++used;
                     items += st.getAmount();
                  }
               }

               String var = ProgramVm.varName(a(args, 3));
               vm.setVar(var, String.valueOf(items));
               vm.setVar(var + "_plaetze", used + "/" + inv.getSize());
            }
            break;
         }
         case "monitor": {
            // KiezCraft: Monitore laufen jetzt über das Netz (Bandbreite), vorher ohne jede Grenze bis zu 400-mal je Takt.
            Object net = net(pc);
            if (net instanceof String s) {
               return s.equals("WAIT") ? s : "Kein Router: Monitore brauchen ein Netz";
            }

            NetDeviceTile r = (NetDeviceTile)net;
            NetDeviceTile m = find(r, NetDeviceTile.Type.MONITOR, (String)null, Math.floorMod((int)ProgramVm.num(a(args, 0)), 64));
            if (m == null) {
               return "Kein Monitor mit Kanal " + a(args, 0) + " im Netz";
            }

            m.showText(a(args, 1));
            break;
         }
         case "send":
         case "receive": {
            Object r = net(pc);
            if (r instanceof String s) {
               return s;
            }

            Deque<String> q = mailbox((NetDeviceTile)r, a(args, 0));
            if (type.equals("send")) {
               q.addLast(a(args, 1));

               while(q.size() > 32) {
                  q.removeFirst();
               }
            } else {
               String v = (String)q.pollFirst();
               vm.setVar(ProgramVm.varName(a(args, 1)), v == null ? "" : v);
            }
            break;
         }
         case "connect":
         case "site": {
            Object r = net(pc);
            if (r instanceof String s) {
               return s;
            }

            if (type.equals("connect")) {
               vm.setVar(ProgramVm.varName(a(args, 1)), Sites.isOnline(a(args, 0)) ? "wahr" : "falsch");
            } else {
               String t = Sites.plainText(a(args, 0));
               vm.setVar(ProgramVm.varName(a(args, 1)), t == null ? "" : t);
            }
            break;
         }
         case "db_get":
         case "db_set": {
            Object r = net(pc);
            if (r instanceof String s) {
               return s;
            }

            NetDeviceTile db = find((NetDeviceTile)r, NetDeviceTile.Type.DATABASE, a(args, 0).trim(), -1);
            if (db == null) {
               return "Datenbank \"" + a(args, 0) + "\" nicht im Netz";
            }

            if (type.equals("db_get")) {
               vm.setVar(ProgramVm.varName(a(args, 2)), db.dbGet(a(args, 1)));
            } else {
               if (db.owner() != null && !db.owner().equals(pc.owner())) {
                  return "Die Datenbank gehört jemand anderem (nur lesen)";
               }

               if (!db.dbSet(a(args, 1), a(args, 2))) {
                  return "Datenbank voll";
               }
            }
            break;
         }
         case "user": {
            Player near = null;
            double best = (double)64.0F;
            Player owner = pc.owner() == null ? null : Bukkit.getPlayer(pc.owner());

            for(Player p : pc.world().getPlayers()) {
               // KiezCraft: Zuschauer und unsichtbare Teammitglieder (Vanish) nicht verraten.
               if (p.getGameMode() == GameMode.SPECTATOR || owner != null && !owner.canSee(p) || isVanished(p)) {
                  continue;
               }

               double d = p.getLocation().distanceSquared(pc.center());
               if (d < best) {
                  best = d;
                  near = p;
               }
            }

            vm.setVar(ProgramVm.varName(a(args, 0)), near == null ? "" : near.getName());
            break;
         }
         case "message": {
            Object r = net(pc);
            if (r instanceof String s) {
               return s;
            }

            UUID to = Bank.byName(a(args, 0).trim());
            if (to == null) {
               return "Spieler unbekannt: " + a(args, 0);
            }

            // KiezCraft: Programm-Nachrichten zählen zur Nachrichtengrenze des Besitzers (vorher eine je Takt an jeden
            // Spieler, Posteingang in Sekunden voll). Rechner ohne Besitzer schicken nichts.
            if (pc.owner() == null) {
               return "Rechner ohne Besitzer kann keine Nachrichten schicken";
            }

            if (Inbox.allow(pc.owner(), to)) {
               String prog = vm.name().length() > 24 ? vm.name().substring(0, 24) : vm.name();
               Inbox.deliver(to, "[Programm " + prog + " von " + Bank.nameOf(pc.owner()) + "] " + a(args, 1));
            }
            break;
         }
         default: {
            return "Baustein gibt es im Plugin nicht: " + type;
         }
      }

      return null;
   }

   public static String appNet(ComputerTile pc, UUID player, String op, String target, String key, String value) {
      NetDeviceTile r = routerFor(pc);
      if (r == null) {
         return "Kein Router";
      } else if (!consume(r)) {
         return "Netz ausgelastet";
      } else {
         switch (op) {
            case "db_get":
            case "db_set":
               NetDeviceTile db = find(r, NetDeviceTile.Type.DATABASE, target.trim(), -1);
               if (db == null) {
                  return "Datenbank fehlt";
               } else if (op.equals("db_get")) {
                  return db.dbGet(key);
               } else {
                  if (db.owner() != null && !db.owner().equals(player)) {
                     return "Nur lesen";
                  }

                  return db.dbSet(key, value) ? "ok" : "voll";
               }
            case "send":
               Deque<String> q = mailbox(r, target);
               q.addLast(value.length() > 256 ? value.substring(0, 256) : value);

               while(q.size() > 32) {
                  q.removeFirst();
               }

               return "ok";
            case "recv":
               String v = (String)mailbox(r, target).pollFirst();
               return v == null ? "" : v;
            default:
               return "?";
         }
      }
   }
}
