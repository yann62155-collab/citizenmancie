package fr.citizen.mancie.sorts.necromancie.horde_des_morts;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.necromancie.Tombes;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Trente morts sortent de trois anneaux de tombes, vague après vague. */
@Sort(
   id = "horde_des_morts",
   mancie = Mancie.NECROMANCIE,
   ordre = 3,
   nom = "Horde des morts",
   description = "Trente morts en armure (1000 points de vie, coups lourds) sortent de terre en trois vagues pour 45 s. Ils attaquent tout le monde sauf toi et ta faction. H : les arrêter.",
   recharge = 150,
   mana = 60
)
public final class HordeDesMorts extends Spell {
   public static final double[] RAYONS = {4.0, 7.0, 10.0};
   public static final int[] TOMBES = {8, 10, 12};
   public static final int[] VAGUES = {26, 42, 58};
   public static final int DUREE = 900;
   public static final int TOTAL = 30;

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = level(p);
      Vec3 o = p.position();
      for (int i = 0; i < TOTAL; i++) {
         Vec3 t = Tombes.tombe(o, RAYONS, TOMBES, i);
         int k = Tombes.anneau(TOMBES, i);
         acte(p, lvl, VAGUES[k] + i % 4, () -> Tombes.sortir(p, lvl, t, DUREE, true));
      }

      for (int v : VAGUES) {
         acte(p, lvl, v, () -> boom(lvl, o, SoundEvents.WARDEN_EMERGE, 0.7F));
      }

      sound(p, SoundEvents.EVOKER_PREPARE_SUMMON, 0.45F);
      boom(lvl, o, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.4F);
      return true;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
