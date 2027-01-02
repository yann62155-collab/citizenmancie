package fr.citizen.mancie;

import fr.citizen.mancie.command.MancieCommands;
import fr.citizen.mancie.network.ModNetwork;
import fr.citizen.mancie.spell.BloodWings;
import fr.citizen.mancie.spell.ManaSystem;
import fr.citizen.mancie.spell.SpellCaster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(modid = "citizenmancie")
public final class ServerEvents {
   private ServerEvents() {
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent event) {
      MancieCommands.register(event.getDispatcher());
      fr.citizen.mancie.spell.Portes.commande(event.getDispatcher());
      fr.citizen.mancie.spell.Serviteurs.commande(event.getDispatcher());
      fr.citizen.mancie.spell.AuraMains.commande(event.getDispatcher());
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ModNetwork.syncSpells(p);
         SpellCaster.connexion(p);
         ModNetwork.syncWingsTo(p);
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         BloodWings.deactivate(p, null);
         ModNetwork.syncSpells(p);
         ModNetwork.syncWingsTo(p);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ModNetwork.syncSpells(p);
      }
   }

   @SubscribeEvent
   public static void onFall(LivingFallEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && (BloodWings.absorbsFall(p) || SpellCaster.amortit(p))) {
         event.setCanceled(true);
      }
   }

   /** Priorité basse : un totem ou un autre mod qui sauve déjà le joueur passe avant. */
   @SubscribeEvent(priority = EventPriority.LOW)
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide && SpellCaster.survit(event.getEntity(), event.getSource())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onHurt(LivingDamageEvent.Post event) {
      if (event.getSource().getEntity() instanceof Player auteur) {
         SpellCaster.coup(auteur, event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         SpellCaster.tick(p);
         BloodWings.tick(p);
         if (p.tickCount % 20 == 0) {
            ManaSystem.tickSecond(p);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         BloodWings.deactivate(p, null);
         SpellCaster.deconnexion(p);
      }

      SpellCaster.clear(event.getEntity().getUUID());
      ManaSystem.clear(event.getEntity().getUUID());
   }
}
