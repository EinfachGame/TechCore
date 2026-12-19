package de.einfachgame.techcoreplugin.tile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Längere Texte (Programme, Datenbanken) als gepackte Bytes im Chunk speichern.
 * Ein NBT-Text über 65535 Bytes wird beim Speichern sonst durch einen leeren Text ersetzt,
 * und Besitzer, Programme und Daten der Maschine sind weg.
 */
public final class Packed {
   private Packed() {
   }

   public static void write(PersistentDataContainer c, NamespacedKey key, String text) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();

      try (GZIPOutputStream out = new GZIPOutputStream(bytes)) {
         out.write(text.getBytes(StandardCharsets.UTF_8));
      } catch (IOException ex) {
         throw new UncheckedIOException(ex);
      }

      c.set(key, PersistentDataType.BYTE_ARRAY, bytes.toByteArray());
   }

   /**
    * Liest den Text; versteht auch das alte Format (einfacher Text). Null, wenn nichts da ist. KiezCraft: Unlesbare
    * Daten werfen einen Fehler, statt wie "nichts da" auszusehen (sonst überschrieb das nächste Speichern sie).
    */
   public static String read(PersistentDataContainer c, NamespacedKey key) {
      if (c.has(key, PersistentDataType.BYTE_ARRAY)) {
         try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(c.get(key, PersistentDataType.BYTE_ARRAY)))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
         } catch (IOException ex) {
            throw new UncheckedIOException("Gepackte Daten unlesbar", ex);
         }
      } else {
         return c.has(key, PersistentDataType.STRING) ? (String)c.get(key, PersistentDataType.STRING) : null;
      }
   }
}
