package fr.citizen.mancie.sorts.hematomancie.lame_de_sang;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Une lame lancée contre un peu de vie. */
@Sort(
   actif = true,
   id = "lame_de_sang",
   mancie = Mancie.HEMATOMANCIE,
   ordre = 2,
   nom = "Lame de sang",
   description = "Coûte 1,5 cœur : lame sanglante de {12} dégâts (16 blocs).",
   recharge = 5,
   mana = 10,
   vie = 3
)
public final class LameDeSang extends Spell {
   /** Ticks de vol de la lame : les dégâts tombent quand l'image touche. */
   public static int vol(double distance) {
      return SpellTiming.vol(distance, 2.2, 7);
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Hit hit = raycast(p, 16.0);
      LivingEntity target = hit.target();
      if (target == null) {
         bar(p, Component.literal("Aucune cible pour la lame.").withColor(8947848));
         return false;
      }

      strike(p, target, vol(hit.end().distanceTo(hand(p))), () -> damage(p, target, 12.0F));
      sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
      return true;
   }

   @Override
   protected double portee() {
      return 16.0;
   }
}
