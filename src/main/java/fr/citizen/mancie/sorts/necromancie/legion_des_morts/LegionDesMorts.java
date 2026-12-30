package fr.citizen.mancie.sorts.necromancie.legion_des_morts;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.necromancie.Tombes;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Dix morts sortent de terre en cercle autour du nécromancien. */
@Sort(
   id = "legion_des_morts",
   mancie = Mancie.NECROMANCIE,
   ordre = 1,
   nom = "Légion des morts",
   description = "Dix morts sortent de terre autour de toi pour 60 s. Ils attaquent tout le monde sauf toi et ta faction. H : les arrêter.",
   recharge = 60,
   mana = 40
)
public final class LegionDesMorts extends Spell {
   public static final double[] RAYONS = {4.5};
   public static final int[] TOMBES = {10};
   public static final int SORTIE = 22;
   public static final int PAS = 2;
   public static final int DUREE = 1200;

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = level(p);
      Vec3 o = p.position();
      for (int i = 0; i < TOMBES[0]; i++) {
         Vec3 t = Tombes.tombe(o, RAYONS, TOMBES, i);
         acte(p, lvl, SORTIE + PAS * i, () -> Tombes.sortir(p, lvl, t, DUREE));
      }

      sound(p, SoundEvents.EVOKER_PREPARE_SUMMON, 0.6F);
      boom(lvl, o, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.5F);
      return true;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
