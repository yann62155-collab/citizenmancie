package fr.citizen.mancie.network;

import fr.citizen.mancie.spell.WingKind;
import fr.citizen.mancie.spell.WingsState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.ByIdMap.OutOfBoundsStrategy;

/** Serveur vers client : les ailes d'un joueur s'ouvrent, se referment ou battent. */
public record WingsPayload(int entityId, WingKind kind, WingsState state) implements CustomPacketPayload {
   public static final Type<WingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "wings_kind"));
   private static final StreamCodec<ByteBuf, WingKind> KIND = ByteBufCodecs.idMapper(
      ByIdMap.continuous(WingKind::ordinal, WingKind.values(), OutOfBoundsStrategy.ZERO), WingKind::ordinal
   );
   private static final StreamCodec<ByteBuf, WingsState> STATE = ByteBufCodecs.idMapper(
      ByIdMap.continuous(WingsState::ordinal, WingsState.values(), OutOfBoundsStrategy.ZERO), WingsState::ordinal
   );
   public static final StreamCodec<ByteBuf, WingsPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, WingsPayload::entityId, KIND, WingsPayload::kind, STATE, WingsPayload::state, WingsPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
