package fr.citizen.mancie.sorts.luminomancie.lumiere_guerisseuse;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

/** Soigne le lanceur et les joueurs proches. */
@Sort(
   actif = true,
   id = "lumiere_guerisseuse",
   mancie = Mancie.LUMINOMANCIE,
   ordre = 1,
   nom = "Lumière guérisseuse",
   description = "Te soigne de {4} cœurs, et de {3} cœurs les joueurs à 5 blocs.",
   recharge = 20,
   mana = 25
)
public final class LumiereGuerisseuse extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      p.heal(8.0F * power());

      for (Player o : p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(5.0), ox -> ox != p && ox.isAlive() && !ox.isSpectator())) {
         o.heal(6.0F * power());
         touch(o);
      }

      sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F);
      return true;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
