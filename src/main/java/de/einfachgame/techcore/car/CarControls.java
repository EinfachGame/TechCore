package de.einfachgame.techcore.car;

import java.util.function.IntSupplier;

/**
 * Brücke zur Tastatur: Das Auto (gemeinsamer Code) darf die Client-Tastatur nicht direkt kennen. Der Client trägt
 * hier beim Start ein, wie die Tasten gelesen werden. Bits: 1 vorwärts, 2 rückwärts, 4 links, 8 rechts, 16 Bremse.
 */
public final class CarControls {

    private CarControls() {
    }

    public static final int FORWARD = 1;
    public static final int BACK = 2;
    public static final int LEFT = 4;
    public static final int RIGHT = 8;
    public static final int BRAKE = 16;

    private static IntSupplier input = () -> 0;

    public static void setInput(IntSupplier supplier) {
        input = supplier;
    }

    public static int read() {
        return input.getAsInt();
    }
}
