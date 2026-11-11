package de.einfachgame.techcore.industry;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Zustände für die Fehleranzeige (an der Maschine, im Scanner). */
public enum MachineStatus {
    IDLE("idle", ChatFormatting.GRAY, false),
    WORKING("working", ChatFormatting.GREEN, false),
    NO_POWER("no_power", ChatFormatting.RED, true),
    NO_DRIVE("no_drive", ChatFormatting.RED, true),
    NO_INPUT("no_input", ChatFormatting.YELLOW, true),
    OUTPUT_FULL("output_full", ChatFormatting.YELLOW, true),
    NO_WATER("no_water", ChatFormatting.RED, true),
    NO_FUEL("no_fuel", ChatFormatting.YELLOW, true),
    NO_STEAM("no_steam", ChatFormatting.YELLOW, true),
    NO_RECIPE("no_recipe", ChatFormatting.YELLOW, true),
    NO_TARGET("no_target", ChatFormatting.GRAY, false),
    NO_SOURCE("no_source", ChatFormatting.RED, true),
    HEATING("heating", ChatFormatting.GOLD, false),
    BLOCKED("blocked", ChatFormatting.RED, true),
    NO_MONEY("no_money", ChatFormatting.RED, true),
    OFF("off", ChatFormatting.GRAY, false);

    private final String key;
    private final ChatFormatting color;
    private final boolean problem;

    MachineStatus(String key, ChatFormatting color, boolean problem) {
        this.key = key;
        this.color = color;
        this.problem = problem;
    }

    public boolean isProblem() {
        return problem;
    }

    public Component text() {
        return Component.translatable("status.techcore." + key).withStyle(color);
    }
}
