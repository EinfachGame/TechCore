package de.einfachgame.techcore.lift;

/**
 * Die Zustände der Winden und des Laufwagens als Zahlen (sie werden an die Oberfläche geschickt).
 * Die Texte dazu stehen in den Sprachdateien: gui.techcore.lift.status.* .
 */
public final class LiftStatus {

    private LiftStatus() {
    }

    public static final int IDLE = 0;
    public static final int UP = 1;
    public static final int DOWN = 2;
    public static final int NO_HOOK = 3;
    public static final int END = 4;
    public static final int BLOCKED = 5;
    public static final int TOO_BIG = 6;
    public static final int UNLOADED = 7;
    public static final int CONFLICT = 8;
    public static final int NO_POWER = 9;
    public static final int OVERLOAD = 10;
    public static final int NO_DRIVE = 11;
    public static final int JAMMED = 12;
    public static final int BRAKE = 13;
    public static final int LIMIT = 14;
    public static final int TOO_SLOW = 15;
    public static final int NO_ARM = 16;
    public static final int FORWARD = 17;
    public static final int BACKWARD = 18;
    public static final int ARRIVED = 19;

    /** Name des Zustands für die Sprachschlüssel. */
    public static String key(int status) {
        return switch (status) {
            case UP -> "up";
            case DOWN -> "down";
            case NO_HOOK -> "no_hook";
            case END -> "end";
            case BLOCKED -> "blocked";
            case TOO_BIG -> "too_big";
            case UNLOADED -> "unloaded";
            case CONFLICT -> "conflict";
            case NO_POWER -> "no_power";
            case OVERLOAD -> "overload";
            case NO_DRIVE -> "no_drive";
            case JAMMED -> "jammed";
            case BRAKE -> "brake";
            case LIMIT -> "limit";
            case TOO_SLOW -> "too_slow";
            case NO_ARM -> "no_arm";
            case FORWARD -> "forward";
            case BACKWARD -> "backward";
            case ARRIVED -> "arrived";
            default -> "idle";
        };
    }

    /** Farbe der Statuslampe: 0 grau, 1 grün, 2 orange, 3 rot. */
    public static int tone(int status) {
        return switch (status) {
            case UP, DOWN, FORWARD, BACKWARD, END, ARRIVED -> 1;
            case BLOCKED, UNLOADED, BRAKE, TOO_SLOW, LIMIT -> 2;
            case NO_HOOK, TOO_BIG, CONFLICT, NO_POWER, OVERLOAD, NO_DRIVE, JAMMED, NO_ARM -> 3;
            default -> 0;
        };
    }
}
