package fr.citizen.mancie.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record MancieData(List<String> spells, double mana, double maxMana, Map<String, Integer> levels, Map<String, Integer> xp) {
   public static final MancieData EMPTY = new MancieData(List.of(), 50.0, 50.0, Map.of(), Map.of());
   public static final Codec<MancieData> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.listOf().fieldOf("spells").forGetter(MancieData::spells),
            Codec.DOUBLE.optionalFieldOf("mana", 50.0).forGetter(MancieData::mana),
            Codec.DOUBLE.optionalFieldOf("maxMana", 50.0).forGetter(MancieData::maxMana),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(MancieData::levels),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("xp", Map.of()).forGetter(MancieData::xp)
         )
         .apply(i, MancieData::new)
   );

   /** Anciens identifiants de sorts et celui qui les remplace : les joueurs gardent leurs sorts, leur niveau et leur progression. */
   public static final Map<String, String> REMPLACES = Map.of("lune_de_sang", "eclipse_de_sang");

   public MancieData {
      spells = spells == null ? List.of() : spells;
      levels = levels == null ? Map.of() : levels;
      xp = xp == null ? Map.of() : xp;
      boolean ancien = false;
      for (String id : spells) ancien |= REMPLACES.containsKey(id);
      for (String id : levels.keySet()) ancien |= REMPLACES.containsKey(id);
      for (String id : xp.keySet()) ancien |= REMPLACES.containsKey(id);
      if (ancien) {
         List<String> l = new ArrayList<>();
         for (String id : spells) {
            String n = actuel(id);
            if (!l.contains(n)) l.add(n);
         }
         Map<String, Integer> lv = new HashMap<>();
         Map<String, Integer> x = new HashMap<>();
         levels.forEach((id, v) -> lv.merge(actuel(id), v, Math::max));
         xp.forEach((id, v) -> x.merge(actuel(id), v, Math::max));
         spells = List.copyOf(l);
         levels = Map.copyOf(lv);
         xp = Map.copyOf(x);
      }
   }

   public static String actuel(String id) {
      return id == null ? null : REMPLACES.getOrDefault(id, id);
   }

   public boolean has(Spell s) {
      return this.spells.contains(s.id());
   }

   public MancieData with(Spell s) {
      if (this.has(s)) {
         return this;
      }

      List<String> l = new ArrayList<>(this.spells);
      l.add(s.id());
      return new MancieData(List.copyOf(l), this.mana, this.maxMana, this.levels, this.xp);
   }

   public MancieData without(Spell s) {
      List<String> l = new ArrayList<>(this.spells);
      l.remove(s.id());
      Map<String, Integer> lv = new HashMap<>(this.levels);
      Map<String, Integer> x = new HashMap<>(this.xp);
      lv.remove(s.id());
      x.remove(s.id());
      return new MancieData(List.copyOf(l), this.mana, this.maxMana, Map.copyOf(lv), Map.copyOf(x));
   }

   public MancieData withMana(double newMana, double newMax) {
      return new MancieData(this.spells, newMana, newMax, this.levels, this.xp);
   }

   public int level(Spell s) {
      return Math.max(1, Math.min(10, this.levels.getOrDefault(s.id(), 1)));
   }

   public int xpOf(Spell s) {
      return Math.max(0, this.xp.getOrDefault(s.id(), 0));
   }

   public MancieData withProgress(Spell s, int level, int spellXp) {
      Map<String, Integer> lv = new HashMap<>(this.levels);
      Map<String, Integer> x = new HashMap<>(this.xp);
      lv.put(s.id(), level);
      x.put(s.id(), spellXp);
      return new MancieData(this.spells, this.mana, this.maxMana, Map.copyOf(lv), Map.copyOf(x));
   }

   public List<Spell> known() {
      List<Spell> l = new ArrayList<>();

      for (String id : this.spells) {
         Spell s = Spell.byId(id);
         if (s != null) {
            l.add(s);
         }
      }

      return l;
   }
}
