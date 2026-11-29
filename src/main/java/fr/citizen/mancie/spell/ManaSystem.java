package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mana des manciens.
 * - Chaque sort coûte du mana ; le mana se recharge chaque seconde.
 * - Le mana MAXIMUM s'améliore avec le temps : en restant connecté et en lançant des sorts.
 * - Limite : 150 pour un mancien, 500 pour un primordial (Primodiau qui possède une mancie primordiale).
 * - Si un primordial perd son grade, sa progression est gardée mais son maximum retombe à 150.
 */
public final class ManaSystem {
    public static final double BASE = 50;
    public static final double BASE_PRIMORDIAL = 100;
    public static final double LIMIT = 150;
    public static final double LIMIT_PRIMORDIAL = 500;

    /** Gain de mana max par seconde connecté : 1 point toutes les 5 minutes (x3 pour un primordial). */
    private static final double GROWTH_PER_SECOND = 1.0 / 300.0;
    /** Gain de mana max par sort lancé (x3 pour un primordial). */
    private static final double GROWTH_PER_CAST = 0.5;

    private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();

    private ManaSystem() {}

    /** Le joueur a droit à la limite primordiale : il connaît une mancie primordiale et en a (encore) le grade. */
    public static boolean primordial(ServerPlayer p, MancieData d) {
        for (Spell s : d.known()) {
            if (s.mancie().primordial() && FactionBridge.check(p, s.mancie()) == FactionBridge.Status.OK) return true;
        }
        return false;
    }

    public static double limit(boolean primordial) {
        return primordial ? LIMIT_PRIMORDIAL : LIMIT;
    }

    /** Mana max acquis (sans limite), avec le plancher de base. */
    private static double stored(MancieData d, boolean primordial) {
        return Math.max(d.maxMana(), primordial ? BASE_PRIMORDIAL : BASE);
    }

    /** Mana maximum réellement utilisable. */
    public static double max(ServerPlayer p, MancieData d) {
        boolean prim = primordial(p, d);
        return Math.min(stored(d, prim), limit(prim));
    }

    /** Appelé une fois par seconde pour chaque joueur. */
    public static void tickSecond(ServerPlayer p) {
        MancieData d = p.getData(ModAttachments.DATA);
        if (d.spells().isEmpty()) return;
        boolean prim = primordial(p, d);
        double limit = limit(prim);
        double stored = stored(d, prim);
        if (stored < limit) stored = Math.min(limit, stored + GROWTH_PER_SECOND * (prim ? 3 : 1));
        double max = Math.min(stored, limit);
        double regen = 1 + max / 100.0; // 1,5/s à 50, 2,5/s à 150, 6/s à 500
        double mana = Math.min(max, d.mana() + regen);
        p.setData(ModAttachments.DATA, d.withMana(mana, stored));
        sync(p, false);
    }

    /** Retire le coût du sort s'il y a assez de mana. Les joueurs en créatif ne paient pas. */
    public static boolean canPay(ServerPlayer p, Spell s) {
        if (p.isCreative() || s.manaCost() <= 0) return true;
        return p.getData(ModAttachments.DATA).mana() >= s.manaCost();
    }

    public static void pay(ServerPlayer p, Spell s) {
        MancieData d = p.getData(ModAttachments.DATA);
        boolean prim = primordial(p, d);
        double stored = stored(d, prim);
        double limit = limit(prim);
        if (stored < limit) stored = Math.min(limit, stored + GROWTH_PER_CAST * (prim ? 3 : 1));
        double mana = p.isCreative() ? d.mana() : Math.max(0, d.mana() - s.manaCost());
        p.setData(ModAttachments.DATA, d.withMana(mana, stored));
        sync(p, true);
    }

    /** Commande staff : fixe le mana max acquis (et remplit la réserve). */
    public static double setMax(ServerPlayer p, double value) {
        MancieData d = p.getData(ModAttachments.DATA);
        double v = Math.max(0, Math.min(LIMIT_PRIMORDIAL, value));
        boolean prim = primordial(p, d);
        double max = Math.min(Math.max(v, prim ? BASE_PRIMORDIAL : BASE), limit(prim));
        p.setData(ModAttachments.DATA, d.withMana(max, v));
        sync(p, true);
        return max;
    }

    /** Envoie le mana au client (seulement s'il a changé, sauf si force). */
    public static void sync(ServerPlayer p, boolean force) {
        MancieData d = p.getData(ModAttachments.DATA);
        double max = d.spells().isEmpty() ? 0 : max(p, d);
        int key = ((int) Math.floor(d.mana())) * 1000 + (int) Math.floor(max);
        Integer last = LAST_SENT.get(p.getUUID());
        if (!force && last != null && last == key) return;
        LAST_SENT.put(p.getUUID(), key);
        ModNetwork.sendMana(p, (float) Math.min(d.mana(), max), (float) max);
    }

    public static void clear(UUID id) {
        LAST_SENT.remove(id);
    }
}
