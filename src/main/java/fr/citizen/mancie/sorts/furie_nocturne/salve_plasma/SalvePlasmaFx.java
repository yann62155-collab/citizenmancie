package fr.citizen.mancie.sorts.furie_nocturne.salve_plasma;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;

/** Cercle de la salve ; chaque boule arrive ensuite avec sa propre visée. */
@Animation("salve_plasma")
public final class SalvePlasmaFx extends Fx {
   public SalvePlasmaFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      return this.age < 28;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Cercles.lune(p, this.sol(), t, 0.75 * enveloppe(t, 2.0, 18.0, 28.0));
   }
}
