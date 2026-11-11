package de.einfachgame.techcore.client.winter;

import de.einfachgame.techcore.registry.ModWinter;
import de.einfachgame.techcore.winter.PisteMarkerBlock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Skifahren und Snowboarden. Läuft auf dem Rechner des Spielers (wie normales Laufen auch).
 *
 * <p>Wer Ski oder ein Snowboard an den Füßen hat und auf Schnee oder Eis steht, gleitet: Bergab wird man schneller,
 * bergauf langsamer, auf der Ebene rollt man aus. Gelenkt wird mit der Maus (man fährt in Blickrichtung),
 * S bremst (Schneepflug), W schiebt auf der Ebene an (mit Skistöcken in der Hand kräftiger), Springen geht wie immer.
 * Oben steht das Tempo und, wenn eine Pistenmarkierung in der Nähe ist, die Schwierigkeit der Piste.
 */
public final class SkiPhysics {

    private static final double MAX_SPEED = 1.4;
    private static double speed;
    private static int hud;
    private static int pisteCheck;
    private static int piste = -1;

    private SkiPhysics() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SkiPhysics::tick);
    }

    /** Wie schnell man gerade fährt (Blöcke pro Tick), für andere Anzeigen. */
    public static double speed() {
        return speed;
    }

    private static void tick(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null || p.isPassenger() || p.isSpectator() || p.getAbilities().flying || p.isInWater()) {
            speed = 0;
            return;
        }
        boolean ski = p.getItemBySlot(EquipmentSlot.FEET).is(ModWinter.SKI);
        boolean board = p.getItemBySlot(EquipmentSlot.FEET).is(ModWinter.SNOWBOARD);
        if (!ski && !board) {
            speed = 0;
            return;
        }
        Level level = p.level();
        boolean snow = onSnow(level, p);
        Vec3 v = p.getDeltaMovement();
        Vec3 heading = Vec3.directionFromRotation(0, p.getYRot());
        if (!p.onGround()) {
            // in der Luft: Schwung behalten
            if (speed > 0.05) {
                p.setDeltaMovement(heading.x * speed, v.y, heading.z * speed);
            }
            return;
        }
        if (!snow) {
            speed = 0; // auf Gras, Stein usw. bleiben die Ski stehen
            return;
        }
        // Gefälle in Fahrtrichtung aus den Bodenhöhen ringsum
        int x = (int) Math.floor(p.getX());
        int z = (int) Math.floor(p.getZ());
        double y = p.getY();
        double gx = (height(level, x + 1, y, z) - height(level, x - 1, y, z)) / 2.0;
        double gz = (height(level, x, y, z + 1) - height(level, x, y, z - 1)) / 2.0;
        double downhill = Math.max(-1.5, Math.min(1.5, -(gx * heading.x + gz * heading.z)));
        speed += (board ? 0.05 : 0.045) * downhill;

        Input in = p.input.keyPresses;
        if (in.backward()) {
            speed *= board ? 0.86 : 0.88;
        }
        if (in.forward() && Math.abs(downhill) < 0.2 && speed < 0.35) {
            boolean poles = p.getMainHandItem().is(ModWinter.SKI_POLES) || p.getOffhandItem().is(ModWinter.SKI_POLES);
            speed += poles ? 0.014 : 0.005;
        }
        speed *= 0.993;
        if (p.horizontalCollision) {
            speed *= 0.2;
        }
        speed = Math.max(0, Math.min(MAX_SPEED, speed));
        if (speed > 0.02) {
            p.setDeltaMovement(heading.x * speed, v.y, heading.z * speed);
        }

        if (--pisteCheck <= 0) {
            pisteCheck = 20;
            piste = findPiste(level, p.blockPosition());
        }
        if (--hud <= 0 && speed > 0.05) {
            hud = 10;
            int kmh = (int) Math.round(speed * 20 * 3.6);
            Component text = piste < 0 ? Component.translatable("message.techcore.ski.hud", kmh)
                    : Component.translatable("message.techcore.ski.hud_piste", kmh,
                    Component.translatable("message.techcore.ski.piste." + piste));
            ChatFormatting color = piste == 0 ? ChatFormatting.BLUE : piste == 1 ? ChatFormatting.RED
                    : piste == 2 ? ChatFormatting.DARK_GRAY : ChatFormatting.WHITE;
            p.sendOverlayMessage(text.copy().withStyle(color));
        }
    }

    private static boolean onSnow(Level level, LocalPlayer p) {
        return isSnowy(level.getBlockState(p.blockPosition())) || isSnowy(level.getBlockState(p.getOnPos()));
    }

    private static boolean isSnowy(BlockState s) {
        return s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.ICE)
                || s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Blocks.FROSTED_ICE);
    }

    /** Höhe der Bodenoberfläche in einer Spalte (Schneeschichten zählen mit). */
    private static double height(Level level, int x, double y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(y) + 2;
        for (int yy = top; yy >= top - 6; yy--) {
            pos.set(x, yy, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return yy + shape.max(Direction.Axis.Y);
            }
        }
        return y - 4;
    }

    private static int findPiste(Level level, BlockPos center) {
        int best = -1;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 3, 5))) {
            if (level.getBlockState(pos).getBlock() instanceof PisteMarkerBlock marker) {
                best = Math.max(best, marker.level);
            }
        }
        return best;
    }
}
