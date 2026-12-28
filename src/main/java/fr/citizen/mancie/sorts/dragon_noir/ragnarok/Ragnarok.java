package fr.citizen.mancie.sorts.dragon_noir.ragnarok;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Magie;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Un dragon sort de terre derrière le lanceur : son rayon balaie l'avant, puis il mord. */
@Sort(
   actif = true,
   id = "ragnarok",
   mancie = Mancie.DRAGON_NOIR,
   ordre = 4,
   nom = "Ragnarök",
   description = "Un dragon colossal surgit derrière toi : son rayon balaie l'avant, {25} dégâts, puis il mord : {60}.",
   recharge = 120,
   mana = 50,
   hereditaire = true
)
public final class Ragnarok extends Spell {
   public static final int RAYON_DEBUT = 78;
   public static final int RAYON_FIN = 132;
   public static final int MORSURE = 155;
   public static final double MORSURE_DISTANCE = 14.0;
   public static final double MORSURE_RAYON = 5.0;
   /** Demi-largeur de la bande brûlée par le rayon. */
   public static final double RAYON_LARGEUR = 4.0;
   private static final double[] RAYON_DISTANCES = {20.0, 13.0, 6.0};
   private static final int BALAYAGE = 18;

   /** Trois balayages, du plus loin au plus près, en sens alternés. Angle vers la gauche du lanceur, en radians. */
   public static double rayonAngle(double t) {
      double u = Math.clamp(t - RAYON_DEBUT, 0.0, 3.0 * BALAYAGE - 0.001);
      int passe = (int)(u / BALAYAGE);
      double k = u / BALAYAGE - passe;
      double s = -1.15 + 2.3 * k * k * (3.0 - 2.0 * k);
      return passe % 2 == 0 ? s : -s;
   }

   public static double rayonDistance(double t) {
      double u = Math.clamp(t - RAYON_DEBUT, 0.0, 3.0 * BALAYAGE - 0.001) / BALAYAGE;
      int passe = (int)u;
      double r = RAYON_DISTANCES[passe];
      // Glisse vers le cercle suivant à la fin du balayage.
      double k = Math.clamp((u - passe - 0.8) / 0.2, 0.0, 1.0);
      return passe < 2 ? r + (RAYON_DISTANCES[passe + 1] - r) * k : r;
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = p.serverLevel();
      Repere r = Repere.de(p);
      Vec3 gouffre = r.point(0.0, -10.0);
      Set<LivingEntity> brules = new HashSet<>();
      Repere.autour(p, lvl, r.o(), 24.0).stream().filter(e -> r.z(e) > 0.0).forEach(Magie::touch);
      boom(lvl, gouffre, SoundEvents.WARDEN_EMERGE, 0.5F);
      acte(p, lvl, 28, () -> boom(lvl, gouffre, SoundEvents.GENERIC_EXPLODE.value(), 0.5F));
      acte(p, lvl, 54, () -> boom(lvl, gouffre, SoundEvents.ENDER_DRAGON_GROWL, 0.5F));
      acte(p, lvl, 68, () -> boom(lvl, r.o(), SoundEvents.WARDEN_SONIC_CHARGE, 0.8F));
      for (int t = RAYON_DEBUT; t < RAYON_FIN; t++) {
         int age = t;
         acte(p, lvl, t, () -> balayer(p, lvl, r, age, brules));
      }

      acte(p, lvl, 146, () -> boom(lvl, r.o(), SoundEvents.ENDER_DRAGON_GROWL, 0.7F));
      acte(p, lvl, MORSURE, () -> {
         Vec3 but = r.point(0.0, MORSURE_DISTANCE);
         for (LivingEntity e : Repere.autour(p, lvl, but, MORSURE_RAYON)) {
            damage(p, e, 60.0F);
            push(e, 1.0, r.o());
         }

         boom(lvl, but, SoundEvents.EVOKER_FANGS_ATTACK, 0.4F);
         boom(lvl, but, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.6F);
      });
      acte(p, lvl, 176, () -> boom(lvl, gouffre, SoundEvents.WARDEN_DIG, 0.5F));
      return true;
   }

   /** Tout ce que la bande brûlée a franchi pendant ce tick, une seule fois par créature. */
   private static void balayer(ServerPlayer p, ServerLevel lvl, Repere r, int age, Set<LivingEntity> brules) {
      double a0 = rayonAngle(age - 1);
      double a1 = rayonAngle(age);
      double d = rayonDistance(age);
      Vec3 but = r.point(Math.sin(a1) * d, Math.cos(a1) * d);
      double large = RAYON_LARGEUR;
      for (LivingEntity e : Repere.autour(p, lvl, r.o(), d + large)) {
         double de = Math.hypot(r.x(e), r.z(e));
         double angle = Math.atan2(r.x(e), r.z(e));
         double marge = large * 0.6 / Math.max(3.0, d);
         if (Math.abs(de - d) < large && angle > Math.min(a0, a1) - marge && angle < Math.max(a0, a1) + marge && brules.add(e)) {
            damage(p, e, 25.0F);
            e.setRemainingFireTicks(Math.max(100, e.getRemainingFireTicks()));
            push(e, 0.8, r.o());
         }
      }

      if (age % 5 == 0) {
         boom(lvl, but, SoundEvents.FIRECHARGE_USE, 0.5F);
      }

      if ((age - RAYON_DEBUT) % 18 == 0) {
         boom(lvl, but, SoundEvents.WARDEN_SONIC_BOOM, 0.6F);
      }
   }
}
