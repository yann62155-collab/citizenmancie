package fr.citizen.mancie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CastSpellPayload(String spell) implements CustomPacketPayload {
   public static final Type<CastSpellPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("citizenmancie", "cast"));
   public static final StreamCodec<ByteBuf, CastSpellPayload> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(CastSpellPayload::new, CastSpellPayload::spell);

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
