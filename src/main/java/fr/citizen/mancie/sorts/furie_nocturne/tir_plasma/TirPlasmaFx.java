package fr.citizen.mancie.sorts.furie_nocturne.tir_plasma;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.PlasmaFx;

/** Une grosse boule de plasma, tout droit. Le dessin est dans {@link PlasmaFx}. */
@Animation("tir_plasma")
public final class TirPlasmaFx extends PlasmaFx {
   public TirPlasmaFx(SpellVisualPayload p) {
      super(p, 1.0, 0, true);
   }
}
