package fr.citizen.mancie.sorts.pyromancie.peau_de_braise;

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

/** Protège du feu ; des serpents de braise tournent autour du lanceur tant que ça dure. */
@Sort(
   actif = true,
   id = "peau_de_braise",
   mancie = Mancie.PYROMANCIE,
   ordre = 3,
   nom = "Peau de braise",
   description = "Résistance au feu pendant {45} s.",
   recharge = 45,
   mana = 20
)
public final class PeauDeBraise extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      MobEffectInstance skin = eff(MobEffects.FIRE_RESISTANCE, 900, 0);
      p.addEffect(skin);
      entourer(p, this, skin.getDuration());
      sound(p, SoundEvents.BLAZE_AMBIENT, 1.0F);
      return true;
   }

   @Override
   protected Holder<MobEffect> aura() {
      return MobEffects.FIRE_RESISTANCE;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
