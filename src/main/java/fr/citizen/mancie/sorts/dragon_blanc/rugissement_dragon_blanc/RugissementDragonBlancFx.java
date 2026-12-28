package fr.citizen.mancie.sorts.dragon_blanc.rugissement_dragon_blanc;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.RugissementDragonFx;

/** Le dessin, commun aux deux dragons, est dans {@link RugissementDragonFx}. */
@Animation("rugissement_dragon_blanc")
public final class RugissementDragonBlancFx extends RugissementDragonFx {
   public RugissementDragonBlancFx(SpellVisualPayload p) {
      super(p, true);
   }
}
