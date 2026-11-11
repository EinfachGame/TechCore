package de.einfachgame.techcore.lift;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Kurze Meldungen an den Spieler (sie erscheinen über der Schnellleiste) für Motorwinde und Laufwagen.
 * Die Texte stehen in den Sprachdateien unter "message.techcore.lift.*".
 */
public final class LiftMessages {

    private LiftMessages() {
    }

    /**
     * Meldung zu einem Tastendruck. "shown" ist die Zahl, die der Spieler sieht
     * (bei der Winde die Seillänge, beim Laufwagen die Stelle am Kranarm).
     */
    public static void report(Player player, LiftController.Result result, int shown) {
        String key = switch (result) {
            case DONE -> null;
            case SAVED -> "saved";
            case STOPS_FULL -> "full";
            case ALREADY_SAVED -> "already_saved";
            case STOPS_CLEARED -> "cleared";
            case NO_SUCH_STOP -> "no_such_stop";
            case NO_STOPS -> "no_stops";
            case ALREADY_THERE -> "already_there";
        };
        if (key != null) {
            say(player, key, shown);
        }
    }

    /** Eine Meldung mit dem Schlüssel "message.techcore.lift.&lt;key&gt;". */
    public static void say(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("message.techcore.lift." + key, args));
    }
}
