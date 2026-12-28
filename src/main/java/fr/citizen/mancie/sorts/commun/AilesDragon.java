package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.BloodWings;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellLevels;
import fr.citizen.mancie.spell.WingKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ailes des deux dragons : cocon, ouverture qui frappe, puis ondes au sol. Le vol est réglé dans WingKind et BloodWings. */
public abstract class AilesDragon extends Spell {
   private final boolean blanc;

   protected AilesDragon(boolean blanc) {
      this.blanc = blanc;
   }

   private String dragon() {
      return this.blanc ? "dragon_blanc" : "dragon_noir";
   }

   @Override
   protected WingKind ailes() {
      return this.blanc ? WingKind.WHITE_DRAGON : WingKind.BLACK_DRAGON;
   }

   @Override
   protected String visuel() {
      return "cocon_" + this.dragon();
   }

   /** Le dragon s'enveloppe dans ses ailes ; tout part quand elles s'ouvrent, sauf s'il les a refermées entre-temps. */
   @Override
   protected boolean lancer(ServerPlayer p) {
      later(p, BloodWings.COCOON_TICKS, () -> {
         if (p.isAlive() && BloodWings.kind(p) == this.ailes()) {
            this.deployer(p);
         }
      });
      return true;
   }

   private void deployer(ServerPlayer p) {
      for (LivingEntity e : around(p, 5.0)) {
         push(e, 1.2, p.position());
         if (this.blanc) {
            damage(p, e, 5.0F);
            e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
         } else {
            damage(p, e, 7.0F);
            e.addEffect(eff(MobEffects.WEAKNESS, 80, 0));
         }
      }

      if (!this.blanc) {
         lightningAround(p, 2);
      }

      Vec3 feet = p.position().add(0.0, 0.15, 0.0);
      show(p, this, "ouverture_" + this.dragon(), feet, feet);
      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.2F, this.blanc ? 1.3F : 0.8F);
      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.4F, 0.6F);
   }

   /** Envol : onde au sol, et la foudre pour le noir. Sans dégâts. */
   @Override
   protected void decollage(ServerPlayer p) {
      Vec3 feet = p.position().add(0.0, 0.15, 0.0);
      show(p, this, this.id(), feet, feet);
      if (!this.blanc) {
         lightningAround(p, 1);
      }
   }

   /** Onde de choc selon la force d'arrivée. */
   @Override
   protected void atterrissage(ServerPlayer p, double force, boolean forte) {
      double radius = 3.5 + 4.5 * force;
      Vec3 feet = p.position().add(0.0, 0.15, 0.0);
      show(p, this, "onde_" + this.dragon(), feet, feet.add(radius, 0.0, 0.0));
      p.level().playSound(
         null, p.getX(), p.getY(), p.getZ(), force > 0.4 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS,
         (float)(0.8 + force), (float)(1.0 - 0.35 * force)
      );
      if (!this.blanc && force > 0.4) {
         lightningAround(p, 1);
      }

      if (forte) {
         avecPuissance(SpellLevels.power(p, this), () -> {
            for (LivingEntity e : around(p, radius)) {
               // L'onde court au sol : ce qui vole ou se tient à un autre étage n'est pas touché.
               if (Math.abs(e.getY() - p.getY()) < 2.5) {
                  if (force > 0.25) {
                     damage(p, e, (float)(6.0 * force));
                  }

                  push(e, 0.5 + 1.1 * force, p.position());
               }
            }
         });
      }
   }

   private static void lightningAround(ServerPlayer p, int n) {
      for (int i = 0; i < n; i++) {
         double a = p.getRandom().nextDouble() * Math.PI * 2.0;
         lightning(level(p), p.position().add(Math.cos(a) * 4.0, 0.0, Math.sin(a) * 4.0));
      }
   }
}
