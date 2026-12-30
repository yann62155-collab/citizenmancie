package fr.citizen.mancie.sorts.necromancie.pentagramme_maudit;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Serviteurs;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Un pentagramme s'ouvre sous le nécromancien et frappe trois fois tout ce qui se tient dessus. */
@Sort(
   id = "pentagramme_maudit",
   mancie = Mancie.NECROMANCIE,
   ordre = 2,
   nom = "Pentagramme maudit",
   description = "Pentagramme de 6 blocs sous toi : trois frappes de {4} dégâts et flétrissement 3 s. Tes serviteurs sont épargnés.",
   recharge = 12,
   mana = 25
)
public final class PentagrammeMaudit extends Spell {
   public static final double RAYON = 6.0;
   public static final int[] FRAPPES = {16, 27, 38};

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = level(p);
      Vec3 o = p.position();
      for (int f : FRAPPES) {
         acte(p, lvl, f, () -> {
            for (LivingEntity e : Repere.autour(p, lvl, o, RAYON)) {
               if (!(Serviteurs.estServiteur(e) && p.getUUID().equals(Serviteurs.maitre(e)))) {
                  damage(p, e, 4.0F);
                  e.addEffect(eff(MobEffects.WITHER, 60, 0));
                  e.push(0.0, 0.25, 0.0);
               }
            }

            boom(lvl, o, SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.4F);
            boom(lvl, o, SoundEvents.SKELETON_HURT, 0.5F);
         });
      }

      sound(p, SoundEvents.EVOKER_CAST_SPELL, 0.5F);
      return true;
   }
}
