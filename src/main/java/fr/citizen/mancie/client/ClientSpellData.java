package fr.citizen.mancie.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Copie côté client des sorts connus (aucune classe client Minecraft ici). */
public final class ClientSpellData {
    private static volatile List<String> spells = List.of();
    private static final Map<String, Long> COOLDOWN_END_MS = new HashMap<>();

    private static volatile float mana = 0;
    private static volatile float maxMana = 0;

    private ClientSpellData() {}

    public static void setMana(float m, float max) {
        mana = m;
        maxMana = max;
    }

    public static float mana() { return mana; }
    public static float maxMana() { return maxMana; }

    private static volatile Map<String, int[]> progress = Map.of();

    public static void setSpells(List<String> list, List<Integer> levels, List<Integer> xp) {
        spells = List.copyOf(list);
        Map<String, int[]> m = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            int lv = i < levels.size() ? levels.get(i) : 1;
            int x = i < xp.size() ? xp.get(i) : 0;
            m.put(list.get(i), new int[]{lv, x});
        }
        progress = m;
    }

    public static int level(String spell) {
        int[] v = progress.get(spell);
        return v == null ? 1 : v[0];
    }

    public static int xp(String spell) {
        int[] v = progress.get(spell);
        return v == null ? 0 : v[1];
    }

    public static List<String> spells() {
        return spells;
    }

    public static synchronized void setCooldown(String spell, int ticks) {
        COOLDOWN_END_MS.put(spell, System.currentTimeMillis() + ticks * 50L);
    }

    /** Secondes restantes avant de pouvoir relancer (0 = prêt). */
    public static synchronized int remainingSeconds(String spell) {
        Long end = COOLDOWN_END_MS.get(spell);
        if (end == null) return 0;
        long left = end - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.ceil(left / 1000.0);
    }

    public static synchronized void reset() {
        spells = List.of();
        mana = 0;
        maxMana = 0;
        COOLDOWN_END_MS.clear();
    }
}
