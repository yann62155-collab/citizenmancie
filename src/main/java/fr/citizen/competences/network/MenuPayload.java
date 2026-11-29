package fr.citizen.competences.network;

import fr.citizen.competences.CitizenCompetences;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur → client : état des compétences (JSON) ; open = ouvrir le menu. */
public record MenuPayload(String json, boolean open) implements CustomPacketPayload {
    public static final Type<MenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenCompetences.MODID, "menu"));

    public static final StreamCodec<ByteBuf, MenuPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(262144), MenuPayload::json,
            ByteBufCodecs.BOOL, MenuPayload::open,
            MenuPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
