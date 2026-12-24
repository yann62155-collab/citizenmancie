package fr.citizen.mancie.network;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.SpellFx;
import fr.citizen.mancie.client.SpellGeometryRenderer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur → client : un sort vient d'être lancé.
 * Origine (pieds du lanceur), direction du regard, point d'arrivée (cible ou bloc visé),
 * id du lanceur (pour les effets qui le suivent) et niveau du sort (intensité).
 */
public record SpellVisualPayload(double x, double y, double z,
                                 double dx, double dy, double dz,
                                 double ex, double ey, double ez,
                                 int casterId, int level, String spellId) implements CustomPacketPayload {
    public static final Type<SpellVisualPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenMancie.MODID, "spell_visual_v2"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpellVisualPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z);
                buf.writeFloat((float) p.dx); buf.writeFloat((float) p.dy); buf.writeFloat((float) p.dz);
                buf.writeDouble(p.ex); buf.writeDouble(p.ey); buf.writeDouble(p.ez);
                buf.writeVarInt(p.casterId);
                buf.writeVarInt(p.level);
                buf.writeUtf(p.spellId);
            },
            buf -> new SpellVisualPayload(
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readVarInt(), buf.readVarInt(), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SpellVisualPayload p) {
        SpellGeometryRenderer.add(p.x(), p.y(), p.z(), p.spellId());
        SpellFx.start(p);
    }
}
