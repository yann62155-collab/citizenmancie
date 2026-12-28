package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Ailes de sang et de dragon : état marche/arrêt, consommation de mana et battements. Le serveur décide, le client propose. */
public final class BloodWings {
   /** Délai entre deux battements, en ticks. Le serveur tolère deux ticks de moins à cause du réseau. */
   public static final int FLAP_DELAY = 14;
   /** Temps passé enveloppé dans ses ailes de dragon avant qu'elles s'ouvrent. */
   public static final int COCOON_TICKS = 18;
   private static final int TAKEOFF_DELAY = 10;
   private static final int SHOCK_DELAY = 60;
   private static final ResourceLocation HOVER_ID = ResourceLocation.fromNamespaceAndPath("citizenmancie", "ailes_de_sang");
   private static final double LOW_MANA = 8.0;
   private static final Map<UUID, State> ACTIVE = new HashMap<>();

   private BloodWings() {
   }

   public static boolean isActive(Player p) {
      return ACTIVE.containsKey(p.getUUID());
   }

   /** Paire d'ailes ouverte, ou null. */
   public static WingKind kind(Player p) {
      State s = ACTIVE.get(p.getUUID());
      return s == null ? null : s.kind;
   }

   public static boolean isHovering(Player p) {
      State s = ACTIVE.get(p.getUUID());
      return s != null && s.hover;
   }

   static void activate(ServerPlayer p, WingKind kind) {
      // Une seule paire à la fois : la nouvelle remplace l'autre.
      deactivate(p, null);
      ACTIVE.put(p.getUUID(), new State(kind));
      ModNetwork.broadcastWings(p, kind, kind.dragon() ? WingsState.OPENING : WingsState.ON);
      if (kind.dragon()) {
         p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9F, kind == WingKind.WHITE_DRAGON ? 1.4F : 0.7F);
      } else {
         p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.7F, 0.8F);
      }

      say(p, "Ailes déployées : maintiens saut au sol pour t'envoler ; en l'air, saut pour planer, double saut pour rester sur place ou repartir.", color(kind));
   }

   private static int color(WingKind kind) {
      return kind == WingKind.BLOOD ? 0xD04050 : kind.spell().mancie().rgb();
   }

   public static void deactivate(ServerPlayer p, String message) {
      State s = ACTIVE.remove(p.getUUID());
      if (s != null) {
         if (p.isFallFlying() && !p.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(p)) {
            p.stopFallFlying();
         }

         ModNetwork.broadcastWings(p, s.kind, WingsState.OFF);
         allowHover(p, false);
         p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s.kind.dragon() ? SoundEvents.ENDER_DRAGON_FLAP : SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 0.7F);
         if (message != null) {
            say(p, message, s.kind.dragon() ? color(s.kind) : 0xB0141E);
         }
      }
   }

   private static void setHover(ServerPlayer p, State s, boolean on) {
      if (s.hover != on) {
         s.hover = on;
         allowHover(p, on);
         ModNetwork.broadcastWings(p, s.kind, on ? WingsState.HOVER : WingsState.HOVER_END);
      }
   }

   /** Droit de rester en l'air, le temps du vol stationnaire : sans lui, le serveur expulserait le joueur. */
   private static void allowHover(ServerPlayer p, boolean allow) {
      AttributeInstance flight = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
      if (flight != null) {
         flight.removeModifier(HOVER_ID);
         if (allow) {
            flight.addTransientModifier(new AttributeModifier(HOVER_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
         }
      }

      if (!allow && p.getAbilities().flying && !p.mayFly()) {
         p.getAbilities().flying = false;
         p.onUpdateAbilities();
      }
   }

   /** À appeler une fois par tick et par joueur, côté serveur. */
   public static void tick(ServerPlayer p) {
      State s = ACTIVE.get(p.getUUID());
      if (s != null) {
         if (s.hover) {
            p.resetFallDistance();
            if (!canGlide(p)) {
               setHover(p, s, false);
            }
         }

         if (!p.isAlive() || p.isSpectator() || !p.getData(ModAttachments.DATA).has(s.kind.spell())) {
            deactivate(p, null);
            return;
         }

         double force = s.landing.step(p.getX(), p.getY(), p.getZ(), p.onGround(), p.isPassenger() || p.isInWater() || p.isInLava() || p.onClimbable());
         if (force != Landing.NONE && s.kind.dragon()) {
            // Des atterrissages en chaîne gardent l'onde, mais pas ses dégâts.
            boolean strong = s.age - s.lastShock >= SHOCK_DELAY;
            if (strong) {
               s.lastShock = s.age;
            }

            s.kind.spell().atterrissage(p, force, strong);
         }

         if (++s.age % 20 == 0 && !p.isCreative()) {
            double cost = s.hover || p.getAbilities().flying ? s.kind.hoverDrain : s.kind.drain;
            double left = ManaSystem.drain(p, cost / SpellLevels.power(p, s.kind.spell()));
            if (left <= 0.0) {
               // Aucun filet de sécurité : à court de mana en plein vol, on tombe.
               deactivate(p, "Plus de mana : tes ailes se dissolvent, tu es épuisé !");
            } else if (left <= LOW_MANA) {
               say(p, "Tes ailes faiblissent… " + (int)Math.ceil(left) + " mana", color(s.kind));
            }
         }
      }
   }

   /** Conditions pour planer, identiques des deux côtés. */
   public static boolean canGlide(Player p) {
      return !p.onGround()
         && !p.isPassenger()
         && !p.getAbilities().flying
         && !p.isInWater()
         && !p.isInLava()
         && !p.onClimbable()
         && !p.hasEffect(MobEffects.LEVITATION);
   }

   /** Vrai si les ailes remplacent l'élytre ce tick-ci (appelé par le mixin). */
   public static boolean keepsGliding(LivingEntity e) {
      return e instanceof ServerPlayer p && isActive(p) && p.isFallFlying() && canGlide(p);
   }

   public static void onAction(ServerPlayer p, WingAction action, float charge) {
      State s = ACTIVE.get(p.getUUID());
      boolean ready = s != null && p.isAlive();
      switch (action) {
         case GLIDE -> {
            if (ready && canGlide(p)) {
               setHover(p, s, false);
               p.startFallFlying();
            } else if (!p.isFallFlying()) {
               // Le client se croit en vol : cette paire d'appels force la remise à zéro de son état.
               p.stopFallFlying();
            }
         }
         case FLAP -> {
            if (ready && canGlide(p) && p.isFallFlying() && s.age - s.lastFlap >= FLAP_DELAY - 2 && canSpend(p, s.kind.flapMana())) {
               s.lastFlap = s.age;
               spend(p, s.kind.flapMana());
               // Le client a déjà bougé ; on garde la même vitesse ici pour les dégâts de chute et de choc.
               flap(p, s.kind);
               ModNetwork.broadcastWings(p, s.kind, WingsState.FLAP);
               p.level().playSound(p, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, s.kind.dragon() ? 1.3F : 0.55F, s.kind.dragon() ? 0.75F : 1.15F);
            }
         }
         case HOVER -> {
            if (ready && canGlide(p) && canSpend(p, s.kind.flapMana())) {
               if (p.isFallFlying()) {
                  p.stopFallFlying();
               }

               setHover(p, s, true);
            } else if (s != null) {
               ModNetwork.sendWings(p, p, s.kind, WingsState.HOVER_END);
            }
         }
         case HOVER_END -> {
            if (s != null) {
               setHover(p, s, false);
            }
         }
         case CHARGE, CHARGE_END -> {
            if (ready) {
               ModNetwork.broadcastWings(p, s.kind, action == WingAction.CHARGE ? WingsState.CHARGE : WingsState.CHARGE_END);
            }
         }
         case TAKEOFF -> {
            float k = Float.isFinite(charge) ? Math.clamp(charge, 0.0F, 1.0F) : 0.0F;
            if (ready && s.age - s.lastTakeoff >= TAKEOFF_DELAY && canSpend(p, s.kind.takeoffMana(k))) {
               s.lastTakeoff = s.age;
               spend(p, s.kind.takeoffMana(k));
               p.resetFallDistance();
               ModNetwork.broadcastWings(p, s.kind, WingsState.TAKEOFF);
               p.level().playSound(p, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, s.kind.dragon() ? 1.6F : 1.0F, s.kind.dragon() ? 0.55F : 0.75F);
               if (s.kind.dragon()) {
                  s.kind.spell().decollage(p);
               }
            }
         }
      }
   }

   /** Un dragon aux ailes ouvertes encaisse sa chute : c'est le sol qui prend le choc. */
   public static boolean absorbsFall(Player p) {
      WingKind kind = kind(p);
      return kind != null && kind.dragon();
   }

   private static boolean canSpend(ServerPlayer p, double mana) {
      return p.isCreative() || ManaSystem.available(p) >= mana;
   }

   private static void spend(ServerPlayer p, double mana) {
      if (!p.isCreative()) {
         ManaSystem.drain(p, mana);
      }
   }

   public static void flap(Player p, WingKind kind) {
      p.setDeltaMovement(kind.flap(p.getDeltaMovement(), p.getLookAngle()));
      p.resetFallDistance();
   }

   private static void say(ServerPlayer p, String text, int rgb) {
      p.displayClientMessage(Component.literal(text).withColor(rgb), true);
   }

   private static final class State {
      final WingKind kind;
      int age;
      int lastFlap = -FLAP_DELAY;
      int lastTakeoff = -TAKEOFF_DELAY;
      int lastShock = -SHOCK_DELAY;
      boolean hover;
      final Landing landing = new Landing();

      State(WingKind kind) {
         this.kind = kind;
      }
   }
}
