package de.einfachgame.techcore.entity;

import de.einfachgame.techcore.oil.CanisterItem;
import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sportwagen mit Benzinmotor: flach, schnell (bis etwa 90 km/h), kräftige Beschleunigung, Platz für Fahrer und
 * Beifahrer. Fährt mit Benzin (Tank 8 Eimer = 8.000 mB), getankt wird an der Benzin-Zapfsäule oder mit einem
 * vollen Kanister (Rechtsklick). Leerer Tank = er rollt nur noch aus. Motorgeräusch je nach Tempo.
 */
public class SportsCarEntity extends CarEntity {

    public static final int TANK = 8_000;
    private int soundCooldown;

    public SportsCarEntity(EntityType<? extends CarEntity> type, Level world) {
        super(type, world);
    }

    @Override
    protected double maxSpeed() {
        return 1.25;
    }

    @Override
    protected double accel() {
        return 0.03;
    }

    @Override
    public int tankSize() {
        return TANK;
    }

    @Override
    protected double costPerBlock() {
        return 0.6;
    }

    @Override
    protected Item dropItem() {
        return ModOil.SPORTS_CAR_ITEM;
    }

    @Override
    protected String hudKey() {
        return "message.techcore.sports_car.hud";
    }

    @Override
    protected String infoKey() {
        return "message.techcore.sports_car.info";
    }

    /** Kein Akku: die Ladesäule lädt ihn nicht. */
    @Override
    public int charge(int amount) {
        return 0;
    }

    @Override
    public int energyCapacity() {
        return 0;
    }

    /** Benzin nachfüllen (mB); gibt zurück, wie viel hineinging. */
    public int refuel(int mb) {
        int taken = Math.max(0, Math.min(mb, TANK - getEnergy()));
        setEnergy(getEnergy() + taken);
        return taken;
    }

    @Override
    protected void drivingSound(double distancePerTick) {
        if (--soundCooldown > 0 || getEnergy() <= 0) {
            return;
        }
        soundCooldown = 8;
        float pitch = (float) (0.6 + Math.min(1.4, distancePerTick / maxSpeed() * 1.4));
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModOil.ENGINE_SOUND, SoundSource.NEUTRAL,
                0.6f, pitch);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof CanisterItem) {
            if (!this.level().isClientSide()) {
                int moved = CanisterItem.pour(stack, de.einfachgame.techcore.fluid.FluidType.GASOLINE,
                        TANK - getEnergy());
                setEnergy(getEnergy() + moved);
                player.sendOverlayMessage(Component.translatable("message.techcore.sports_car.refueled", moved,
                        getEnergy(), TANK).withStyle(moved > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }
}
