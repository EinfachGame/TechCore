package de.einfachgame.techcore.train;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;

/**
 * Kupplungen zwischen Wagen. Jeder gekuppelte Wagen kennt nur seinen Vordermann und hält zu ihm einen festen
 * Abstand wie eine Feder: Zieht der Vordermann, fährt er mit; schiebt der Vordermann, weicht er aus. So fahren ganze
 * Züge vorwärts und rückwärts. Die Schiene bestimmt die Richtung (Minecraft lenkt den Wagen entlang der Gleise).
 */
public final class Couplings {

    /** Abstand der Wagenmitten in einem Zug (Blöcke). */
    public static final double SPACING = 1.6;
    /** Ab diesem Abstand reißt die Kupplung. */
    public static final double BREAK = 5.0;

    private Couplings() {
    }

    /**
     * Wird vor jeder Bewegung des Wagens aufgerufen (nur auf dem Server). Gibt false zurück, wenn die Kupplung
     * gerissen ist (dann soll der Wagen sie vergessen).
     */
    public static boolean follow(AbstractMinecart self, UUID leaderId) {
        if (!(self.level() instanceof ServerLevel server)) {
            return true;
        }
        Entity e = server.getEntity(leaderId);
        if (e == null) {
            return self.tickCount < 100; // kurz nach dem Laden ist der Vordermann vielleicht noch nicht da
        }
        if (!(e instanceof AbstractMinecart leader) || !leader.isAlive() || leader.distanceTo(self) > BREAK) {
            return false;
        }
        Vec3 to = leader.position().subtract(self.position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        double dist = flat.length();
        if (dist < 1e-3) {
            return true;
        }
        Vec3 dir = flat.scale(1.0 / dist);
        Vec3 lv = leader.getDeltaMovement();
        double along = lv.x * dir.x + lv.z * dir.z;
        double v = along + (dist - SPACING) * 0.35;
        v = Math.max(-1.0, Math.min(1.0, v));
        self.setDeltaMovement(dir.x * v, self.getDeltaMovement().y, dir.z * v);
        return true;
    }

    /** Sind die beiden direkt miteinander gekuppelt (in einer der beiden Richtungen)? */
    public static boolean coupled(Entity a, Entity b) {
        return (a instanceof Coupleable ca && b.getUUID().equals(ca.coupledTo()))
                || (b instanceof Coupleable cb && a.getUUID().equals(cb.coupledTo()));
    }

    /** Würde "follower" an "leader" kuppeln einen Kreis ergeben? */
    public static boolean wouldLoop(ServerLevel server, Entity follower, Entity leader) {
        Entity cur = leader;
        for (int i = 0; i < 64 && cur instanceof Coupleable c && c.coupledTo() != null; i++) {
            if (c.coupledTo().equals(follower.getUUID())) {
                return true;
            }
            cur = server.getEntity(c.coupledTo());
        }
        return false;
    }
}
