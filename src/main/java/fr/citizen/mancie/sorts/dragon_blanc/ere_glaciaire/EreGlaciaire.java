package fr.citizen.mancie.sorts.dragon_blanc.ere_glaciaire;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Magie;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Une vague de glace fige ce qu'elle prend, puis se brise. */
@Sort(
   actif = true,
   id = "ere_glaciaire",
   mancie = Mancie.DRAGON_BLANC,
   ordre = 4,
   nom = "Ère Glaciaire",
   description = "Vague de glace de 28 blocs droit devant : elle fige tout 5 s, puis se brise : {50} dégâts.",
   recharge = 120,
   mana = 50,
   hereditaire = true
)
public final class EreGlaciaire extends Spell {
   public static final int GLACE_DEPART = 16;
   public static final int GLACE_ARRET = 78;
   public static final int GLACE_BRIS = 172;

   /** Avancée de la crête de la vague devant le lanceur. */
   public static double vague(double t) {
      return -1.0 + 28.0 * Math.pow(Math.clamp((t - GLACE_DEPART) / (GLACE_ARRET - GLACE_DEPART), 0.0, 1.0), 0.85);
   }

   /** Demi-largeur du chemin gelé à la distance z. */
   public static double couloir(double z) {
      return 4.0 + 0.27 * z;
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = p.serverLevel();
      Repere r = Repere.de(p);
      Map<LivingEntity, Vec3> pris = new HashMap<>();
      couloir(p, lvl, r, 30.0).forEach(Magie::touch);
      boom(lvl, r.o(), SoundEvents.PLAYER_HURT_FREEZE, 0.5F);
      for (int t = GLACE_DEPART; t <= GLACE_ARRET; t += 2) {
         int age = t;
         acte(p, lvl, t, () -> {
            double z = vague(age);
            for (LivingEntity e : couloir(p, lvl, r, z + 3.5)) {
               if (pris.putIfAbsent(e, e.position()) == null) {
                  int reste = GLACE_BRIS - age;
                  e.addEffect(entrave(reste, 9));
                  e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, reste, 4, false, false));
                  e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, reste, 4, false, false));
                  e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 2 * reste));
                  lvl.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.GLASS_PLACE, p.getSoundSource(), 1.5F, 0.6F);
               }
            }

            if (age % 8 == 0) {
               boom(lvl, r.point(0.0, z), SoundEvents.GLASS_BREAK, 0.5F);
               boom(lvl, r.point(0.0, z), SoundEvents.ENDER_DRAGON_FLAP, 0.7F);
            }
         });
      }

      acte(p, lvl, 30, () -> boom(lvl, r.point(0.0, 8.0), SoundEvents.ENDER_DRAGON_GROWL, 1.2F));
      // Un saut ou un choc ne libère pas : la glace ramène à sa place.
      for (int t = GLACE_DEPART + 4; t < GLACE_BRIS; t += 4) {
         acte(p, lvl, t, () -> pris.forEach((e, ici) -> {
            if (e.isAlive() && e.level() == lvl && e.position().subtract(ici).horizontalDistanceSqr() > 0.5 && e.distanceToSqr(ici) < 256.0) {
               e.teleportTo(ici.x, e.getY(), ici.z);
            }
         }));
      }

      acte(p, lvl, GLACE_BRIS, () -> {
         for (Map.Entry<LivingEntity, Vec3> v : pris.entrySet()) {
            LivingEntity e = v.getKey();
            if (e.isAlive() && e.level() == lvl && e.distanceToSqr(v.getValue()) < 64.0) {
               damage(p, e, 50.0F);
            }
         }

         Vec3 crete = r.point(0.0, vague(GLACE_ARRET));
         boom(lvl, crete, SoundEvents.GLASS_BREAK, 0.4F);
         boom(lvl, crete, SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
         boom(lvl, r.o(), SoundEvents.GLASS_BREAK, 0.6F);
      });
      return true;
   }

   private static List<LivingEntity> couloir(ServerPlayer p, ServerLevel lvl, Repere r, double front) {
      return Repere.autour(p, lvl, r.point(0.0, 14.0), 24.0).stream()
         .filter(e -> r.z(e) > 0.0 && r.z(e) < front && Math.abs(r.x(e)) < couloir(r.z(e)) + 0.5)
         .toList();
   }

   private static MobEffectInstance entrave(int duree, int force) {
      return new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duree, force, false, false);
   }
}
