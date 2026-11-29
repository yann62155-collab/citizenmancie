package fr.citizen.mancie.spell;

import fr.citizen.mancie.CitizenMancie;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Lien avec Citizen Factions (citizenfactions), sans dépendance de compilation : lecture par réflexion.
 * Un joueur a droit à une mancie primordiale s'il est dans la faction de cette mancie
 * et que son grade a la permission MONTER_PRIMORDIAL (le Primodiau par défaut).
 */
public final class FactionBridge {
    private static boolean warned = false;

    private FactionBridge() {}

    /** Résultat lisible pour les commandes et les messages. */
    public enum Status { OK, NO_MOD, WRONG_FACTION, NOT_PRIMODIAU }

    public static Status check(ServerPlayer p, Mancie m) {
        if (!m.primordial()) return Status.OK;
        try {
            Class<?> rtCls = Class.forName("fr.citizen.factions.platform.FactionRuntime");
            Object rt = rtCls.getMethod("current").invoke(null);
            if (rt == null) return Status.NO_MOD;
            Object service = rtCls.getMethod("service").invoke(rt);
            UUID id = p.getUUID();

            Object faction = service.getClass().getMethod("factionOf", UUID.class).invoke(service, id);
            if (faction == null) return Status.WRONG_FACTION;
            String fid = (String) faction.getClass().getMethod("id").invoke(faction);
            if (!m.faction().equalsIgnoreCase(fid)) return Status.WRONG_FACTION;

            Class<?> permCls = Class.forName("fr.citizen.factions.core.FactionPermission");
            Object perm = null;
            for (Object c : permCls.getEnumConstants()) {
                if (((Enum<?>) c).name().equals("MONTER_PRIMORDIAL")) perm = c;
            }
            if (perm == null) return Status.NO_MOD;
            Method has = service.getClass().getMethod("has", UUID.class, permCls);
            return Boolean.TRUE.equals(has.invoke(service, id, perm)) ? Status.OK : Status.NOT_PRIMODIAU;
        } catch (ClassNotFoundException e) {
            return Status.NO_MOD;
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) {
                warned = true;
                CitizenMancie.LOGGER.warn("[Citizen Mancie] Lecture de Citizen Factions impossible : {}", e.toString());
            }
            return Status.NO_MOD;
        }
    }

    public static String message(Status s, Mancie m) {
        String faction = m == Mancie.DRAGON_BLANC ? "Dragonnier" : "Chasseur de dragon";
        return switch (s) {
            case OK -> "";
            case NO_MOD -> "Citizen Factions n'est pas installé ou pas prêt : mancie primordiale indisponible.";
            case WRONG_FACTION -> "Réservé à la faction " + faction + ".";
            case NOT_PRIMODIAU -> "Réservé au Primodiau des " + faction + "s.";
        };
    }
}
