package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Souffle en cône, commun aux deux dragons. Blanc : gèle. Noir : la foudre tombe sur la cible la plus proche. */
public abstract class SouffleDragon extends Spell {
   public static final int DEPART = 2;
   public static final double VITESSE = 1.1;
   private final boolean blanc;

   protected SouffleDragon(boolean blanc) {
      this.blanc = blanc;
   }

   /** Ticks avant que le souffle atteigne cette distance. */
   public static int vol(double distance) {
      return DEPART + Math.max(2, (int)Math.ceil(distance / VITESSE));
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Vec3 eye = p.getEyePosition();
      Vec3 mouth = mouth(p);
      Vec3 dir = p.getLookAngle();
      LivingEntity first = null;
      double best = Double.MAX_VALUE;

      for (LivingEntity e : around(p, 12.0)) {
         Vec3 center = e.getBoundingBox().getCenter();
         Vec3 to = center.subtract(eye);
         if (!(to.length() < 0.01) && !(to.normalize().dot(dir) < 0.82) && p.hasLineOfSight(e)) {
            strike(p, e, vol(center.distanceTo(mouth)), () -> {
               damage(p, e, 10.0F);
               e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 120));
               if (this.blanc) {
                  e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 120));
                  e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
               }
            });
            double dist = to.lengthSqr();
            if (dist < best) {
               best = dist;
               first = e;
            }
         }
      }

      if (!this.blanc && first != null) {
         LivingEntity struck = first;
         strike(p, struck, vol(struck.getBoundingBox().getCenter().distanceTo(mouth)), () -> {
            lightning(level(p), struck.position());
            damage(p, struck, 5.0F);
         });
      }

      sound(p, SoundEvents.ENDER_DRAGON_SHOOT, this.blanc ? 1.3F : 0.8F);
      if (this.blanc) {
         sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.7F);
      }

      return true;
   }

   @Override
   protected double portee() {
      return 12.0;
   }
}
