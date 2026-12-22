package dev.ramiro.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ramiro.Payloads;
import dev.ramiro.RamiroMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.particle.EndRodParticle;

public class RamiroClient implements ClientModInitializer {
    private static KeyMapping register(String name, String keyName) {
        InputConstants.Key key = InputConstants.getKey(keyName);
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(name, key.getType(), key.getValue(), KeyMapping.Category.MISC));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping[] menuKeys = {
                register("key.ramiro.menu", "key.keyboard.equal"),             // "=/+" on US layouts
                register("key.ramiro.menu_numpad", "key.keyboard.keypad.add"),
                register("key.ramiro.menu_es", "key.keyboard.right.bracket")   // "+" key on Spanish layouts
        };
        RamiroMod.MATH.forEach(type ->
                ParticleProviderRegistry.getInstance().register(type, EndRodParticle.Provider::new));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.RoleSync.TYPE, (p, ctx) -> ClientState.roles(p.players()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.State.TYPE, (p, ctx) -> ClientState.state(p.selected(), p.cooldown()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Flash.TYPE, (p, ctx) -> ClientState.flash = p.ticks());
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Dismantle.TYPE,
                (p, ctx) -> ClientState.dismantle(p.entityId(), p.mode(), p.duration()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            for (KeyMapping key : menuKeys) {
                while (key.consumeClick()) {
                    if (ClientState.localIsRamiro(mc)) mc.gui.setScreen(new AbilityScreen());
                }
            }
            ClientState.tick(mc);
        });
       //HudElementRegistry.addLast(RamiroMod.id("overlay"), (graphics, deltaTracker) -> Overlay.draw(graphics, deltaTracker));
    }
}
