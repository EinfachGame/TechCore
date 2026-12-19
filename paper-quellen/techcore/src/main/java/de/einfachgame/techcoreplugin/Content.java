package de.einfachgame.techcoreplugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Kind;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

public final class Content {
   public static final Map<String, BlockDef> BLOCKS = new LinkedHashMap();
   public static final Map<String, ItemInfo> ITEMS = new LinkedHashMap();
   public static final List<RecipeInfo> RECIPES = new ArrayList();
   private static final Map<String, BlockDef.State> BY_NOTE = new LinkedHashMap();
   public static final Map<Material, BlockDef> DOOR_BY_CARRIER = new EnumMap(Material.class);

   private Content() {
   }

   public static void load(InputStream in) {
      JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();

      for(Map.Entry<String, JsonElement> e : root.getAsJsonObject("blocks").entrySet()) {
         JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
         Map<String, String> states = new LinkedHashMap();

         for(Map.Entry<String, JsonElement> s : o.getAsJsonObject("states").entrySet()) {
            states.put((String)s.getKey(), ((JsonElement)s.getValue()).getAsString());
         }

         BlockDef def = new BlockDef((String)e.getKey(), Kind.valueOf(o.get("kind").getAsString()), o.get("name").getAsString(), o.get("lore").getAsString(), states);
         BLOCKS.put(def.id(), def);
         ITEMS.put(def.id(), new ItemInfo(def.id(), def.name(), def.lore()));

         for(BlockDef.State st : def.allStates()) {
            BY_NOTE.put(st.noteKey(), st);
         }
      }

      for(Map.Entry<String, JsonElement> e : root.getAsJsonObject("doors").entrySet()) {
         JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
         Material carrier = Material.matchMaterial(o.get("carrier").getAsString());
         BlockDef def = new BlockDef((String)e.getKey(), o.get("name").getAsString(), o.get("lore").getAsString(), carrier);
         BLOCKS.put(def.id(), def);
         DOOR_BY_CARRIER.put(carrier, def);
         ITEMS.put(def.id(), new ItemInfo(def.id(), def.name(), def.lore()));
      }

      for(Map.Entry<String, JsonElement> e : root.getAsJsonObject("items").entrySet()) {
         JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
         ITEMS.put((String)e.getKey(), new ItemInfo((String)e.getKey(), o.get("name").getAsString(), o.get("lore").getAsString()));
      }

      for(JsonElement el : root.getAsJsonArray("recipes")) {
         JsonObject o = el.getAsJsonObject();
         List<String> pattern = new ArrayList();
         o.getAsJsonArray("pattern").forEach((p) -> pattern.add(p.getAsString()));
         Map<Character, String> key = new LinkedHashMap();

         for(Map.Entry<String, JsonElement> k : o.getAsJsonObject("key").entrySet()) {
            key.put(((String)k.getKey()).charAt(0), ((JsonElement)k.getValue()).getAsString());
         }

         RECIPES.add(new RecipeInfo(o.get("result").getAsString(), o.get("count").getAsInt(), pattern, key));
      }

   }

   public static BlockDef.State byNote(String noteKey) {
      return (BlockDef.State)BY_NOTE.get(noteKey);
   }

   public static record ItemInfo(String id, String name, String lore) {
   }

   public static record RecipeInfo(String result, int count, List<String> pattern, Map<Character, String> key) {
   }
}
