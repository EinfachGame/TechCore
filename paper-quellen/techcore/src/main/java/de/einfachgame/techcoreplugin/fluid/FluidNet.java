package de.einfachgame.techcoreplugin.fluid;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.block.Kind;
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

public final class FluidNet {
   private static final int MAX_PIPES = 2048;
   private static final Map<Long, List<Sink>> CACHE = new HashMap();
   private static int builtFor = -1;

   private FluidNet() {
   }

   public static int push(Tile source, BlockFace face, Tank tank, int max) {
      if (tank.amount() > 0 && max > 0) {
         FluidType type = tank.type();
         Block next = source.block().getRelative(face);
         BlockDef d = Blocks.defOf(next);
         if (d == null) {
            return 0;
         } else if (d.kind() == Kind.GAS_PIPE && !type.isGas()) {
            return 0;
         } else {
            List<Sink> sinks;
            if (d.kind() != Kind.PIPE && d.kind() != Kind.GAS_PIPE) {
               Tile t = TileStore.get().at(Blocks.base(next));
               sinks = t == null ? List.of() : List.of(new Sink(t, face.getOppositeFace()));
            } else {
               sinks = sinks(next, d.kind());
            }

            int moved;
            int want;
            boolean var10000;
            label78: {
               want = Math.min(max, tank.amount());
               moved = 0;
               if (source instanceof FluidHolder) {
                  FluidHolder fh = (FluidHolder)source;
                  if (fh.isStorage()) {
                     var10000 = true;
                     break label78;
                  }
               }

               var10000 = false;
            }

            boolean fromStorage = var10000;
            List<Sink> open = new ArrayList();

            for(Sink s : sinks) {
               if (s.tile != source) {
                  Tile var15 = s.tile;
                  if (var15 instanceof FluidHolder) {
                     FluidHolder h = (FluidHolder)var15;
                     if ((!fromStorage || !h.isStorage()) && h.fill(type, 1, s.from, true) > 0) {
                        open.add(s);
                     }
                  }
               }
            }

            for(int round = 0; round < 3 && moved < want && !open.isEmpty(); ++round) {
               int share = Math.max(1, (want - moved) / open.size());
               List<Sink> still = new ArrayList();

               for(Sink s : open) {
                  FluidHolder h = (FluidHolder)s.tile;
                  int n = h.fill(type, Math.min(share, want - moved), s.from, false);
                  moved += n;
                  if (n >= share) {
                     still.add(s);
                  }
               }

               open = still;
            }

            tank.drain(type, moved, false);
            return moved;
         }
      } else {
         return 0;
      }
   }

   private static List<Sink> sinks(Block pipe, Kind pipeKind) {
      int v = TileStore.get().version();
      if (v != builtFor) {
         CACHE.clear();
         builtFor = v;
      }

      List<Sink> cached = (List)CACHE.get(pipe.getBlockKey());
      if (cached != null) {
         return cached;
      } else {
         List<Sink> sinks = new ArrayList();
         List<Long> pipes = new ArrayList();
         Set<Long> seen = new HashSet();
         Set<String> sinkSeen = new HashSet();
         ArrayDeque<Block> queue = new ArrayDeque();
         queue.add(pipe);
         seen.add(pipe.getBlockKey());

         while(!queue.isEmpty() && seen.size() < 2048) {
            Block b = (Block)queue.poll();
            pipes.add(b.getBlockKey());

            for(BlockFace f : Blocks.FACES) {
               Block n = b.getRelative(f);
               if (n.getWorld().isChunkLoaded(n.getX() >> 4, n.getZ() >> 4)) {
                  BlockDef d = Blocks.defOf(n);
                  if (d != null) {
                     if (d.kind() != Kind.PIPE && d.kind() != Kind.GAS_PIPE) {
                        if (d.kind().fluid()) {
                           Tile t = TileStore.get().at(Blocks.base(n));
                           if (t != null) {
                              long var10001 = t.key();
                              if (sinkSeen.add(var10001 + ":" + String.valueOf(f))) {
                                 sinks.add(new Sink(t, f.getOppositeFace()));
                              }
                           }
                        }
                     } else if (d.kind() == pipeKind && seen.add(n.getBlockKey())) {
                        queue.add(n);
                     }
                  }
               }
            }
         }

         for(long k : pipes) {
            CACHE.put(k, sinks);
         }

         return sinks;
      }
   }

   private static record Sink(Tile tile, BlockFace from) {
   }
}
