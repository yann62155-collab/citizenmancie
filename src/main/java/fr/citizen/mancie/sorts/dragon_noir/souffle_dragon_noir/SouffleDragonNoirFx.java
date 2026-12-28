package fr.citizen.mancie.sorts.dragon_noir.souffle_dragon_noir;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.SouffleDragonFx;

/** Le dessin, commun aux deux dragons, est dans {@link SouffleDragonFx}. */
@Animation("souffle_dragon_noir")
public final class SouffleDragonNoirFx extends SouffleDragonFx {
   public SouffleDragonNoirFx(SpellVisualPayload p) {
      super(p, false);
   }
}
