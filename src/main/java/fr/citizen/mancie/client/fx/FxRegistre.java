package fr.citizen.mancie.client.fx;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.Decouverte;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

/** Toutes les animations : chaque classe portant {@link Animation} est trouvée toute seule. Uniquement chez le joueur. */
public final class FxRegistre {
   private static Map<String, Constructor<?>> toutes;

   private FxRegistre() {
   }

   /** Animation du sort, ou null si elle est inconnue (sort sans animation, ou serveur plus récent que le client). */
   public static Fx creer(SpellVisualPayload p) {
      if (toutes == null) {
         toutes = lire();
      }

      Constructor<?> c = toutes.get(p.spellId());
      if (c == null) {
         return null;
      }

      try {
         return (Fx)c.newInstance(p);
      } catch (InvocationTargetException e) {
         throw new IllegalStateException("Animation « " + p.spellId() + " » impossible à créer", e.getCause());
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException("Animation « " + p.spellId() + " » impossible à créer", e);
      }
   }

   /** Une animation mal déclarée est signalée puis ignorée : le sort marche, sans image. */
   private static Map<String, Constructor<?>> lire() {
      Map<String, Constructor<?>> m = new HashMap<>();
      for (String nom : Decouverte.classes(Animation.class)) {
         try {
            Class<? extends Fx> c = Class.forName(nom).asSubclass(Fx.class);
            Constructor<?> k = c.getConstructor(SpellVisualPayload.class);
            for (String id : c.getAnnotation(Animation.class).value()) {
               Constructor<?> autre = m.put(id, k);
               if (autre != null) {
                  CitizenMancie.LOGGER.error("[Citizen Mancie] Deux animations pour « {} » : {} et {}", id, autre.getDeclaringClass().getName(), nom);
               }
            }
         } catch (ReflectiveOperationException | ClassCastException e) {
            CitizenMancie.LOGGER.error("[Citizen Mancie] L'animation {} doit être publique, étendre Fx et avoir un constructeur public (SpellVisualPayload)", nom, e);
         }
      }

      return m;
   }
}
