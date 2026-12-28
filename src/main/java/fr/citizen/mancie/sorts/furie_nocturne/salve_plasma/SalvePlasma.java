package fr.citizen.mancie.sorts.furie_nocturne.salve_plasma;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Plasma;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellLevels;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** Trois boules de plasma, chacune tirée là où le lanceur regarde à ce moment-là. */
@Sort(
   actif = true,
   id = "salve_plasma",
   mancie = Mancie.FURIE_NOCTURNE,
   ordre = 3,
   nom = "Salve de plasma",
   description = "Trois tirs de plasma d'affilée sur la zone visée : {4} dégâts chacun à 3 blocs.",
   recharge = 30,
   mana = 60
)
public final class SalvePlasma extends Spell {
   private static final int BOULES = 3;
   /** Ticks entre deux boules. */
   private static final int ECART = 6;
   private final Map<UUID, Salve> salves = new HashMap<>();

   @Override
   protected boolean lancer(ServerPlayer p) {
      this.salves.put(p.getUUID(), new Salve(power(), p.getServer().getTickCount()));
      return true;
   }

   @Override
   protected void tick(ServerPlayer p) {
      Salve s = this.salves.get(p.getUUID());
      int now = p.getServer().getTickCount();
      if (s == null || now < s.prochaine) {
         return;
      }

      if (!p.isAlive()) {
         this.salves.remove(p.getUUID());
         return;
      }

      boolean touche = aTouche(() -> avecPuissance(s.puissance, () -> this.tirer(p, s.tirees)));
      // Un seul point d'expérience pour les trois boules.
      if (touche && !s.comptee) {
         s.comptee = true;
         SpellLevels.train(p, this, true);
      }

      s.prochaine = now + ECART;
      if (++s.tirees == BOULES) {
         this.salves.remove(p.getUUID());
      }
   }

   private void tirer(ServerPlayer p, int n) {
      Hit hit = raycast(p, 32.0);
      Plasma.impact(p, hit, 4.0F, 4.0F, 3.0);
      show(p, this, "bille_plasma_" + (n + 1), p.position().add(0.0, 0.15, 0.0), hit.end());
      sound(p, SoundEvents.ENDER_DRAGON_SHOOT, 1.8F - (BOULES - n) * 0.1F);
   }

   @Override
   protected void oublier(UUID id) {
      this.salves.remove(id);
   }

   private static final class Salve {
      final float puissance;
      int prochaine;
      int tirees;
      boolean comptee;

      Salve(float puissance, int prochaine) {
         this.puissance = puissance;
         this.prochaine = prochaine;
      }
   }
}
