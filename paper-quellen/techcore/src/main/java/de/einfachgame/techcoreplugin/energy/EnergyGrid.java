package de.einfachgame.techcoreplugin.energy;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

public final class EnergyGrid {
   private static final int MAX_NODES = 4096;
   private List<List<Tile>> networks = new ArrayList();
   private int builtFor = -1;
   private static final Map<Long, List<Tile>> FROM_CACHE = new HashMap();
   private static int fromVersion = -1;

   public void tick() {
      TileStore store = TileStore.get();
      if (this.builtFor != store.version()) {
         this.rebuild(store);
         this.builtFor = store.version();
      }

      for(List<Tile> net : this.networks) {
         distribute(net);
      }

   }

   private void rebuild(TileStore store) {
      List<List<Tile>> result = new ArrayList();
      Set<Long> seenTiles = new HashSet();

      for(Tile start : store.all()) {
         if (!seenTiles.contains(start.key()) && start.def().kind().electric() && start.block().getChunk().isLoaded()) {
            List<Tile> net = new ArrayList();
            Set<Long> visited = new HashSet();
            ArrayDeque<Block> queue = new ArrayDeque();
            queue.add(start.block());
            visited.add(start.key());

            while(!queue.isEmpty() && visited.size() < 4096) {
               Block b = (Block)queue.poll();
               Tile t = store.at(b);
               if (t != null) {
                  net.add(t);
                  seenTiles.add(t.key());
               }

               for(BlockFace f : Blocks.FACES) {
                  Block n = b.getRelative(f);
                  if (n.getWorld().isChunkLoaded(n.getX() >> 4, n.getZ() >> 4)) {
                     long k = n.getBlockKey();
                     if (!visited.contains(k)) {
                        BlockDef d = Blocks.defOf(n);
                        if (d != null && d.kind().electric()) {
                           visited.add(k);
                           queue.add(n);
                        }
                     }
                  }
               }
            }

            if (net.size() > 1) {
               result.add(net);
            }
         }
      }

      this.networks = result;
   }

   public static List<Tile> tilesFrom(Block start) {
      TileStore store = TileStore.get();
      if (fromVersion != store.version()) {
         FROM_CACHE.clear();
         fromVersion = store.version();
      }

      List<Tile> cached = (List)FROM_CACHE.get(start.getBlockKey());
      if (cached != null) {
         return cached;
      } else {
         List<Tile> out = new ArrayList();
         BlockDef sd = Blocks.defOf(start);
         if (sd != null && sd.kind().electric()) {
            Set<Long> visited = new HashSet();
            ArrayDeque<Block> queue = new ArrayDeque();
            queue.add(start);
            visited.add(start.getBlockKey());

            while(!queue.isEmpty() && visited.size() < 4096) {
               Block b = (Block)queue.poll();
               Tile t = store.at(b);
               if (t != null) {
                  out.add(t);
               }

               for(BlockFace f : Blocks.FACES) {
                  Block n = b.getRelative(f);
                  if (n.getWorld().isChunkLoaded(n.getX() >> 4, n.getZ() >> 4) && visited.add(n.getBlockKey())) {
                     BlockDef d = Blocks.defOf(n);
                     if (d != null && d.kind().electric()) {
                        queue.add(n);
                     }
                  }
               }
            }
         }

         FROM_CACHE.put(start.getBlockKey(), out);
         return out;
      }
   }

   private static void distribute(List<Tile> net) {
      int supply = 0;
      int demand = 0;
      int stored = 0;
      int room = 0;

      for(Tile t : net) {
         switch (t.role()) {
            case PRODUCER:
               supply += t.energy();
               break;
            case CONSUMER:
               demand += t.freeSpace();
               break;
            case STORAGE:
               stored += t.energy();
               room += t.freeSpace();
         }
      }

      if (supply != 0 || demand != 0 && stored != 0) {
         int toConsumers = Math.min(demand, supply + stored);
         int fromProducers = Math.min(supply, toConsumers);
         int fromStorage = toConsumers - fromProducers;
         int toStorage = Math.min(room, supply - fromProducers);
         int takeProducers = fromProducers + toStorage;
         share(net, Tile.Role.CONSUMER, toConsumers, demand, true);
         share(net, Tile.Role.PRODUCER, takeProducers, supply, false);
         int storageDelta = toStorage - fromStorage;
         if (storageDelta > 0) {
            share(net, Tile.Role.STORAGE, storageDelta, room, true);
         } else if (storageDelta < 0) {
            share(net, Tile.Role.STORAGE, -storageDelta, stored, false);
         }

      }
   }

   private static void share(List<Tile> net, Tile.Role role, int amount, int total, boolean add) {
      if (amount > 0 && total > 0) {
         int left = amount;

         for(Tile t : net) {
            if (t.role() == role) {
               int base = add ? t.freeSpace() : t.energy();
               int part = (int)((long)amount * (long)base / (long)total);
               part = Math.min(part, left);
               t.addEnergy(add ? part : -part);
               left -= part;
            }
         }

         for(Tile t : net) {
            if (left <= 0) {
               break;
            }

            if (t.role() == role) {
               int can = add ? t.freeSpace() : t.energy();
               int part = Math.min(can, left);
               t.addEnergy(add ? part : -part);
               left -= part;
            }
         }

      }
   }
}
