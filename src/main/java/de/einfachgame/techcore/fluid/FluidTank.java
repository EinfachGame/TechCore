package de.einfachgame.techcore.fluid;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Ein einzelner Flüssigkeitsspeicher: eine Sorte, eine Menge, eine Höchstmenge. */
public final class FluidTank {

    private FluidType type = FluidType.NONE;
    private int amount;
    private int capacity;
    /** Wenn gesetzt, nimmt der Speicher nur diese Sorte an. */
    private final FluidType only;

    public FluidTank(int capacity) {
        this(capacity, null);
    }

    public FluidTank(int capacity, FluidType only) {
        this.capacity = capacity;
        this.only = only;
    }

    public FluidType type() {
        return amount <= 0 ? FluidType.NONE : type;
    }

    public int amount() {
        return amount;
    }

    public int capacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
        if (amount > capacity) {
            amount = capacity;
        }
    }

    public int free() {
        return capacity - amount;
    }

    public float fill() {
        return capacity <= 0 ? 0 : amount / (float) capacity;
    }

    public boolean accepts(FluidType t) {
        return t != FluidType.NONE && (only == null || only == t) && (amount <= 0 || type == t);
    }

    public int insert(FluidType t, int max, boolean simulate) {
        if (max <= 0 || !accepts(t)) {
            return 0;
        }
        int n = Math.min(max, free());
        if (!simulate && n > 0) {
            type = t;
            amount += n;
        }
        return n;
    }

    public int extract(FluidType t, int max, boolean simulate) {
        if (max <= 0 || amount <= 0 || (t != null && t != type)) {
            return 0;
        }
        int n = Math.min(max, amount);
        if (!simulate) {
            amount -= n;
            if (amount <= 0) {
                amount = 0;
                type = FluidType.NONE;
            }
        }
        return n;
    }

    public void set(FluidType t, int a) {
        type = t;
        amount = Math.max(0, Math.min(a, capacity));
        if (amount == 0) {
            type = FluidType.NONE;
        }
    }

    public Component describe() {
        if (amount <= 0) {
            return Component.translatable("fluid.techcore.empty", capacity);
        }
        return Component.translatable("fluid.techcore.amount", Component.translatable(type.translationKey()), amount, capacity);
    }

    public void write(ValueOutput view, String key) {
        view.putString(key + "Art", type().key());
        view.putInt(key + "Menge", amount);
    }

    public void read(ValueInput view, String key) {
        FluidType t = FluidType.byKey(view.getStringOr(key + "Art", "none"));
        set(t, t == FluidType.NONE ? 0 : view.getIntOr(key + "Menge", 0));
    }
}
