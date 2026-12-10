package de.einfachgame.kiezstory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

/** Kleine Hilfe für farbige Nachrichten. */
public final class Msg {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String PREFIX = "<dark_gray>[<gold>Kiez</gold>]</dark_gray> ";

    private Msg() {
    }

    public static Component c(String mini) {
        return MM.deserialize(mini);
    }

    public static void send(CommandSender to, String mini) {
        to.sendMessage(MM.deserialize(PREFIX + mini));
    }

    public static void otto(CommandSender to, String text) {
        to.sendMessage(MM.deserialize("<gold>Ingenieur Otto</gold><gray>:</gray> <white>")
                .append(Component.text(text)));
    }
}
