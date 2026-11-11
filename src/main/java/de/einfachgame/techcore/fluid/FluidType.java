package de.einfachgame.techcore.fluid;

/** Die Flüssigkeiten (und Gase) im TechCore-Rohrsystem. Mengen immer in Millibuckets (1000 = 1 Eimer). */
public enum FluidType {
    NONE("none", 0xFF000000),
    WATER("water", 0xFF3F76E4),
    LAVA("lava", 0xFFE8641E),
    STEAM("steam", 0xFFD8D8D8),
    OIL("oil", 0xFF1A1714),
    GASOLINE("gasoline", 0xFFE8C547),
    DIESEL("diesel", 0xFFB5793A),
    LUBRICANT("lubricant", 0xFF6E8F3A);

    private final String key;
    private final int color;

    FluidType(String key, int color) {
        this.key = key;
        this.color = color;
    }

    public String key() {
        return key;
    }

    public int color() {
        return color;
    }

    public String translationKey() {
        return "fluid.techcore." + key;
    }

    public static FluidType byKey(String key) {
        for (FluidType t : values()) {
            if (t.key.equals(key)) {
                return t;
            }
        }
        return NONE;
    }
}
