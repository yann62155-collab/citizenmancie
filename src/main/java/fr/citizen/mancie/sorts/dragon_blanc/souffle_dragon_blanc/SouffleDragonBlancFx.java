package fr.citizen.mancie.sorts.dragon_blanc.souffle_dragon_blanc;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.SouffleDragonFx;

/** Le dessin, commun aux deux dragons, est dans {@link SouffleDragonFx}. */
@Animation("souffle_dragon_blanc")
public final class SouffleDragonBlancFx extends SouffleDragonFx {
   public SouffleDragonBlancFx(SpellVisualPayload p) {
      super(p, true);
   }
}
