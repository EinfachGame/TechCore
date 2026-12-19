package de.einfachgame.techcoreplugin.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickCallback.Options;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class Ask {
   private static Plugin plugin;

   private Ask() {
   }

   public static void init(Plugin p) {
      plugin = p;
   }

   /**
    * KiezCraft: Text aus einem Eingabefenster säubern. Die Höchstlänge prüft sonst nur das Spielprogramm; ein
    * verändertes Spielprogramm schickt beliebig lange Texte und Steuerzeichen (z. B. 5000 × U+0001 im Gästebuch,
    * dann lässt sich die Webseite nicht mehr öffnen). Entfernt Steuerzeichen, Zeichen für die Schreibrichtung und
    * eigene Schriftzeichen aus Ressourcenpaketen (Private Use), Zeilenumbrüche nur in mehrzeiligen Feldern erlaubt.
    */
   public static String clean(String v, int max, boolean multiline) {
      if (v == null) {
         return "";
      } else {
         int limit = Math.max(0, max);
         StringBuilder b = new StringBuilder(Math.min(v.length(), limit));
         int i = 0;

         while(i < v.length()) {
            int cp = v.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\r') {
               continue;
            }

            if (cp == '\n' && !multiline || cp == '\t') {
               cp = ' ';
            }

            int type = Character.getType(cp);
            boolean direction = cp >= 0x202A && cp <= 0x202E || cp >= 0x2066 && cp <= 0x2069 || cp == 0x200E || cp == 0x200F || cp == 0x061C;
            if (cp != '\n' && (type == Character.CONTROL || type == Character.UNASSIGNED || type == Character.PRIVATE_USE || type == Character.SURROGATE || direction)) {
               continue;
            }

            if (b.length() + Character.charCount(cp) > limit) {
               break;
            }

            b.appendCodePoint(cp);
         }

         return b.toString();
      }
   }

   public static void open(Player player, String title, String info, List<Field> fields, Consumer<Map<String, String>> done) {
      List<DialogInput> inputs = new ArrayList();

      for(Field f : fields) {
         int max = Math.max(1, f.max());
         // KiezCraft: Startwert nie länger als erlaubt, sonst lehnt Paper das ganze Fenster ab (z. B. importierte App mit langem Namen).
         TextDialogInput.Builder b = DialogInput.text(f.key(), Component.text(f.label())).initial(clean(f.initial(), max, f.multiline())).maxLength(max).width(300);
         if (f.multiline()) {
            b.multiline(MultilineOptions.create(12, 140));
         }

         inputs.add(b.build());
      }

      List<DialogBody> body = info != null && !info.isEmpty() ? List.of(DialogBody.plainMessage(Component.text(info), 300)) : List.of();
      ActionButton ok = ActionButton.create(Component.text("OK"), Component.text("Übernehmen"), 100, DialogAction.customClick((view, audience) -> {
         Map<String, String> values = new LinkedHashMap();

         for(Field f : fields) {
            values.put(f.key(), clean(view.getText(f.key()), Math.max(1, f.max()), f.multiline()));
         }

         if (audience instanceof Player p) {
            Bukkit.getScheduler().runTask(plugin, () -> {
               if (p.isOnline()) {
                  done.accept(values);
               }

            });
         }

      }, (ClickCallback.Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(10L)).build()));
      ActionButton cancel = ActionButton.create(Component.text("Abbrechen"), Component.text("Nichts ändern"), 100, (DialogAction)null);
      Dialog d = Dialog.create((fx) -> ((DialogRegistryEntry.Builder)fx.empty()).base(DialogBase.builder(Component.text(title)).canCloseWithEscape(true).body(body).inputs(inputs).build()).type(DialogType.confirmation(ok, cancel)));
      player.showDialog(d);
   }

   /**
    * KiezCraft: Text nur zum Kopieren zeigen (z. B. App-Export). Das Fenster hat keinen OK-Knopf, schickt also nichts
    * zurück. Vorher kam der ganze Text beim Klick auf OK zurück; über etwa 16.000 Zeichen trennte der Server dann die
    * Verbindung (Grenze für die Antwort eines Fensters).
    */
   public static void view(Player player, String title, String info, String text) {
      String t = text == null ? "" : text;
      TextDialogInput input = DialogInput.text("t", Component.text("Text")).initial(t).maxLength(Math.max(1, t.length())).width(300).multiline(MultilineOptions.create(12, 140)).build();
      List<DialogBody> body = info != null && !info.isEmpty() ? List.of(DialogBody.plainMessage(Component.text(info), 300)) : List.of();
      ActionButton close = ActionButton.create(Component.text("Fertig"), Component.text("Schließen"), 100, (DialogAction)null);
      Dialog d = Dialog.create((fx) -> ((DialogRegistryEntry.Builder)fx.empty()).base(DialogBase.builder(Component.text(title)).canCloseWithEscape(true).body(body).inputs(List.of(input)).build()).type(DialogType.notice(close)));
      player.showDialog(d);
   }

   public static record Field(String key, String label, String initial, int max, boolean multiline) {
      public Field(String key, String label, String initial, int max) {
         this(key, label, initial, max, false);
      }
   }
}
