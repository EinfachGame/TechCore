package de.einfachgame.techcore.train;

import de.einfachgame.techcore.registry.ModTrains;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Grundlage aller TechCore-Zugfahrzeuge (Loks und Wagen): eine echte Lore, die zusätzlich gekuppelt werden kann.
 * Mit der Kupplung (Werkzeug) erst das vordere, dann das hintere Fahrzeug anklicken.
 */
public abstract class TrainCartEntity extends Minecart implements Coupleable {

    private final Supplier<Item> drop;
    private UUID leader;

    protected TrainCartEntity(EntityType<?> type, Level world, Supplier<Item> drop) {
        super(type, world);
        this.drop = drop;
    }

    @Override
    public UUID coupledTo() {
        return leader;
    }

    @Override
    public void setCoupledTo(UUID leader) {
        this.leader = leader;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && leader != null && !Couplings.follow(this, leader)) {
            leader = null;
        }
        super.tick();
    }

    @Override
    public void push(Entity entity) {
        if (!Couplings.coupled(this, entity)) {
            super.push(entity);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModTrains.COUPLER)) {
            if (!this.level().isClientSide()) {
                CouplerItem.clickCart(player, stack, this);
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    @Override
    protected Item getDropItem() {
        return drop.get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(drop.get());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        if (leader != null) {
            view.putString("Kupplung", leader.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        String s = view.getStringOr("Kupplung", "");
        try {
            leader = s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            leader = null;
        }
    }
}
