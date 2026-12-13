package fr.citizen.mancie.network;

import fr.citizen.mancie.CitizenMancie;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Serveur → client : sorts connus, avec le niveau et l'expérience de chacun (même ordre). */
public record SyncSpellsPayload(List<String> spells, List<Integer> levels, List<Integer> xp) implements CustomPacketPayload {
    public static final Type<SyncSpellsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenMancie.MODID, "sync_spells_v2"));

    public static final StreamCodec<ByteBuf, SyncSpellsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SyncSpellsPayload::spells,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SyncSpellsPayload::levels,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SyncSpellsPayload::xp,
            SyncSpellsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
