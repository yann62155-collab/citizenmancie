package fr.citizen.mancie.spell;

import fr.citizen.mancie.CitizenMancie;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tous les sorts du mod : chaque classe portant {@link Sort} est trouvée et créée une seule fois. */
public final class Sorts {
   private static volatile Map<String, Spell> tous;

   private Sorts() {
   }

   /** À appeler au démarrage : une fiche mal remplie arrête le jeu tout de suite, avec un message clair. */
   public static void charger() {
      CitizenMancie.LOGGER.info("[Citizen Mancie] {} sorts chargés.", parId().size());
   }

   static Map<String, Spell> parId() {
      Map<String, Spell> t = tous;
      if (t == null) {
         synchronized (Sorts.class) {
            t = tous;
            if (t == null) {
               t = lire();
               tous = t;
            }
         }
      }

      return t;
   }

   private static Map<String, Spell> lire() {
      List<Spell> trouves = new ArrayList<>();
      for (String nom : Decouverte.classes(Sort.class)) {
         try {
            trouves.add((Spell)Class.forName(nom).getDeclaredConstructor().newInstance());
         } catch (ReflectiveOperationException | ClassCastException e) {
            throw new IllegalStateException("[Citizen Mancie] Le sort " + nom + " doit étendre Spell et avoir un constructeur public sans paramètre.", e);
         }
      }

      trouves.sort(Comparator.comparing(Spell::mancie).thenComparingInt(Spell::ordre).thenComparing(Spell::id));
      Map<String, Spell> parId = new LinkedHashMap<>();
      for (Spell s : trouves) {
         Spell autre = parId.put(s.id(), s);
         if (autre != null) {
            throw new IllegalStateException("[Citizen Mancie] Deux sorts ont le même id « " + s.id() + " » : " + autre.getClass().getName() + " et " + s.getClass().getName());
         }
      }

      return java.util.Collections.unmodifiableMap(parId);
   }
}
