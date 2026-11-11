package de.einfachgame.techcore.industry;

import java.util.List;
import net.minecraft.network.chat.Component;

/** Ein Block, der dem Fabrik-Scanner seinen Zustand erklärt. */
public interface Diagnosable {

    MachineStatus machineStatus();

    /** Zusätzliche Zeilen (Werte wie Temperatur, Energie, Upgrades). */
    void appendDiagnosis(List<Component> lines);
}
