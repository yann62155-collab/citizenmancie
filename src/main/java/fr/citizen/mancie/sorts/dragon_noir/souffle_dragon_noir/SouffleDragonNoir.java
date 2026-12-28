package fr.citizen.mancie.sorts.dragon_noir.souffle_dragon_noir;

import fr.citizen.mancie.sorts.commun.SouffleDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans SouffleDragon. */
@Sort(
   actif = true,
   id = "souffle_dragon_noir",
   mancie = Mancie.DRAGON_NOIR,
   ordre = 1,
   nom = "Souffle du Dragon Noir",
   description = "Cône de foudre et de flammes rouges (12 blocs) : {10} dégâts et brûlure 6 s.",
   recharge = 10,
   mana = 40
)
public final class SouffleDragonNoir extends SouffleDragon {
   public SouffleDragonNoir() {
      super(false);
   }
}
