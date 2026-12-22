package dev.ramiro;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class Abilities {
    public static final ResourceKey<DamageType> ERASE = ResourceKey.create(Registries.DAMAGE_TYPE, RamiroMod.id("erase"));
    public static final ResourceKey<DamageType> SONIC = ResourceKey.create(Registries.DAMAGE_TYPE, RamiroMod.id("sonic"));

    private static final Map<UUID, Ability> SELECTED = new HashMap<>();
    private static final Map<UUID, Map<Ability, Integer>> READY_AT = new HashMap<>();
    private static final Map<UUID, Launch> LAUNCHED = new HashMap<>();

    private static final class Launch {
        final LivingEntity entity;
        int age, grounded;
        Launch(LivingEntity entity) { this.entity = entity; }
    }

    static DamageSource source(ServerLevel level, ResourceKey<DamageType> key, Entity attacker) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(key), attacker);
    }

    private static boolean isRamiro(ServerPlayer p) {
        return RoleState.get(p.level().getServer()).has(p.getUUID());
    }

    private static int remaining(ServerPlayer p, Ability a) {
        int ready = READY_AT.getOrDefault(p.getUUID(), Map.of()).getOrDefault(a, 0);
        return Math.max(0, ready - p.level().getServer().getTickCount());
    }

    private static void startCooldown(ServerPlayer p, Ability a) {
        READY_AT.computeIfAbsent(p.getUUID(), k -> new EnumMap<>(Ability.class))
                .put(a, p.level().getServer().getTickCount() + a.cooldown);
        ServerPlayNetworking.send(p, statePayload(p));
    }

    static Payloads.State statePayload(ServerPlayer p) {
        Ability a = isRamiro(p) ? SELECTED.get(p.getUUID()) : null;
        return a == null ? new Payloads.State(-1, 0) : new Payloads.State(a.ordinal(), remaining(p, a));
    }

    static void select(ServerPlayer p, int index) {
        Ability a = Ability.byIndex(index);
        if (a == null || !isRamiro(p)) return;
        SELECTED.put(p.getUUID(), a);
        ServerPlayNetworking.send(p, statePayload(p));
    }

    static void cast(ServerPlayer p) {
        Ability a = SELECTED.get(p.getUUID());
        if (a == null || !isRamiro(p) || !p.isAlive() || p.isSpectator()
                || !p.getMainHandItem().isEmpty() || remaining(p, a) > 0) return;
        if (a == Ability.SONIC_WHISTLE) {
            whistle(p);
        } else {
            LivingEntity target = Targeting.find(p, a.reach);
            if (target == null) return; // a miss costs no cooldown
            switch (a) {
                case DISINTEGRATION -> Sequences.start(p, target, 1, 30);
                case MATH_ELIMINATION -> Sequences.start(p, target, 2, 80);
                default -> punch(p, target);
            }
        }
        startCooldown(p, a);
    }

    static boolean melee(ServerPlayer p, LivingEntity target) {
        if (SELECTED.get(p.getUUID()) != Ability.SONIC_PUNCH || !isRamiro(p) || p.isSpectator()
                || !Targeting.valid(p, target)) return false;
        if (remaining(p, Ability.SONIC_PUNCH) == 0) {
            punch(p, target);
            startCooldown(p, Ability.SONIC_PUNCH);
        }
        return true;
    }

    private static void whistle(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        level.playSound(null, p.getX(), p.getY(), p.getZ(), RamiroMod.WHISTLE, SoundSource.PLAYERS, 4.0F, 1.0F);
        RoleState roles = RoleState.get(level.getServer());
        PlayerLookup.all(level.getServer()).stream()
                .filter(other -> !roles.has(other.getUUID()))
                .forEach(other -> ServerPlayNetworking.send(other, new Payloads.Flash(40)));
    }

    private static void punch(ServerPlayer p, LivingEntity t) {
        ServerLevel level = (ServerLevel) p.level();
        t.hurtServer(level, source(level, SONIC, p), 8.0F);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        LAUNCHED.put(t.getUUID(), new Launch(t));
        t.setDeltaMovement(flat.x * 3.2, 1.4, flat.z * 3.2);
        t.syncVelocity = true;
        if (t instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        level.sendParticles(ParticleTypes.SONIC_BOOM, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 1.4F);
    }

    static boolean isLaunched(UUID id) {
        return LAUNCHED.containsKey(id);
    }

    static void tickLaunched(MinecraftServer server) {
        LAUNCHED.values().removeIf(l -> {
            l.age++;
            l.grounded = l.age > 5 && (l.entity.onGround() || l.entity.isInWater()) ? l.grounded + 1 : 0;
            return l.entity.isRemoved() || !l.entity.isAlive() || l.grounded > 2 || l.age > 400;
        });
    }

    static void forget(UUID id) {
        SELECTED.remove(id);
        READY_AT.remove(id);
    }

    static void reset() {
        SELECTED.clear();
        READY_AT.clear();
        LAUNCHED.clear();
    }
}
