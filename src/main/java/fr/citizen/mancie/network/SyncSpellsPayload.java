package fr.citizen.mancie.network;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SyncSpellsPayload(List<String> spells, List<Integer> levels, List<Integer> xp) implements CustomPacketPayload {
   public static final Type<SyncSpellsPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("citizenmancie", "sync_spells_v2"));
   public static final StreamCodec<ByteBuf, SyncSpellsPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      SyncSpellsPayload::spells,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      SyncSpellsPayload::levels,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      SyncSpellsPayload::xp,
      SyncSpellsPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
