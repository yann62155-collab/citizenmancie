package fr.citizen.competences.network;

import fr.citizen.competences.CitizenCompetences;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client → serveur : "ameliorer:vie", "chance" ou "ouvrir". Le serveur vérifie tout. */
public record ActionPayload(String action) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenCompetences.MODID, "action"));

    public static final StreamCodec<ByteBuf, ActionPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(ActionPayload::new, ActionPayload::action);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
