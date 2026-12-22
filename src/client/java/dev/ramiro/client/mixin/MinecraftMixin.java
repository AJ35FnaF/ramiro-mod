package dev.ramiro.client.mixin;

import dev.ramiro.client.ClientState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla sends nothing for an empty-hand right click in the air, so hook it here. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void ramiro$cast(CallbackInfo ci) {
        if (ClientState.tryCast((Minecraft) (Object) this)) ci.cancel();
    }
}
