package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Recharges des sorts, gardées avec le joueur : ni la déconnexion, ni la mort, ni un redémarrage ne les effacent.
 * On note l'heure de fin ; le temps passé hors ligne compte donc normalement.
 */
final class Cooldowns {
   private static final String KEY = "citizenmancie_recharges";
   private static final long TICK_MS = 50L;

   private Cooldowns() {
   }

   static void start(ServerPlayer p, Spell s, int ticks) {
      CompoundTag root = p.getPersistentData();
      CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
      CompoundTag ends = kept.getCompound(KEY);
      ends.putLong(s.id(), System.currentTimeMillis() + ticks * TICK_MS);
      kept.put(KEY, ends);
      root.put(Player.PERSISTED_NBT_TAG, kept);
      ModNetwork.sendCooldown(p, s, ticks);
   }

   /** Ticks restants, jamais plus que la recharge du sort même si l'horloge de la machine a changé. */
   static int left(ServerPlayer p, Spell s) {
      long end = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getLong(s.id());
      long ms = end - System.currentTimeMillis();
      return ms <= 0L ? 0 : (int)Math.min(s.cooldownTicks(), (ms + TICK_MS - 1L) / TICK_MS);
   }

   /** À la connexion, la roulette doit réafficher les recharges en cours. */
   static void sync(ServerPlayer p) {
      for (Spell s : Spell.values()) {
         int ticks = left(p, s);
         if (ticks > 0) {
            ModNetwork.sendCooldown(p, s, ticks);
         }
      }
   }
}
