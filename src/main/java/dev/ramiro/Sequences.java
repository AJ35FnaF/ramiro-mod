package dev.ramiro;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;

/** Disintegration (mode 1) and Mathematical Elimination (mode 2). */
public final class Sequences {
    private static final class Sequence {
        final UUID caster;
        final LivingEntity target;
        final ServerLevel level;
        final int mode, duration;
        int age;

        Sequence(UUID caster, LivingEntity target, int mode, int duration) {
            this.caster = caster;
            this.target = target;
            this.level = (ServerLevel) target.level();
            this.mode = mode;
            this.duration = duration;
        }
    }

    private static final Map<UUID, Sequence> ACTIVE = new HashMap<>();

    static boolean isTarget(UUID id) {
        return ACTIVE.containsKey(id);
    }

    static void start(ServerPlayer caster, LivingEntity target, int mode, int duration) {
        ACTIVE.put(target.getUUID(), new Sequence(caster.getUUID(), target, mode, duration));
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 9, false, false));
        broadcast(caster.level().getServer(), new Payloads.Dismantle(target.getId(), mode, duration));
    }

    static void tick(MinecraftServer server) {
        for (Iterator<Sequence> it = ACTIVE.values().iterator(); it.hasNext(); ) {
            Sequence s = it.next();
            LivingEntity t = s.target;
            if (t.isRemoved() || !t.isAlive() || t.level() != s.level) { // escaped or died some other way
                broadcast(server, new Payloads.Dismantle(t.getId(), 0, 0));
                it.remove();
                continue;
            }
            particles(s);
            if (++s.age < s.duration) continue;

            it.remove();
            if (s.mode == 1) Shadows.spawn(s.level, t);
            t.hurtServer(s.level, Abilities.source(s.level, Abilities.ERASE,
                    server.getPlayerList().getPlayer(s.caster)), Float.MAX_VALUE);
        }
    }

    private static void particles(Sequence s) {
        LivingEntity t = s.target;
        RandomSource r = s.level.getRandom();
        int count = s.mode == 1 ? 4 + s.age / 2 : (s.age % 2 == 0 ? 2 : 0);
        for (int i = 0; i < count; i++) {
            double x = t.getX() + (r.nextDouble() - 0.5) * t.getBbWidth();
            double y = t.getY() + r.nextDouble() * t.getBbHeight();
            double z = t.getZ() + (r.nextDouble() - 0.5) * t.getBbWidth();
            ParticleOptions type = s.mode == 1
                    ? (r.nextBoolean() ? ParticleTypes.SMOKE : ParticleTypes.SQUID_INK)
                    : RamiroMod.MATH.get(r.nextInt(RamiroMod.MATH.size()));
            // count 0 = the three offsets are used as a velocity
            s.level.sendParticles(type, x, y, z, 0,
                    (r.nextDouble() - 0.5) * 0.12, 0.03 + r.nextDouble() * 0.08, (r.nextDouble() - 0.5) * 0.12, 1.0);
        }
    }

    private static void broadcast(MinecraftServer server, Payloads.Dismantle payload) {
        PlayerLookup.all(server).forEach(p -> ServerPlayNetworking.send(p, payload));
    }

    static void reset() {
        ACTIVE.clear();
    }
}
