package fr.citizen.mancie.network;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.SpellGeometryRenderer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SpellVisualPayload(double x, double y, double z, String spellId) implements CustomPacketPayload {
    public static final Type<SpellVisualPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenMancie.MODID, "spell_visual"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellVisualPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.DOUBLE, SpellVisualPayload::x,
                    ByteBufCodecs.DOUBLE, SpellVisualPayload::y,
                    ByteBufCodecs.DOUBLE, SpellVisualPayload::z,
                    ByteBufCodecs.STRING_UTF8, SpellVisualPayload::spellId,
                    SpellVisualPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SpellVisualPayload payload) {
        SpellGeometryRenderer.add(payload.x(), payload.y(), payload.z(), payload.spellId());
    }
}
