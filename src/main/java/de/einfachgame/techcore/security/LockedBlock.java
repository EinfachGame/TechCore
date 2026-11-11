package de.einfachgame.techcore.security;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Ein Block-Gegenstück mit Zahlenschloss (Kiste, Tür, Atombombe). */
public interface LockedBlock {

    CodeLock lock();

    /** Art für die Oberfläche: 0 Kiste, 1 Tür, 2 Atombombe. */
    int lockKind();

    Component lockTitle();

    /** Richtiger Code bzw. "Öffnen" gedrückt: Kiste öffnen, Tür auf, Bombe scharf/entschärfen. */
    void onUnlocked(ServerPlayer player);

    /** Nur Atombombe: Sekunden bis zur Zündung, sonst -1. */
    default int countdown() {
        return -1;
    }

    /** Daten geändert: speichern. */
    void lockChanged();
}
