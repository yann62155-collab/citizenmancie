package fr.citizen.mancie.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Données de mancie d'un joueur (sauvegardées, conservées à la mort) :
 * sorts appris, mana, niveau et expérience de chaque sort.
 */
public record MancieData(List<String> spells, double mana, double maxMana,
                         Map<String, Integer> levels, Map<String, Integer> xp) {
    public static final MancieData EMPTY = new MancieData(List.of(), ManaSystem.BASE, ManaSystem.BASE, Map.of(), Map.of());

    public static final Codec<MancieData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("spells").forGetter(MancieData::spells),
            Codec.DOUBLE.optionalFieldOf("mana", ManaSystem.BASE).forGetter(MancieData::mana),
            Codec.DOUBLE.optionalFieldOf("maxMana", ManaSystem.BASE).forGetter(MancieData::maxMana),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(MancieData::levels),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("xp", Map.of()).forGetter(MancieData::xp)
    ).apply(i, MancieData::new));

    public boolean has(Spell s) {
        return spells.contains(s.id());
    }

    public MancieData with(Spell s) {
        if (has(s)) return this;
        List<String> l = new ArrayList<>(spells);
        l.add(s.id());
        return new MancieData(List.copyOf(l), mana, maxMana, levels, xp);
    }

    /** Retirer un sort efface aussi son niveau. */
    public MancieData without(Spell s) {
        List<String> l = new ArrayList<>(spells);
        l.remove(s.id());
        Map<String, Integer> lv = new HashMap<>(levels);
        Map<String, Integer> x = new HashMap<>(xp);
        lv.remove(s.id());
        x.remove(s.id());
        return new MancieData(List.copyOf(l), mana, maxMana, Map.copyOf(lv), Map.copyOf(x));
    }

    public MancieData withMana(double newMana, double newMax) {
        return new MancieData(spells, newMana, newMax, levels, xp);
    }

    public int level(Spell s) {
        return Math.max(1, Math.min(SpellLevels.MAX_LEVEL, levels.getOrDefault(s.id(), 1)));
    }

    public int xpOf(Spell s) {
        return Math.max(0, xp.getOrDefault(s.id(), 0));
    }

    public MancieData withProgress(Spell s, int level, int spellXp) {
        Map<String, Integer> lv = new HashMap<>(levels);
        Map<String, Integer> x = new HashMap<>(xp);
        lv.put(s.id(), level);
        x.put(s.id(), spellXp);
        return new MancieData(spells, mana, maxMana, Map.copyOf(lv), Map.copyOf(x));
    }

    /** Sorts valides, dans l'ordre d'apprentissage (ignore d'éventuels anciens ids). */
    public List<Spell> known() {
        List<Spell> l = new ArrayList<>();
        for (String id : spells) {
            Spell s = Spell.byId(id);
            if (s != null) l.add(s);
        }
        return l;
    }
}
