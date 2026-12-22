package dev.ramiro;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

public class RamiroMod implements ModInitializer {
    public static final String ID = "ramiro";
    public static final String[] SYMBOLS = {"phi", "pi", "e", "spiral", "sum", "euler"};
    public static final List<SimpleParticleType> MATH = new ArrayList<>();
    public static final SoundEvent WHISTLE = SoundEvent.createVariableRangeEvent(id("sonic_whistle"));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("sonic_whistle"), WHISTLE);
        for (String s : SYMBOLS) {
            SimpleParticleType type = FabricParticleTypes.simple();
            Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("math_" + s), type);
            MATH.add(type);
        }
        Payloads.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, env) -> RamiroCommand.register(dispatcher));

        ServerPlayNetworking.registerGlobalReceiver(Payloads.Select.TYPE,
                (payload, ctx) -> Abilities.select(ctx.player(), payload.ability()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Cast.TYPE,
                (payload, ctx) -> Abilities.cast(ctx.player()));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            sender.sendPacket(rolePayload(server));
            sender.sendPacket(Abilities.statePayload(handler.getPlayer()));
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            var stop = new Payloads.Dismantle(newPlayer.getId(), 0, 0);
            PlayerLookup.all(newPlayer.level().getServer()).forEach(p -> ServerPlayNetworking.send(p, stop));
        });

        // Melee Sonic Punch: replaces the vanilla attack so damage is exactly 8.0
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp) || !(entity instanceof LivingEntity target))
                return InteractionResult.PASS;
            return Abilities.melee(sp, target) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });

        // No fall damage from a Sonic Punch launch, so the total stays at 4 hearts
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypeTags.IS_FALL) && Abilities.isLaunched(entity.getUUID())));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Sequences.tick(server);
            Shadows.tick(server);
            Abilities.tickLaunched(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(Shadows::clearAll);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Sequences.reset();
            Shadows.reset();
            Abilities.reset();
        });
    }

    static Payloads.RoleSync rolePayload(MinecraftServer server) {
        return new Payloads.RoleSync(RoleState.get(server).all());
    }
}
