package fr.citizen.mancie.sorts.dragon_blanc.ailes_dragon_blanc;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.AilesDragonFx;

/** Les quatre moments des ailes. Le dessin, commun aux deux dragons, est dans {@link AilesDragonFx}. */
public final class AilesDragonBlancFx {
   private AilesDragonBlancFx() {
   }

   @Animation("cocon_dragon_blanc")
   public static final class Cocon extends AilesDragonFx.Cocon {
      public Cocon(SpellVisualPayload p) {
         super(p, true);
      }
   }

   @Animation("ouverture_dragon_blanc")
   public static final class Ouverture extends AilesDragonFx.Ouverture {
      public Ouverture(SpellVisualPayload p) {
         super(p, true);
      }
   }

   @Animation("ailes_dragon_blanc")
   public static final class Envol extends AilesDragonFx.Envol {
      public Envol(SpellVisualPayload p) {
         super(p, true);
      }
   }

   @Animation("onde_dragon_blanc")
   public static final class Choc extends AilesDragonFx.Choc {
      public Choc(SpellVisualPayload p) {
         super(p, true);
      }
   }
}
