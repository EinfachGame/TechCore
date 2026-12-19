package de.einfachgame.techcoreplugin.block;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Door;

public final class Blocks {
   public static final BlockFace[] FACES;
   public static final BlockFace[] HORIZONTAL;

   private Blocks() {
   }

   public static BlockDef.State stateOf(Block block) {
      if (block.getType() != Material.NOTE_BLOCK) {
         return null;
      } else {
         String key = BlockDef.noteKey(block.getBlockData().getAsString());
         return key == null ? null : Content.byNote(key);
      }
   }

   public static BlockDef defOf(Block block) {
      Material m = block.getType();
      if (m == Material.NOTE_BLOCK) {
         BlockDef.State s = stateOf(block);
         return s == null ? null : s.def();
      } else {
         return (BlockDef)Content.DOOR_BY_CARRIER.get(m);
      }
   }

   public static Block base(Block block) {
      BlockData var2 = block.getBlockData();
      if (var2 instanceof Door d) {
         if (d.getHalf() == Half.TOP) {
            return block.getRelative(BlockFace.DOWN);
         }
      }

      return block;
   }

   public static Tile place(Block block, BlockDef def, BlockFace facing) {
      BlockDef.State state;
      if (def.kind() != Kind.CABLE && def.kind() != Kind.PIPE && def.kind() != Kind.GAS_PIPE) {
         if (def.hasFacing()) {
            Map<String, String> props = parse(def.defaultState().key());
            props.put("facing", facing.name().toLowerCase());
            state = def.state(join(props));
         } else {
            state = def.defaultState();
         }
      } else {
         state = def.state(armsKey(block, def.kind()));
      }

      block.setBlockData(state.data(), false);
      Tile t = def.kind().hasTile() ? TileStore.get().create(block, def) : null;
      TileStore.get().touch();
      updateArmsAround(block);
      return t;
   }

   public static Tile forget(Block block) {
      Tile t = TileStore.get().remove(base(block));
      TileStore.get().touch();
      return t;
   }

   public static void setProp(Block block, String prop, String value) {
      BlockDef.State s = stateOf(block);
      if (s != null && !s.key().isEmpty()) {
         Map<String, String> props = parse(s.key());
         if (props.containsKey(prop) && !value.equals(props.get(prop))) {
            props.put(prop, value);
            BlockDef.State want = s.def().state(join(props));
            if (!want.data().equals(block.getBlockData())) {
               block.setBlockData(want.data(), false);
            }

         }
      }
   }

   public static BlockFace facing(Block block) {
      BlockData var2 = block.getBlockData();
      if (var2 instanceof Directional d) {
         return d.getFacing();
      } else {
         BlockDef.State s = stateOf(block);
         if (s != null) {
            String f = (String)parse(s.key()).get("facing");
            if (f != null) {
               return BlockFace.valueOf(f.toUpperCase());
            }
         }

         return BlockFace.NORTH;
      }
   }

   public static void updateArmsAround(Block block) {
      for(BlockFace f : FACES) {
         updateArms(block.getRelative(f));
      }

      updateArms(block);
   }

   private static void updateArms(Block b) {
      BlockDef d = defOf(b);
      if (d != null && (d.kind() == Kind.CABLE || d.kind() == Kind.PIPE || d.kind() == Kind.GAS_PIPE)) {
         BlockDef.State want = d.state(armsKey(b, d.kind()));
         if (!want.data().equals(b.getBlockData())) {
            b.setBlockData(want.data(), false);
         }
      }

   }

   static String armsKey(Block block, Kind kind) {
      boolean var10000 = connects(block, BlockFace.DOWN, kind);
      return "down=" + var10000 + ",east=" + connects(block, BlockFace.EAST, kind) + ",north=" + connects(block, BlockFace.NORTH, kind) + ",south=" + connects(block, BlockFace.SOUTH, kind) + ",up=" + connects(block, BlockFace.UP, kind) + ",west=" + connects(block, BlockFace.WEST, kind);
   }

   private static boolean connects(Block block, BlockFace face, Kind kind) {
      BlockDef d = defOf(block.getRelative(face));
      if (d == null) {
         return false;
      } else if (kind == Kind.CABLE) {
         return d.kind().electric() || d.kind() == Kind.POWER_METER;
      } else {
         return (kind != Kind.PIPE || d.kind() != Kind.GAS_PIPE) && (kind != Kind.GAS_PIPE || d.kind() != Kind.PIPE) ? d.kind().fluid() : false;
      }
   }

   static Map<String, String> parse(String key) {
      Map<String, String> m = new TreeMap();
      if (key.isEmpty()) {
         return m;
      } else {
         for(String part : key.split(",")) {
            int i = part.indexOf(61);
            m.put(part.substring(0, i), part.substring(i + 1));
         }

         return m;
      }
   }

   static String join(Map<String, String> props) {
      StringBuilder sb = new StringBuilder();

      for(Map.Entry<String, String> e : props.entrySet()) {
         if (!sb.isEmpty()) {
            sb.append(',');
         }

         sb.append((String)e.getKey()).append('=').append((String)e.getValue());
      }

      return sb.toString();
   }

   static {
      FACES = new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};
      HORIZONTAL = new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
   }
}
