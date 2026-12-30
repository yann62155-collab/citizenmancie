package fr.citizen.mancie.spell;

import fr.citizen.mancie.CitizenMancie;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class FactionBridge {
   private static boolean warned = false;

   private FactionBridge() {
   }

   public static FactionBridge.Status check(ServerPlayer p, Mancie m) {
      if (!m.primordial()) {
         return FactionBridge.Status.OK;
      }

      try {
         Class<?> rtCls = Class.forName("fr.citizen.factions.platform.FactionRuntime");
         Object rt = rtCls.getMethod("current").invoke(null);
         if (rt == null) {
            return FactionBridge.Status.NO_MOD;
         }

         Object service = rtCls.getMethod("service").invoke(rt);
         UUID id = p.getUUID();
         Object faction = service.getClass().getMethod("factionOf", UUID.class).invoke(service, id);
         if (faction == null) {
            return FactionBridge.Status.WRONG_FACTION;
         }

         String fid = (String)faction.getClass().getMethod("id").invoke(faction);
         if (!m.faction().equalsIgnoreCase(fid)) {
            return FactionBridge.Status.WRONG_FACTION;
         }

         Class<?> permCls = Class.forName("fr.citizen.factions.core.FactionPermission");
         Object perm = null;

         for (Object c : permCls.getEnumConstants()) {
            if (((Enum)c).name().equals("MONTER_PRIMORDIAL")) {
               perm = c;
            }
         }

         if (perm == null) {
            return FactionBridge.Status.NO_MOD;
         }

         Method has = service.getClass().getMethod("has", UUID.class, permCls);
         return Boolean.TRUE.equals(has.invoke(service, id, perm)) ? FactionBridge.Status.OK : FactionBridge.Status.NOT_PRIMODIAU;
      } catch (ClassNotFoundException e) {
         return FactionBridge.Status.NO_MOD;
      } catch (ReflectiveOperationException | RuntimeException e) {
         if (!warned) {
            warned = true;
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Lecture de Citizen Factions impossible : {}", e.toString());
         }

         return FactionBridge.Status.NO_MOD;
      }
   }

   /**
    * Mancie primordiale (Dragon Blanc ou Noir) de celui qui porte cet identifiant (compte ou personnage rangé de Citizen
    * Personnage), s'il est Primodiau de sa faction ; sinon null.
    */
   public static Mancie primordiale(UUID cle) {
      try {
         Class<?> rtCls = Class.forName("fr.citizen.factions.platform.FactionRuntime");
         Object rt = rtCls.getMethod("current").invoke(null);
         if (rt == null) {
            return null;
         }

         Object service = rtCls.getMethod("service").invoke(rt);
         Object faction = service.getClass().getMethod("factionOf", UUID.class).invoke(service, cle);
         if (faction == null) {
            return null;
         }

         String fid = (String)faction.getClass().getMethod("id").invoke(faction);
         Class<?> permCls = Class.forName("fr.citizen.factions.core.FactionPermission");
         Object perm = null;
         for (Object c : permCls.getEnumConstants()) {
            if (((Enum<?>)c).name().equals("MONTER_PRIMORDIAL")) {
               perm = c;
            }
         }

         if (perm == null || !Boolean.TRUE.equals(service.getClass().getMethod("has", UUID.class, permCls).invoke(service, cle, perm))) {
            return null;
         }

         for (Mancie m : Mancie.values()) {
            if (m.primordial() && m.faction().equalsIgnoreCase(fid)) {
               return m;
            }
         }

         return null;
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   /** Identifiant de la faction du joueur (Citizen Factions), ou null s'il n'en a pas ou si le mod manque. */
   public static String factionId(UUID joueur) {
      try {
         Class<?> rtCls = Class.forName("fr.citizen.factions.platform.FactionRuntime");
         Object rt = rtCls.getMethod("current").invoke(null);
         if (rt == null) {
            return null;
         }

         Object service = rtCls.getMethod("service").invoke(rt);
         Object faction = service.getClass().getMethod("factionOf", UUID.class).invoke(service, joueur);
         return faction == null ? null : (String)faction.getClass().getMethod("id").invoke(faction);
      } catch (ClassNotFoundException e) {
         return null;
      } catch (ReflectiveOperationException | RuntimeException e) {
         if (!warned) {
            warned = true;
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Lecture de Citizen Factions impossible : {}", e.toString());
         }

         return null;
      }
   }

   public static String message(FactionBridge.Status s, Mancie m) {
      String faction = m == Mancie.DRAGON_BLANC ? "Dragonnier" : "Chasseur de dragon";

      return switch (s) {
         case OK -> "";
         case NO_MOD -> "Citizen Factions n'est pas installé ou pas prêt : mancie primordiale indisponible.";
         case WRONG_FACTION -> "Réservé à la faction " + faction + ".";
         case NOT_PRIMODIAU -> "Réservé au Primodiau des " + faction + "s.";
      };
   }

   public enum Status {
      OK,
      NO_MOD,
      WRONG_FACTION,
      NOT_PRIMODIAU;
   }
}
