package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.funk.Funkmast;
import de.einfachgame.techcoreplugin.funk.FunkmastTile;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.dev.ComputerTile;
import de.einfachgame.techcoreplugin.dev.NetDeviceTile;
import de.einfachgame.techcoreplugin.econ.AtmTile;
import de.einfachgame.techcoreplugin.energy.MeterTile;
import de.einfachgame.techcoreplugin.gas.FuelGeneratorTile;
import de.einfachgame.techcoreplugin.gas.GasMachineTile;
import de.einfachgame.techcoreplugin.oil.GasPumpTile;
import de.einfachgame.techcoreplugin.oil.OilPumpTile;
import de.einfachgame.techcoreplugin.oil.RefineryTile;
import de.einfachgame.techcoreplugin.oil.ScannerTile;
import de.einfachgame.techcoreplugin.oil.StorageTile;
import de.einfachgame.techcoreplugin.oil.WaterPumpTile;
import de.einfachgame.techcoreplugin.reactor.ControllerTile;
import de.einfachgame.techcoreplugin.reactor.PortTile;
import de.einfachgame.techcoreplugin.reactor.TurbineTile;
import de.einfachgame.techcoreplugin.security.CodeChestTile;
import de.einfachgame.techcoreplugin.security.DoorTile;
import de.einfachgame.techcoreplugin.security.NukeTile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class TileStore {
   private static final NamespacedKey K_TILES = new NamespacedKey("techcore", "maschinen");
   private static final NamespacedKey K_X = new NamespacedKey("techcore", "x");
   private static final NamespacedKey K_Y = new NamespacedKey("techcore", "y");
   private static final NamespacedKey K_Z = new NamespacedKey("techcore", "z");
   private static final NamespacedKey K_ID = new NamespacedKey("techcore", "block");
   private static TileStore instance;
   private final Map<World, Map<Long, Map<Long, Tile>>> tiles = new HashMap();
   /** Einträge, die beim Laden nicht verstanden wurden (unbekannte Maschine, Lesefehler): beim Speichern unverändert zurückschreiben statt löschen. */
   private final Map<String, List<PersistentDataContainer>> kept = new HashMap();
   private final Logger log;
   private int version;

   public TileStore(Logger log) {
      this.log = log;
      instance = this;
   }

   public static TileStore get() {
      return instance;
   }

   public int version() {
      return this.version;
   }

   public void touch() {
      ++this.version;
   }

   public Tile create(Block block, BlockDef def) {
      Tile t = newTile(def, block);
      if (t != null) {
         this.chunkMap(block.getWorld(), Chunk.getChunkKey(block.getX() >> 4, block.getZ() >> 4)).put(block.getBlockKey(), t);
      }

      this.touch();
      return t;
   }

   public Tile remove(Block block) {
      Map<Long, Tile> m = this.chunkMapIfPresent(block.getWorld(), Chunk.getChunkKey(block.getX() >> 4, block.getZ() >> 4));
      this.touch();
      return m == null ? null : (Tile)m.remove(block.getBlockKey());
   }

   public Tile at(Block block) {
      Map<Long, Tile> m = this.chunkMapIfPresent(block.getWorld(), Chunk.getChunkKey(block.getX() >> 4, block.getZ() >> 4));
      return m == null ? null : (Tile)m.get(block.getBlockKey());
   }

   public List<Tile> all() {
      List<Tile> out = new ArrayList();

      for(Map<Long, Map<Long, Tile>> w : this.tiles.values()) {
         for(Map<Long, Tile> c : w.values()) {
            out.addAll(c.values());
         }
      }

      return out;
   }

   private Map<Long, Tile> chunkMap(World world, long chunkKey) {
      return (Map)((Map)this.tiles.computeIfAbsent(world, (w) -> new HashMap())).computeIfAbsent(chunkKey, (k) -> new HashMap());
   }

   private Map<Long, Tile> chunkMapIfPresent(World world, long chunkKey) {
      Map<Long, Map<Long, Tile>> w = (Map)this.tiles.get(world);
      return w == null ? null : (Map)w.get(chunkKey);
   }

   static Tile newTile(BlockDef def, Block block) {
      Object var10000;
      switch (def.kind()) {
         case GENERATOR -> var10000 = new GeneratorTile(def, block);
         case SOLAR -> var10000 = new SolarTile(def, block);
         case BATTERY -> var10000 = new BatteryTile(def, block);
         case CRUSHER -> var10000 = new CrusherTile(def, block);
         case FURNACE -> var10000 = new FurnaceTile(def, block);
         case CODE_CHEST -> var10000 = new CodeChestTile(def, block);
         case DOOR -> var10000 = new DoorTile(def, block);
         case NUKE -> var10000 = new NukeTile(def, block);
         case WATER_PUMP -> var10000 = new WaterPumpTile(def, block);
         case OIL_PUMP -> var10000 = new OilPumpTile(def, block);
         case OIL_SCANNER -> var10000 = new ScannerTile(def, block);
         case STORAGE -> var10000 = new StorageTile(def, block);
         case REFINERY -> var10000 = new RefineryTile(def, block);
         case GAS_PUMP -> var10000 = new GasPumpTile(def, block);
         case REACTOR_CONTROLLER -> var10000 = new ControllerTile(def, block);
         case REACTOR_PORT -> var10000 = new PortTile(def, block);
         case REACTOR_TURBINE -> var10000 = new TurbineTile(def, block);
         case GAS_MACHINE -> var10000 = new GasMachineTile(def, block);
         case FUEL_GENERATOR -> var10000 = new FuelGeneratorTile(def, block);
         case POWER_METER -> var10000 = new MeterTile(def, block);
         case COMPUTER -> var10000 = new ComputerTile(def, block);
         case NET_DEVICE -> var10000 = new NetDeviceTile(def, block);
         case ATM -> var10000 = new AtmTile(def, block);
         case RADIO_TOWER -> var10000 = new FunkmastTile(def, block);
         default -> var10000 = null;
      }

      return (Tile)var10000;
   }

   private static String keptKey(Chunk chunk) {
      String var10000 = String.valueOf(chunk.getWorld().getUID());
      return var10000 + ":" + chunk.getChunkKey();
   }

   public void loadChunk(Chunk chunk) {
      PersistentDataContainer pdc = chunk.getPersistentDataContainer();
      PersistentDataContainer[] list = (PersistentDataContainer[])pdc.get(K_TILES, PersistentDataType.TAG_CONTAINER_ARRAY);
      if (list != null) {
         Map<Long, Tile> map = this.chunkMap(chunk.getWorld(), chunk.getChunkKey());
         List<PersistentDataContainer> keep = new ArrayList();

         for(PersistentDataContainer c : list) {
            try {
               Block block = chunk.getWorld().getBlockAt((Integer)c.get(K_X, PersistentDataType.INTEGER), (Integer)c.get(K_Y, PersistentDataType.INTEGER), (Integer)c.get(K_Z, PersistentDataType.INTEGER));
               String id = (String)c.get(K_ID, PersistentDataType.STRING);
               BlockDef def = (BlockDef)Content.BLOCKS.get(id);
               if (def == null && Funkmast.ID.equals(id)) {
                  def = Funkmast.def();
               }

               if (def == null) {
                  // Unbekannte Maschine (z. B. aus einer anderen TechCore-Version): Daten behalten.
                  keep.add(c);
               } else if (Blocks.defOf(block) == def || Funkmast.istBasis(def, block)) {
                  Tile t = newTile(def, block);
                  if (t != null) {
                     t.load(c);
                     map.put(block.getBlockKey(), t);
                  }
               }
            } catch (RuntimeException ex) {
               keep.add(c);
               Logger var10000 = this.log;
               int var10001 = chunk.getX();
               var10000.warning("TechCore: Maschine in Chunk " + var10001 + "," + chunk.getZ() + " konnte nicht geladen werden (Daten bleiben erhalten): " + String.valueOf(ex));
            }
         }

         if (!keep.isEmpty()) {
            this.kept.put(keptKey(chunk), keep);
         }

         this.touch();
      }
   }

   public void saveChunk(Chunk chunk) {
      Map<Long, Tile> map = this.chunkMapIfPresent(chunk.getWorld(), chunk.getChunkKey());
      if (map == null) {
         // Für diesen Chunk wurde nie etwas geladen oder gebaut: vorhandene Daten nicht anfassen.
         return;
      }

      PersistentDataContainer pdc = chunk.getPersistentDataContainer();
      List<PersistentDataContainer> kept = (List)this.kept.getOrDefault(keptKey(chunk), List.of());
      if (!map.isEmpty() || !kept.isEmpty()) {
         List<PersistentDataContainer> out = new ArrayList(kept);

         for(Tile t : map.values()) {
            PersistentDataContainer c = pdc.getAdapterContext().newPersistentDataContainer();
            c.set(K_X, PersistentDataType.INTEGER, t.x);
            c.set(K_Y, PersistentDataType.INTEGER, t.y);
            c.set(K_Z, PersistentDataType.INTEGER, t.z);
            c.set(K_ID, PersistentDataType.STRING, t.def().id());
            t.save(c);
            out.add(c);
         }

         pdc.set(K_TILES, PersistentDataType.TAG_CONTAINER_ARRAY, (PersistentDataContainer[])out.toArray(new PersistentDataContainer[0]));
      } else {
         if (pdc.has(K_TILES)) {
            pdc.remove(K_TILES);
         }

      }
   }

   public void unloadChunk(Chunk chunk) {
      // Erst alle Fenster schließen (Gegenstände am Mauszeiger gehen zurück), dann speichern.
      Map<Long, Tile> open = this.chunkMapIfPresent(chunk.getWorld(), chunk.getChunkKey());
      if (open != null) {
         for(Tile t : new ArrayList<>(open.values())) {
            t.closeViewers();
         }
      }

      this.saveChunk(chunk);
      Map<Long, Map<Long, Tile>> w = (Map)this.tiles.get(chunk.getWorld());
      if (w != null) {
         w.remove(chunk.getChunkKey());
         this.kept.remove(keptKey(chunk));
      }

      this.touch();
   }

   /** Speichert alle Maschinen einer Welt in ihre Chunks und vergisst sie (vor dem Entladen der Welt). */
   public void unloadWorld(World world) {
      Map<Long, Map<Long, Tile>> w = (Map)this.tiles.get(world);
      if (w != null) {
         for(long key : new ArrayList<>(w.keySet())) {
            int cx = (int)key;
            int cz = (int)(key >> 32);
            if (world.isChunkLoaded(cx, cz)) {
               this.unloadChunk(world.getChunkAt(cx, cz));
            }
         }

         this.tiles.remove(world);
      }

      this.kept.keySet().removeIf((k) -> k.startsWith(String.valueOf(world.getUID()) + ":"));
      this.touch();
   }

   public void saveAll() {
      for(Map.Entry<World, Map<Long, Map<Long, Tile>>> w : this.tiles.entrySet()) {
         for(long key : new ArrayList<>(w.getValue().keySet())) {
            int cx = (int)key;
            int cz = (int)(key >> 32);
            if (((World)w.getKey()).isChunkLoaded(cx, cz)) {
               this.saveChunk(((World)w.getKey()).getChunkAt(cx, cz));
            }
         }
      }

   }

   public Collection<Map<Long, Map<Long, Tile>>> worlds() {
      return this.tiles.values();
   }
}
