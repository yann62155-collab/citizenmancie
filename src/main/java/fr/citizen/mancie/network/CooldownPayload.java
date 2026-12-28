package fr.citizen.mancie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record CooldownPayload(String spell, int ticks) implements CustomPacketPayload {
   public static final Type<CooldownPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("citizenmancie", "cooldown"));
   public static final StreamCodec<ByteBuf, CooldownPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, CooldownPayload::spell, ByteBufCodecs.VAR_INT, CooldownPayload::ticks, CooldownPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
