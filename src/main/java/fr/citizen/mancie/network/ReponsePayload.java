package fr.citizen.mancie.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Éléments choisis par le joueur dans une liste envoyée par {@link ChoixPayload}. */
public record ReponsePayload(String sort, List<String> choix) implements CustomPacketPayload {
   public static final Type<ReponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "reponse"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ReponsePayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ReponsePayload::sort,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), ReponsePayload::choix,
      ReponsePayload::new
   );

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
