package fr.citizen.mancie.sorts.pyromancie.renaissance_du_phenix;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.BloodWings;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Cendres, œuf, puis douze secondes de vol qui brûlent ce qui est survolé, et une seconde vie. */
@Sort(
   actif = true,
   id = "renaissance_du_phenix",
   mancie = Mancie.PYROMANCIE,
   ordre = 4,
   nom = "Renaissance du Phénix",
   description = "Deviens un phénix 12 s : vole et brûle ce que tu survoles, {10} dégâts. Si tu meurs, tu renais une fois.",
   recharge = 120,
   mana = 50,
   hereditaire = true
)
public final class RenaissanceDuPhenix extends Spell {
   /** L'œuf éclot, puis le vol dure douze secondes. */
   public static final int ECLOSION = 50;
   public static final int FIN = ECLOSION + 240;
   private static final ResourceLocation VOL_ID = ResourceLocation.fromNamespaceAndPath("citizenmancie", "phenix");
   private static final float VITESSE = 0.09F;
   private static final float VITESSE_NORMALE = 0.05F;
   private static final double LARGEUR = 3.0;
   private static final double HAUTEUR = 10.0;
   private static final int REPIT = 20;
   private static final int RAPPEL = 20;
   private static final Map<UUID, Etat> ACTIFS = new HashMap<>();

   private static final class Etat {
      final ServerLevel monde;
      int age;
      boolean renait = true;
      final Map<Integer, Integer> brules = new HashMap<>();

      Etat(ServerLevel monde) {
         this.monde = monde;
      }
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      if (p.isPassenger()) {
         p.stopRiding();
      }

      BloodWings.deactivate(p, null);
      this.deconnexion(p);
      ServerLevel lvl = p.serverLevel();
      ACTIFS.put(p.getUUID(), new Etat(lvl));
      // Immobile mais protégé tant que l'oeuf n'est pas ouvert.
      p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ECLOSION, 9, false, false));
      p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ECLOSION, 3, false, false));
      p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIN + 60, 0, false, false));
      boom(lvl, p.position(), SoundEvents.FIRECHARGE_USE, 0.6F);
      acte(p, lvl, 26, () -> boom(lvl, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.0F));
      acte(p, lvl, 38, () -> boom(lvl, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.3F));
      acte(p, lvl, ECLOSION, () -> envol(p, lvl));
      // Le droit de voler peut arriver chez le joueur après l'ordre de décoller : on le répète une fois.
      acte(p, lvl, ECLOSION + 3, () -> {
         if (ACTIFS.containsKey(p.getUUID())) {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
         }
      });
      for (int t = ECLOSION + 4; t < FIN; t += 2) {
         acte(p, lvl, t, () -> bruler(p, lvl));
      }

      return true;
   }

   private static void envol(ServerPlayer p, ServerLevel lvl) {
      if (ACTIFS.containsKey(p.getUUID())) {
         AttributeInstance vol = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
         if (vol != null) {
            vol.addOrUpdateTransientModifier(new AttributeModifier(VOL_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
         }

         if (p.isFallFlying()) {
            p.stopFallFlying();
         }

         p.getAbilities().setFlyingSpeed(VITESSE);
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
         p.setDeltaMovement(p.getDeltaMovement().add(0.0, 0.9, 0.0));
         p.hurtMarked = true;
         boom(lvl, p.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.3F);
         boom(lvl, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2F);
         boom(lvl, p.position(), SoundEvents.PHANTOM_SWOOP, 1.6F);
      }
   }

   private static void bruler(ServerPlayer p, ServerLevel lvl) {
      Etat s = ACTIFS.get(p.getUUID());
      if (s != null) {
         Vec3 o = p.position();
         AABB zone = new AABB(o.x - LARGEUR, o.y - HAUTEUR, o.z - LARGEUR, o.x + LARGEUR, o.y + 2.0, o.z + LARGEUR);
         for (LivingEntity e : lvl.getEntitiesOfClass(LivingEntity.class, zone, e -> e != p && e.isAlive() && !e.isSpectator())) {
            if (s.age - s.brules.getOrDefault(e.getId(), -REPIT) >= REPIT && p.hasLineOfSight(e)) {
               s.brules.put(e.getId(), s.age);
               damage(p, e, 10.0F);
               e.setRemainingFireTicks(Math.max(100, e.getRemainingFireTicks()));
            }
         }
      }
   }

   @Override
   protected void tick(ServerPlayer p) {
      Etat s = ACTIFS.get(p.getUUID());
      if (s == null) {
         return;
      }

      s.age++;
      if (!p.isAlive() || p.isSpectator() || p.level() != s.monde) {
         show(p, this, "fin_" + this.id(), p.position(), p.position());
         this.deconnexion(p);
      } else if (s.age >= FIN) {
         poser(p);
         // La chute qui suit la fin du vol ne blesse pas : on garde l'état jusqu'au sol.
         if (p.onGround() || p.isInWater() || s.age > FIN + 400) {
            ACTIFS.remove(p.getUUID());
         }
      } else {
         p.resetFallDistance();
         if (s.age > ECLOSION && s.age % 16 == 0 && p.getAbilities().flying) {
            s.monde.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, p.getSoundSource(), 1.0F, 1.3F);
         }

         if (s.age % RAPPEL == 0) {
            show(p, this, "suite_" + this.id(), p.position().add(0.0, 0.15, 0.0), new Vec3(s.age, 0.0, 0.0));
         }
      }
   }

   private static void poser(ServerPlayer p) {
      AttributeInstance vol = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
      if (vol != null && vol.hasModifier(VOL_ID)) {
         vol.removeModifier(VOL_ID);
         p.getAbilities().setFlyingSpeed(VITESSE_NORMALE);
         if (!p.mayFly()) {
            p.getAbilities().flying = false;
         }

         p.onUpdateAbilities();
      }
   }

   /** À la connexion : la vitesse de vol est sauvegardée avec le joueur, un arrêt brutal du serveur pourrait la laisser. */
   @Override
   protected void connexion(ServerPlayer p) {
      if (p.getAbilities().getFlyingSpeed() == VITESSE) {
         p.getAbilities().setFlyingSpeed(VITESSE_NORMALE);
         p.onUpdateAbilities();
      }
   }

   /** Rend le joueur à son état normal, quelle que soit l'étape. */
   @Override
   protected void deconnexion(ServerPlayer p) {
      if (ACTIFS.remove(p.getUUID()) != null) {
         poser(p);
      }
   }

   @Override
   protected boolean amortit(ServerPlayer p) {
      return ACTIFS.containsKey(p.getUUID());
   }

   /** Seconde vie, une seule fois par lancement. Le vide et /kill passent outre. */
   @Override
   protected boolean renait(ServerPlayer p, DamageSource source) {
      Etat s = ACTIFS.get(p.getUUID());
      if (s == null || !s.renait || s.age >= FIN || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return false;
      }

      s.renait = false;
      p.setHealth(p.getMaxHealth() * 0.5F);
      p.invulnerableTime = 40;
      show(p, this, "eclat_phenix", p.position(), p.position());
      boom(p.serverLevel(), p.position(), SoundEvents.TOTEM_USE, 0.8F);
      return true;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
