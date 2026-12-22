package dev.ramiro;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.UUID;

/** Particles and sounds use vanilla packets; these carry what vanilla cannot. */
public final class Payloads {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(RamiroMod.id(name));
    }

    public record RoleSync(List<UUID> players) implements CustomPacketPayload {
        public static final Type<RoleSync> TYPE = Payloads.type("roles");
        static final StreamCodec<RegistryFriendlyByteBuf, RoleSync> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), RoleSync::players, RoleSync::new);
        public Type<RoleSync> type() { return TYPE; }
    }

    /** Sent to the caster: equipped ability (-1 = none) and remaining cooldown. */
    public record State(int selected, int cooldown) implements CustomPacketPayload {
        public static final Type<State> TYPE = Payloads.type("state");
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::selected, ByteBufCodecs.VAR_INT, State::cooldown, State::new);
        public Type<State> type() { return TYPE; }
    }

    public record Flash(int ticks) implements CustomPacketPayload {
        public static final Type<Flash> TYPE = Payloads.type("flash");
        static final StreamCodec<RegistryFriendlyByteBuf, Flash> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Flash::ticks, Flash::new);
        public Type<Flash> type() { return TYPE; }
    }

    /** mode 1 = ash, 2 = mathematical; duration 0 = stop. */
    public record Dismantle(int entityId, int mode, int duration) implements CustomPacketPayload {
        public static final Type<Dismantle> TYPE = Payloads.type("dismantle");
        static final StreamCodec<RegistryFriendlyByteBuf, Dismantle> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Dismantle::entityId, ByteBufCodecs.VAR_INT, Dismantle::mode,
                ByteBufCodecs.VAR_INT, Dismantle::duration, Dismantle::new);
        public Type<Dismantle> type() { return TYPE; }
    }

    public record Select(int ability) implements CustomPacketPayload {
        public static final Type<Select> TYPE = Payloads.type("select");
        static final StreamCodec<RegistryFriendlyByteBuf, Select> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Select::ability, Select::new);
        public Type<Select> type() { return TYPE; }
    }

    public record Cast() implements CustomPacketPayload {
        public static final Type<Cast> TYPE = Payloads.type("cast");
        static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC = StreamCodec.unit(new Cast());
        public Type<Cast> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(RoleSync.TYPE, RoleSync.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Flash.TYPE, Flash.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Dismantle.TYPE, Dismantle.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Select.TYPE, Select.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Cast.TYPE, Cast.CODEC);
    }
}
