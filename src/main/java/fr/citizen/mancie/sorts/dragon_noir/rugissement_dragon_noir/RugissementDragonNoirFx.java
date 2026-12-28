package fr.citizen.mancie.sorts.dragon_noir.rugissement_dragon_noir;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.RugissementDragonFx;

/** Le dessin, commun aux deux dragons, est dans {@link RugissementDragonFx}. */
@Animation("rugissement_dragon_noir")
public final class RugissementDragonNoirFx extends RugissementDragonFx {
   public RugissementDragonNoirFx(SpellVisualPayload p) {
      super(p, false);
   }
}
