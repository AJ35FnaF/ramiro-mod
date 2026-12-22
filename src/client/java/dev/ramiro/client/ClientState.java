package dev.ramiro.client;

import dev.ramiro.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;

import java.util.*;

public final class ClientState {
    public static final class Effect {
        public final int mode, duration;
        public int age;
        Effect(int mode, int duration) { this.mode = mode; this.duration = duration; }
    }

    public static final Set<UUID> RAMIROS = new HashSet<>();
    public static final Map<Integer, Effect> EFFECTS = new HashMap<>();
    public static int selected = -1, cooldown, flash;
    private static int castDelay, ticks;

    static void roles(List<UUID> players) {
        RAMIROS.clear();
        RAMIROS.addAll(players);
        SkinOverride.refreshModel(Minecraft.getInstance());
    }

    static void state(int newSelected, int newCooldown) {
        selected = newSelected;
        cooldown = newCooldown;
    }

    static void dismantle(int id, int mode, int duration) {
        if (duration <= 0) EFFECTS.remove(id);
        else EFFECTS.put(id, new Effect(mode, duration));
    }

    static boolean localIsRamiro(Minecraft mc) {
        return mc.player != null && RAMIROS.contains(mc.player.getUUID());
    }

    static void tick(Minecraft mc) {
        if (cooldown > 0) cooldown--;
        if (flash > 0) flash--;
        if (castDelay > 0) castDelay--;
        if (mc.level == null) return;
        if (++ticks % 40 == 0) SkinOverride.refreshModel(mc); // picks up F3+T / new packs
        EFFECTS.entrySet().removeIf(entry -> {
            Effect effect = entry.getValue();
            effect.age++;
            Entity entity = mc.level.getEntity(entry.getKey());
            boolean survived = entity instanceof LivingEntity living && living.isAlive()
                    && effect.age > effect.duration + 5;
            return entity == null || survived || effect.age > effect.duration + 60;
        });
    }

    /** Returns true when the right click was used for an ability. */
    public static boolean tryCast(Minecraft mc) {
        if (selected < 0 || !localIsRamiro(mc) || !mc.player.getMainHandItem().isEmpty()) return false;
        // Keep doors and chests usable: aiming at a block needs sneak to cast
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK && !mc.player.isShiftKeyDown())
            return false;
        if (castDelay == 0) {
            castDelay = 5;
            ClientPlayNetworking.send(new Payloads.Cast());
        }
        return true;
    }

    static void reset() {
        RAMIROS.clear();
        EFFECTS.clear();
        selected = -1;
        cooldown = flash = castDelay = 0;
    }
}
