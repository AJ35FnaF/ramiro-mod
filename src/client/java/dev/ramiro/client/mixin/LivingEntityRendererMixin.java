package dev.ramiro.client.mixin;

import dev.ramiro.client.ClientState;
import dev.ramiro.client.DismantleState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void ramiro$extract(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ClientState.Effect effect = ClientState.EFFECTS.get(entity.getId());
        float progress = effect == null ? 0 : Math.min(1.0F, (effect.age + partialTick) / effect.duration);
        ((DismantleState) state).ramiro$set(effect == null ? 0 : effect.mode, progress);
    }
}
