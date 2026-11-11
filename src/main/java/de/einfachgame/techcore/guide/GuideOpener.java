package de.einfachgame.techcore.guide;

import java.util.function.Consumer;

/**
 * Brücke zum Handbuch-Bildschirm. Der Bildschirm gibt es nur auf dem Client; der gemeinsame Code (zum Beispiel
 * das Handbuch-Item) darf ihn nicht direkt kennen, sonst stürzt ein Server ab. Der Client trägt hier beim Start
 * ein, wie das Handbuch geöffnet wird.
 */
public final class GuideOpener {

    private GuideOpener() {
    }

    /** Öffnet das Handbuch. Der Text ist die Block-Kennung der Seite ("" = Startseite). */
    private static Consumer<String> opener = entry -> {
    };

    public static void setOpener(Consumer<String> newOpener) {
        opener = newOpener;
    }

    public static void open(String entry) {
        opener.accept(entry);
    }
}
