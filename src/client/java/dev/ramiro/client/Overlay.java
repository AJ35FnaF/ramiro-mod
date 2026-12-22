package dev.ramiro.client;

import dev.ramiro.Ability;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class Overlay {
    static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Ability ability = Ability.byIndex(ClientState.selected);
        if (ability != null && ClientState.localIsRamiro(mc)) {
            var label = Component.translatable(ability.key());
            if (ClientState.cooldown > 0)
                label.append(String.format(" (%.1fs)", ClientState.cooldown / 20.0));
            graphics.text(mc.font, label, 8, graphics.guiHeight() - 20,
                    ClientState.cooldown > 0 ? 0xFF888888 : 0xFFFFD75E);
        }
        if (ClientState.flash > 0) {
            // solid for 0.5 s, then a 1.5 s fade; much softer with "Hide Lightning Flashes" on
            float alpha = Math.min(1.0F, ClientState.flash / 30.0F);
            if (mc.options.hideLightningFlash().get()) alpha *= 0.35F;
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ((int) (alpha * 255) << 24) | 0xFFFFFF);
        }
    }
}
