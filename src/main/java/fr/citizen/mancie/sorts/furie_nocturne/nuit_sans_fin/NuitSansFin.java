package fr.citizen.mancie.sorts.furie_nocturne.nuit_sans_fin;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Le lanceur disparaît et tranche les huit proies les plus proches ; les coupes s'ouvrent toutes ensemble. */
@Sort(
   actif = true,
   id = "nuit_sans_fin",
   mancie = Mancie.FURIE_NOCTURNE,
   ordre = 4,
   nom = "Nuit Sans Fin",
   description = "À 12 blocs : tu disparais, tranches 8 ennemis, puis les coupes s'ouvrent ensemble : {45} dégâts.",
   recharge = 120,
   mana = 50,
   hereditaire = true
)
public final class NuitSansFin extends Spell {
   /** Nuit : douze passages d'ombre, un silence, puis toutes les coupes s'ouvrent. */
   public static final double NUIT_RAYON = 12.0;
   public static final int NUIT_PROIES = 8;
   public static final int NUIT_PASSAGES = 12;
   public static final double NUIT_DEBUT = 22.0;
   public static final double NUIT_ECART = 4.5;
   public static final int NUIT_RETOUR = 84;
   public static final int NUIT_OUVERTURE = 98;

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = p.serverLevel();
      Vec3 o = p.position();
      List<LivingEntity> proies = Repere.autour(p, lvl, o, NUIT_RAYON).stream()
         .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(o)))
         .limit(NUIT_PROIES)
         .toList();
      if (proies.isEmpty()) {
         p.displayClientMessage(Component.literal("Aucune proie dans la nuit.").withColor(8947848), true);
         return false;
      }

      p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, NUIT_RETOUR, 0, false, false));
      for (LivingEntity e : proies) {
         touch(e);
         e.addEffect(entrave(NUIT_OUVERTURE, 3));
         e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, NUIT_OUVERTURE, 0, false, false));
      }

      for (Mob m : lvl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24.0), m -> m.getTarget() == p)) {
         m.setTarget(null);
      }

      boom(lvl, o, SoundEvents.WARDEN_NEARBY_CLOSER, 0.6F);
      for (int i = 0; i < NUIT_PASSAGES; i++) {
         LivingEntity e = proies.get(i % proies.size());
         float ton = 1.3F + 0.05F * i;
         acte(p, lvl, (int)Math.round(NUIT_DEBUT + (i + 0.6) * NUIT_ECART), () -> boom(lvl, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, ton));
      }

      acte(p, lvl, NUIT_RETOUR, () -> boom(lvl, o, SoundEvents.TRIDENT_RETURN, 0.5F));
      acte(p, lvl, NUIT_OUVERTURE, () -> {
         for (LivingEntity e : proies) {
            if (e.isAlive() && e.level() == lvl && e.distanceToSqr(o) < 1024.0) {
               damage(p, e, 45.0F);
               push(e, 0.6, o);
            }
         }

         boom(lvl, o, SoundEvents.PLAYER_ATTACK_CRIT, 0.5F);
         boom(lvl, o, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.6F);
         boom(lvl, o, SoundEvents.PHANTOM_BITE, 0.5F);
      });
      return true;
   }

   private static MobEffectInstance entrave(int duree, int force) {
      return new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duree, force, false, false);
   }
}
