package fr.citizen.mancie.sorts.hematomancie.pacte_de_sang;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** De la force contre du sang ; le cœur bat autour du lanceur tant que ça dure. */
@Sort(
   actif = true,
   id = "pacte_de_sang",
   mancie = Mancie.HEMATOMANCIE,
   ordre = 3,
   nom = "Pacte de sang",
   description = "Coûte 3 cœurs : Force II et Vitesse pendant {20} s.",
   recharge = 60,
   mana = 30,
   vie = 6
)
public final class PacteDeSang extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      MobEffectInstance strength = eff(MobEffects.DAMAGE_BOOST, 400, 1);
      p.addEffect(strength);
      entourer(p, this, strength.getDuration());
      p.addEffect(eff(MobEffects.MOVEMENT_SPEED, 400, 0));
      sound(p, SoundEvents.WARDEN_HEARTBEAT, 0.6F);
      return true;
   }

   @Override
   protected Holder<MobEffect> aura() {
      return MobEffects.DAMAGE_BOOST;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
