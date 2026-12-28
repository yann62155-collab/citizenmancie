package fr.citizen.mancie.sorts.hematomancie.ailes_de_sang;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.WingKind;
import net.minecraft.server.level.ServerPlayer;

/** Ouvre les ailes. Le vol lui-même, commun à toutes les ailes, est réglé dans WingKind et BloodWings. */
@Sort(
   actif = true,
   id = "ailes_de_sang",
   mancie = Mancie.HEMATOMANCIE,
   ordre = 4,
   nom = "Ailes de sang",
   description = "Coûte 2 cœurs. Maintiens saut : envol ; en l'air, saut : planer, double : sur place. {/1} à {/2} mana/s.",
   recharge = 5,
   mana = 10,
   vie = 4
)
public final class AilesDeSang extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      return true;
   }

   @Override
   protected WingKind ailes() {
      return WingKind.BLOOD;
   }
}
