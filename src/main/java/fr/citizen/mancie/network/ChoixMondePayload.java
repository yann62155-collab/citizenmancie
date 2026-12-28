package fr.citizen.mancie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Monde choisi par le lanceur de la Porte des six mancies. */
public record ChoixMondePayload(String monde) implements CustomPacketPayload {
   public static final Type<ChoixMondePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "porte_choix"));
   public static final StreamCodec<ByteBuf, ChoixMondePayload> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(ChoixMondePayload::new, ChoixMondePayload::monde);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
