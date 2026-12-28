package fr.citizen.mancie.sorts.dragon_blanc.souffle_dragon_blanc;

import fr.citizen.mancie.sorts.commun.SouffleDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans SouffleDragon. */
@Sort(
   actif = true,
   id = "souffle_dragon_blanc",
   mancie = Mancie.DRAGON_BLANC,
   ordre = 1,
   nom = "Souffle du Dragon Blanc",
   description = "Cône de glace et de flammes bleues (12 blocs) : {10} dégâts, gel et brûlure 6 s.",
   recharge = 10,
   mana = 40
)
public final class SouffleDragonBlanc extends SouffleDragon {
   public SouffleDragonBlanc() {
      super(true);
   }
}
