package de.einfachgame.techcoreplugin.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

public final class BlockDef {
   private static final Pattern NOTE = Pattern.compile("instrument=([a-z_]+).*?note=(\\d+)");
   private final String id;
   private final Kind kind;
   private final String name;
   private final String lore;
   private final Map<String, State> states = new LinkedHashMap();
   private final Material carrier;

   public BlockDef(String id, String name, String lore, Material carrier) {
      this.id = id;
      this.kind = Kind.DOOR;
      this.name = name;
      this.lore = lore;
      this.carrier = carrier;
   }

   /** Für Blöcke ohne Notenblock (z. B. Funkmast): keine Zustände, kein Träger-Block. */
   public BlockDef(String id, Kind kind, String name, String lore) {
      this.id = id;
      this.kind = kind;
      this.name = name;
      this.lore = lore;
      this.carrier = null;
   }

   public BlockDef(String id, Kind kind, String name, String lore, Map<String, String> stateData) {
      this.id = id;
      this.kind = kind;
      this.name = name;
      this.lore = lore;
      this.carrier = null;

      for(Map.Entry<String, String> e : stateData.entrySet()) {
         BlockData data = Bukkit.createBlockData((String)e.getValue());
         this.states.put((String)e.getKey(), new State(this, (String)e.getKey(), data, noteKey((String)e.getValue())));
      }

   }

   public static String noteKey(String blockDataString) {
      Matcher m = NOTE.matcher(blockDataString);
      return m.find() ? m.group(1) + "/" + m.group(2) : null;
   }

   public String id() {
      return this.id;
   }

   public Kind kind() {
      return this.kind;
   }

   public String name() {
      return this.name;
   }

   public String lore() {
      return this.lore;
   }

   public Material carrier() {
      return this.carrier;
   }

   public boolean hasFacing() {
      return !this.states.isEmpty() && ((String)this.states.keySet().iterator().next()).contains("facing=");
   }

   public List<State> allStates() {
      return Collections.unmodifiableList(new ArrayList(this.states.values()));
   }

   public State state(String key) {
      State s = (State)this.states.get(key);
      return s != null ? s : (State)this.states.values().iterator().next();
   }

   public State defaultState() {
      return (State)this.states.values().iterator().next();
   }

   public static record State(BlockDef def, String key, BlockData data, String noteKey) {
   }
}
