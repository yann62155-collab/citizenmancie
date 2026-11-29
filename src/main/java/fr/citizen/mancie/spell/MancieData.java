package fr.citizen.mancie.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Données de mancie d'un joueur (sauvegardées, conservées à la mort) :
 * sorts appris, mana actuel et mana maximum acquis avec le temps.
 */
public record MancieData(List<String> spells, double mana, double maxMana) {
    public static final MancieData EMPTY = new MancieData(List.of(), ManaSystem.BASE, ManaSystem.BASE);

    public static final Codec<MancieData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("spells").forGetter(MancieData::spells),
            Codec.DOUBLE.optionalFieldOf("mana", ManaSystem.BASE).forGetter(MancieData::mana),
            Codec.DOUBLE.optionalFieldOf("maxMana", ManaSystem.BASE).forGetter(MancieData::maxMana)
    ).apply(i, MancieData::new));

    public boolean has(Spell s) {
        return spells.contains(s.id());
    }

    public MancieData with(Spell s) {
        if (has(s)) return this;
        List<String> l = new ArrayList<>(spells);
        l.add(s.id());
        return new MancieData(List.copyOf(l), mana, maxMana);
    }

    public MancieData without(Spell s) {
        List<String> l = new ArrayList<>(spells);
        l.remove(s.id());
        return new MancieData(List.copyOf(l), mana, maxMana);
    }

    public MancieData withMana(double newMana, double newMax) {
        return new MancieData(spells, newMana, newMax);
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
