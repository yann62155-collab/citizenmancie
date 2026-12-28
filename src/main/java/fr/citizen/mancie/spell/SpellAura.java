package fr.citizen.mancie.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Garde l'animation autour du joueur tant que son sort le protège. Le serveur envoie un rappel régulier aux joueurs
 * proches : ceux qui arrivent en cours de route la voient, et elle s'arrête d'elle-même quand les rappels cessent.
 */
final class SpellAura {
   /** Préfixe de l'animation prolongée, après l'animation de lancement. */
   private static final String PREFIX = "aura_";
   private static final int PULSE = 10;
   /** Gardé à la déconnexion, comme l'effet lui-même ; perdu à la mort, comme lui aussi. */
   private static final String KEY = "citizenmancie_auras";

   private SpellAura() {
   }

   static void start(ServerPlayer p, Spell s, int ticks) {
      CompoundTag auras = p.getPersistentData().getCompound(KEY);
      auras.putInt(s.id(), ticks);
      p.getPersistentData().put(KEY, auras);
   }

   static void tick(ServerPlayer p) {
      if (p.tickCount % PULSE != 0 || !p.getPersistentData().contains(KEY)) {
         return;
      }

      CompoundTag auras = p.getPersistentData().getCompound(KEY);
      for (Spell s : Sorts.parId().values()) {
         if (s.aura() != null && auras.contains(s.id())) {
            int left = auras.getInt(s.id()) - PULSE;
            if (left <= 0 || !p.isAlive() || !p.hasEffect(s.aura())) {
               auras.remove(s.id());
            } else {
               auras.putInt(s.id(), left);
               if (!p.isInvisible() && !p.isSpectator()) {
                  Magie.showAura(p, s, PREFIX + s.id());
               }
            }
         }
      }

      if (auras.isEmpty()) {
         p.getPersistentData().remove(KEY);
      }
   }
}
