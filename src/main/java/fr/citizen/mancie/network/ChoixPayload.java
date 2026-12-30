package fr.citizen.mancie.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Liste à choisir avant de lancer un sort : jusqu'à max éléments parmi options. */
public record ChoixPayload(String sort, String titre, List<String> options, int max) implements CustomPacketPayload {
   public static final Type<ChoixPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "choix"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ChoixPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ChoixPayload::sort,
      ByteBufCodecs.STRING_UTF8, ChoixPayload::titre,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(128)), ChoixPayload::options,
      ByteBufCodecs.VAR_INT, ChoixPayload::max,
      ChoixPayload::new
   );

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
