package fr.citizen.mancie.sorts.luminomancie.revelation;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Fait briller tout ce qui vit alentour. */
@Sort(
   actif = true,
   id = "revelation",
   mancie = Mancie.LUMINOMANCIE,
   ordre = 3,
   nom = "Révélation",
   description = "Fait briller les créatures à 24 blocs pendant {13} s. Vision nocturne {30} s.",
   recharge = 30,
   mana = 15
)
public final class Revelation extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      for (LivingEntity e : around(p, 24.0)) {
         e.addEffect(eff(MobEffects.GLOWING, 260, 0));
         touch(e);
      }

      p.addEffect(eff(MobEffects.NIGHT_VISION, 600, 0));
      sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F);
      return true;
   }
}
