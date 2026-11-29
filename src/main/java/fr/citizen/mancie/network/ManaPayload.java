package fr.citizen.mancie.network;

import fr.citizen.mancie.CitizenMancie;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur → client : mana actuel et maximum (pour la barre de mana et la roulette). */
public record ManaPayload(float mana, float max) implements CustomPacketPayload {
    public static final Type<ManaPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenMancie.MODID, "mana"));

    public static final StreamCodec<ByteBuf, ManaPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ManaPayload::mana,
            ByteBufCodecs.FLOAT, ManaPayload::max,
            ManaPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
