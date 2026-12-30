package fr.citizen.mancie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Ordre du nécromancien à ses serviteurs : 0 s'arrêter ou repartir, 1 changer qui ils attaquent. */
public record OrdrePayload(int ordre) implements CustomPacketPayload {
   public static final Type<OrdrePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "ordre"));
   public static final StreamCodec<ByteBuf, OrdrePayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(OrdrePayload::new, OrdrePayload::ordre);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
