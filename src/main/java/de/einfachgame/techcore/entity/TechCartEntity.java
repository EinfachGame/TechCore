package de.einfachgame.techcore.entity;

import de.einfachgame.techcore.registry.ModMovers;
import de.einfachgame.techcore.registry.ModRails;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Der TechCore-Transportwagen. Er ist eine echte Lore: Er rollt flüssig über Schienen (TechCore und Vanilla),
 * lässt sich anschieben, fährt Kurven und Steigungen, wird von Antriebsschienen beschleunigt und hat 27 Plätze.
 * Trichter, Trichterloren und der Entladeblock können ihn be- und entladen.
 */
public class TechCartEntity extends MinecartChest implements de.einfachgame.techcore.train.Coupleable {

    private java.util.UUID leader;

    @Override
    public java.util.UUID coupledTo() {
        return leader;
    }

    @Override
    public void setCoupledTo(java.util.UUID leader) {
        this.leader = leader;
    }


    public TechCartEntity(EntityType<? extends MinecartChest> type, Level world) {
        super(type, world);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && leader != null
                && !de.einfachgame.techcore.train.Couplings.follow(this, leader)) {
            leader = null;
        }
        super.tick();
    }

    @Override
    public void push(net.minecraft.world.entity.Entity entity) {
        if (!de.einfachgame.techcore.train.Couplings.coupled(this, entity)) {
            super.push(entity);
        }
    }

    @Override
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player,
                                                          net.minecraft.world.InteractionHand hand,
                                                          net.minecraft.world.phys.Vec3 location) {
        if (player.getItemInHand(hand).is(de.einfachgame.techcore.registry.ModTrains.COUPLER)) {
            if (!this.level().isClientSide()) {
                de.einfachgame.techcore.train.CouplerItem.clickCart(player, player.getItemInHand(hand), this);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput view) {
        super.addAdditionalSaveData(view);
        if (leader != null) {
            view.putString("Kupplung", leader.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput view) {
        super.readAdditionalSaveData(view);
        String s = view.getStringOr("Kupplung", "");
        try {
            leader = s.isEmpty() ? null : java.util.UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            leader = null;
        }
    }

    @Override
    protected Item getDropItem() {
        return ModRails.CART_ITEM;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModRails.CART_ITEM);
    }

    /** Was im Wagen zu sehen ist: ein Frachtrahmen mit Kiste. */
    @Override
    public BlockState getDefaultDisplayBlockState() {
        return ModMovers.CARGO_FRAME.defaultBlockState();
    }
}
