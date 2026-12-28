package fr.citizen.mancie.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Mondes où la Porte des six mancies peut mener, envoyés au lanceur pour qu'il choisisse. */
public record MondesPayload(List<String> mondes) implements CustomPacketPayload {
   public static final Type<MondesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "porte_mondes"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MondesPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)), MondesPayload::mondes, MondesPayload::new
   );

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
