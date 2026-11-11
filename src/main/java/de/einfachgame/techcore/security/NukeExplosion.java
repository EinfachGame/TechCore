package de.einfachgame.techcore.security;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Die Explosion der Atombombe. Damit der Server nicht einfriert, wird sie über mehrere Ticks verteilt:
 * 1. Lichtblitz, Knall, Schaden und Rückstoß im doppelten Radius.
 * 2. Krater (Kugel, unten etwas flacher, leicht unregelmäßig), höchstens 5000 Blöcke je Tick.
 * 3. Verbrannter Rand mit Feuer.
 * 4. Pilzwolke (Partikel) für einige Sekunden.
 * Grundgestein und unzerstörbare Blöcke bleiben. Nicht geladene Bereiche werden nicht angefasst.
 */
public final class NukeExplosion {

    public static final int RADIUS = 36;
    private static final int MAX_CHANGES = 5000;
    private static final int MAX_CHECKS = 60000;
    private static final List<NukeExplosion> ACTIVE = new ArrayList<>();

    private final ServerLevel level;
    private final BlockPos center;
    private final int r = RADIUS;
    private final int size = 2 * RADIUS + 1;
    private int phase;
    private long cursor;
    private int ticks;

    private NukeExplosion(ServerLevel level, BlockPos center) {
        this.level = level;
        this.center = center.immutable();
    }

    public static void start(ServerLevel level, BlockPos pos) {
        NukeExplosion job = new NukeExplosion(level, pos);
        job.flash();
        ACTIVE.add(job);
    }

    public static void tickAll(ServerLevel level) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        ACTIVE.removeIf(job -> job.level == level && job.step());
    }

    private void flash() {
        Vec3 c = Vec3.atCenterOf(center);
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 30f, 0.4f);
        level.playSound(null, center, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 30f, 0.5f);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 30, r / 3.0, r / 4.0, r / 3.0, 0);
        double reach = r * 2.0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(reach),
                LivingEntity::isAlive)) {
            double d = e.position().distanceTo(c);
            if (d > reach) {
                continue;
            }
            double f = 1.0 - d / reach;
            e.hurtServer(level, level.damageSources().explosion(null, null), (float) (8 + 300 * f * f));
            e.igniteForSeconds((float) (4 + 10 * f));
            Vec3 push = e.position().subtract(c).normalize().scale(3.0 * f);
            e.push(push.x, 0.6 * f + 0.2, push.z);
        }
    }

    /** Ein Arbeitsschritt; true = fertig. */
    private boolean step() {
        ticks++;
        switch (phase) {
            case 0 -> carve();
            case 1 -> scorch();
            case 2 -> {
                cloud();
                if (ticks > 200) {
                    return true;
                }
            }
            default -> {
                return true;
            }
        }
        return false;
    }

    private double radiusAt(int dx, int dz) {
        return r * (0.88 + 0.12 * Math.sin(dx * 0.31 + 1.7) * Math.cos(dz * 0.27 + 0.4));
    }

    private void carve() {
        long total = (long) size * size * size;
        int changes = 0;
        int checks = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (cursor < total && changes < MAX_CHANGES && checks < MAX_CHECKS) {
            long i = cursor++;
            checks++;
            int dy = r - (int) (i / ((long) size * size));      // von oben nach unten
            int rest = (int) (i % ((long) size * size));
            int dx = rest / size - r;
            int dz = rest % size - r;
            double rad = radiusAt(dx, dz);
            double vy = dy < 0 ? dy / 0.7 : dy;                  // unten flacher
            if (dx * dx + vy * vy + dz * dz > rad * rad) {
                continue;
            }
            p.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
            if (!level.hasChunkAt(p)) {
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (s.isAir() || s.getDestroySpeed(level, p) < 0) {
                continue;
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            changes++;
        }
        if (cursor >= total) {
            phase = 1;
            cursor = 0;
        }
    }

    private void scorch() {
        int outer = (int) (r * 1.4);
        int side = 2 * outer + 1;
        long total = (long) side * side;
        RandomSource rnd = level.getRandom();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int done = 0;
        while (cursor < total && done < 4000) {
            long i = cursor++;
            int dx = (int) (i / side) - outer;
            int dz = (int) (i % side) - outer;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < r * 0.85 || d > outer) {
                continue;
            }
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            p.set(x, center.getY(), z);
            if (!level.hasChunkAt(p)) {
                continue;
            }
            done++;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            p.set(x, top, z);
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(BlockTags.SAND)) {
                level.setBlock(p, rnd.nextFloat() < 0.5f ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            if (rnd.nextFloat() < 0.12f && level.getBlockState(p.above()).isAir()
                    && level.getBlockState(p).isFaceSturdy(level, p, net.minecraft.core.Direction.UP)) {
                level.setBlock(p.above(), Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (cursor >= total) {
            phase = 2;
            ticks = 0;
        }
    }

    private void cloud() {
        if (ticks % 4 != 0) {
            return;
        }
        double x = center.getX() + 0.5;
        double z = center.getZ() + 0.5;
        double base = center.getY() - r * 0.5;
        double rise = Math.min(1.0, ticks / 80.0);
        double top = base + 15 + 35 * rise;
        for (double y = base; y < top; y += 3) {
            level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y, z, 2, 1.5, 1.0, 1.5, 0.02);
        }
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12;
            double rr = 8 + 6 * rise;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x + Math.cos(a) * rr, top, z + Math.sin(a) * rr, 3,
                    2, 1.5, 2, 0.01);
        }
        level.sendParticles(ParticleTypes.LAVA, x, top - 2, z, 4, 4, 2, 4, 0.1);
    }
}
