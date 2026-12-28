package fr.citizen.mancie.sorts.luminomancie.cathedrale_celeste;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Bâtit un {@link Sanctuaire} autour du lanceur. */
@Sort(
   actif = true,
   id = "cathedrale_celeste",
   mancie = Mancie.LUMINOMANCIE,
   ordre = 4,
   nom = "Cathédrale Céleste",
   description = "Sanctuaire de 20 s : tes alliés y guérissent et n'y meurent pas, les ennemis en sont repoussés.",
   recharge = 120,
   mana = 50,
   hereditaire = true
)
public final class CathedraleCeleste extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      return Sanctuaire.lancer(p, power());
   }

   @Override
   protected void tick(ServerPlayer p) {
      Sanctuaire.tick(p);
   }

   @Override
   protected void deconnexion(ServerPlayer p) {
      Sanctuaire.clear(p);
   }

   @Override
   protected boolean protege(LivingEntity e, DamageSource source) {
      return Sanctuaire.retient(e, source);
   }

   @Override
   protected void coup(Player auteur, LivingEntity victime) {
      Sanctuaire.agression(auteur, victime);
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
