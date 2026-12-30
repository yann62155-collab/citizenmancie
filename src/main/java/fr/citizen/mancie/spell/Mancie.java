package fr.citizen.mancie.spell;

import java.util.Locale;

public enum Mancie {
   PYROMANCIE("pyromancie", "Pyromancie", "✹", -1547234),
   LUMINOMANCIE("luminomancie", "Luminomancie", "☀", -863126),
   HEMATOMANCIE("hematomancie", "Hématomancie", "❤", -5237730),
   FURIE_NOCTURNE("furynocturne", "Furie Nocturne", "☾", -7713281),
   DRAGON_BLANC("dragonblanc", "Mancie du Dragon Blanc", "❄", -9456385, "dragonnier"),
   DRAGON_NOIR("dragonnoir", "Mancie du Dragon Noir", "⚡", -2087382, "chasseur"),
   ARCANES("arcanes", "Arcanes", "✦", -7720720),
   NECROMANCIE("necromancie", "Nécromancie", "☠", -8593270);

   private final String id;
   private final String displayName;
   private final String symbol;
   private final int color;
   private final String faction;

   Mancie(String id, String displayName, String symbol, int color) {
      this(id, displayName, symbol, color, null);
   }

   Mancie(String id, String displayName, String symbol, int color, String faction) {
      this.id = id;
      this.displayName = displayName;
      this.symbol = symbol;
      this.color = color;
      this.faction = faction;
   }

   public String faction() {
      return this.faction;
   }

   public boolean primordial() {
      return this.faction != null;
   }

   public String id() {
      return this.id;
   }

   public String displayName() {
      return this.displayName;
   }

   public String symbol() {
      return this.symbol;
   }

   public int color() {
      return this.color;
   }

   public int rgb() {
      return this.color & 16777215;
   }

   public static Mancie byId(String id) {
      if (id == null) {
         return null;
      }

      String s = id.toLowerCase(Locale.ROOT).replace("é", "e");

      for (Mancie m : values()) {
         if (m.id.equals(s)) {
            return m;
         }
      }

      return null;
   }
}
