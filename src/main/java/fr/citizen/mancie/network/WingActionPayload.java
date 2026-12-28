package fr.citizen.mancie.network;

import fr.citizen.mancie.spell.WingAction;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.ByIdMap.OutOfBoundsStrategy;

/** Client vers serveur : une action des ailes ; charge (0 à 1) ne sert qu'à l'envol. */
public record WingActionPayload(WingAction action, float charge) implements CustomPacketPayload {
   public static final Type<WingActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citizenmancie", "wing_move"));
   private static final StreamCodec<ByteBuf, WingAction> ACTION = ByteBufCodecs.idMapper(
      ByIdMap.continuous(WingAction::ordinal, WingAction.values(), OutOfBoundsStrategy.ZERO), WingAction::ordinal
   );
   public static final StreamCodec<ByteBuf, WingActionPayload> STREAM_CODEC = StreamCodec.composite(
      ACTION, WingActionPayload::action, ByteBufCodecs.FLOAT, WingActionPayload::charge, WingActionPayload::new
   );

   public WingActionPayload(WingAction action) {
      this(action, 0.0F);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
