package dev.ramiro.client;

import dev.ramiro.Ability;
import dev.ramiro.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AbilityScreen extends Screen {
    public AbilityScreen() {
        super(Component.translatable("screen.ramiro.title"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 100, top = height / 2 - 48;
        addRenderableWidget(new StringWidget(left, top - 20, 200, 12, title, font));
        for (Ability ability : Ability.values()) {
            Component label = Component.translatable(ability.key());
            if (ability.ordinal() == ClientState.selected) label = Component.literal("> ").append(label).append(" <");
            addRenderableWidget(Button.builder(label, button -> {
                ClientPlayNetworking.send(new Payloads.Select(ability.ordinal()));
                onClose();
            }).bounds(left, top + ability.ordinal() * 24, 200, 20).build());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
