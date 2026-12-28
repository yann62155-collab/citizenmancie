package fr.citizen.mancie.sorts.furie_nocturne.salve_plasma;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.PlasmaFx;

/** Les trois petites boules : à gauche, tout droit, à droite. Le dessin est dans {@link PlasmaFx}. */
@Animation({"bille_plasma_1", "bille_plasma_2", "bille_plasma_3"})
public final class BillePlasmaFx extends PlasmaFx {
   public BillePlasmaFx(SpellVisualPayload p) {
      super(p, 0.65, p.spellId().endsWith("1") ? -1 : p.spellId().endsWith("2") ? 0 : 1, false);
   }
}
