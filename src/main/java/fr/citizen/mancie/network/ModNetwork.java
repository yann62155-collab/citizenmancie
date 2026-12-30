package fr.citizen.mancie.network;

import fr.citizen.mancie.client.ClientSpellData;
import fr.citizen.mancie.client.ClientWings;
import fr.citizen.mancie.spell.BloodWings;
import fr.citizen.mancie.spell.ManaSystem;
import fr.citizen.mancie.spell.MancieData;
import fr.citizen.mancie.spell.ModAttachments;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellCaster;
import fr.citizen.mancie.spell.WingKind;
import fr.citizen.mancie.spell.WingsState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
   private ModNetwork() {
   }

   public static void register(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar r = event.registrar("1").optional();
      r.playToClient(SyncSpellsPayload.TYPE, SyncSpellsPayload.STREAM_CODEC, (p, ctx) -> ClientSpellData.setSpells(p.spells(), p.levels(), p.xp()));
      r.playToClient(CooldownPayload.TYPE, CooldownPayload.STREAM_CODEC, (p, ctx) -> ClientSpellData.setCooldown(p.spell(), p.ticks()));
      r.playToClient(ManaPayload.TYPE, ManaPayload.STREAM_CODEC, (p, ctx) -> ClientSpellData.setMana(p.mana(), p.max()));
      r.playToClient(SpellVisualPayload.TYPE, SpellVisualPayload.STREAM_CODEC, (p, ctx) -> SpellVisualPayload.handle(p));
      r.playToClient(WingsPayload.TYPE, WingsPayload.STREAM_CODEC, (p, ctx) -> ClientWings.handle(p.entityId(), p.kind(), p.state()));
      r.playToServer(WingActionPayload.TYPE, WingActionPayload.STREAM_CODEC, (p, ctx) -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            BloodWings.onAction(sp, p.action(), p.charge());
         }
      });
      r.playToClient(ChoixPayload.TYPE, ChoixPayload.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> fr.citizen.mancie.client.ChoixScreen.ouvrir(p)));
      r.playToServer(ReponsePayload.TYPE, ReponsePayload.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            fr.citizen.mancie.spell.Choix.reponse(sp, p.sort(), p.choix());
         }
      }));
      r.playToServer(OrdrePayload.TYPE, OrdrePayload.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            fr.citizen.mancie.spell.Serviteurs.ordre(sp, p.ordre());
         }
      }));
      r.playToClient(MondesPayload.TYPE, MondesPayload.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> fr.citizen.mancie.client.PorteMondesScreen.ouvrir(p.mondes())));
      r.playToServer(ChoixMondePayload.TYPE, ChoixMondePayload.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            fr.citizen.mancie.spell.Portes.choix(sp, p.monde());
         }
      }));
      r.playToServer(CastSpellPayload.TYPE, CastSpellPayload.STREAM_CODEC, (p, ctx) -> {
         if (ctx.player() instanceof ServerPlayer sp) {
            SpellCaster.cast(sp, p.spell());
         }
      });
   }

   public static void syncSpells(ServerPlayer player) {
      ManaSystem.sync(player, true);
      if (player.connection.hasChannel(SyncSpellsPayload.TYPE)) {
         List<String> ids = new ArrayList<>();
         List<Integer> levels = new ArrayList<>();
         List<Integer> xp = new ArrayList<>();
         MancieData data = (MancieData)player.getData(ModAttachments.DATA);

         for (Spell s : data.known()) {
            if (s.actif()) {
               ids.add(s.id());
               levels.add(data.level(s));
               xp.add(data.xpOf(s));
            }
         }

         PacketDistributor.sendToPlayer(player, new SyncSpellsPayload(ids, levels, xp), new CustomPacketPayload[0]);
      }
   }

   public static void sendMana(ServerPlayer player, float mana, float max) {
      if (player.connection.hasChannel(ManaPayload.TYPE)) {
         PacketDistributor.sendToPlayer(player, new ManaPayload(mana, max), new CustomPacketPayload[0]);
      }
   }

   /** Prévient tous les joueurs du serveur ; sauf pour l'ouverture et la fermeture, l'auteur est exclu car il l'a déjà joué. */
   public static void broadcastWings(ServerPlayer owner, WingKind kind, WingsState state) {
      for (ServerPlayer viewer : owner.server.getPlayerList().getPlayers()) {
         if (viewer != owner || state == WingsState.ON || state == WingsState.OPENING || state == WingsState.OFF) {
            sendWings(viewer, owner, kind, state);
         }
      }
   }

   /** Donne à un joueur qui arrive l'état des ailes déjà ouvertes. */
   public static void syncWingsTo(ServerPlayer viewer) {
      for (ServerPlayer owner : viewer.server.getPlayerList().getPlayers()) {
         WingKind kind = BloodWings.kind(owner);
         if (kind != null) {
            sendWings(viewer, owner, kind, WingsState.ON);
            if (BloodWings.isHovering(owner)) {
               sendWings(viewer, owner, kind, WingsState.HOVER);
            }
         }
      }
   }

   public static void sendWings(ServerPlayer viewer, ServerPlayer owner, WingKind kind, WingsState state) {
      if (viewer.connection.hasChannel(WingsPayload.TYPE)) {
         PacketDistributor.sendToPlayer(viewer, new WingsPayload(owner.getId(), kind, state));
      }
   }

   public static void sendCooldown(ServerPlayer player, Spell spell, int ticks) {
      if (player.connection.hasChannel(CooldownPayload.TYPE)) {
         PacketDistributor.sendToPlayer(player, new CooldownPayload(spell.id(), ticks), new CustomPacketPayload[0]);
      }
   }
}
