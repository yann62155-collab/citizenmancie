package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Cri qui repousse, commun aux deux dragons. Blanc : ralentit et gèle. Noir : ténèbres et faiblesse. */
public abstract class RugissementDragon extends Spell {
   private final boolean blanc;

   protected RugissementDragon(boolean blanc) {
      this.blanc = blanc;
   }

   /** Rayon de la première onde, l ticks après le cri. */
   public static double front(double l) {
      return 0.6 + 7.4 * (1.0 - Math.pow(1.0 - Math.min(1.0, l / 9.0), 1.8));
   }

   private static int arrivee(double distance) {
      return SpellTiming.arrivee(distance, 0.6, 7.4, 9.0, 1.8);
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Vec3 from = p.position();

      for (LivingEntity e : around(p, 8.0)) {
         strike(p, e, arrivee(e.distanceTo(p)), () -> {
            damage(p, e, 5.0F);
            push(e, 1.9, from);
            if (this.blanc) {
               e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
               e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 60));
            } else {
               e.addEffect(eff(MobEffects.DARKNESS, 140, 0));
               e.addEffect(eff(MobEffects.WEAKNESS, 140, 1));
            }
         });
      }

      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5F, this.blanc ? 1.2F : 0.7F);
      return true;
   }
}
