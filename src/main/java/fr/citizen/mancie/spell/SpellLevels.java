package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class SpellLevels {
   public static final int MAX_LEVEL = 10;
   public static final double BONUS_PER_LEVEL = 0.1;
   /** Un lancer réussi vaut un point, qu'il touche une seule cible ou toute une foule. */
   public static final int XP_PER_CAST = 1;

   private SpellLevels() {
   }

   public static int xpNeeded(int level) {
      return 10 * level;
   }

   public static float power(int level) {
      return (float)(1.0 + 0.1 * (Math.max(1, level) - 1));
   }

   public static float power(ServerPlayer p, Spell s) {
      return power(((MancieData)p.getData(ModAttachments.DATA)).level(s));
   }

   public static int bonusPercent(int level) {
      return (int)Math.round(10.0 * (Math.max(1, level) - 1));
   }

   public static void train(ServerPlayer p, Spell s, boolean useful) {
      if (useful) {
         MancieData d = (MancieData)p.getData(ModAttachments.DATA);
         if (d.has(s)) {
            int level = d.level(s);
            if (level < 10) {
               int xp = d.xpOf(s) + XP_PER_CAST;

               boolean up;
               for (up = false; level < 10 && xp >= xpNeeded(level); up = true) {
                  xp -= xpNeeded(level);
                  level++;
               }

               if (level >= 10) {
                  xp = 0;
               }

               p.setData(ModAttachments.DATA, d.withProgress(s, level, xp));
               if (up) {
                  announce(p, s, level);
               }

               ModNetwork.syncSpells(p);
            }
         }
      }
   }

   public static void set(ServerPlayer p, Spell s, int level) {
      MancieData d = (MancieData)p.getData(ModAttachments.DATA);
      int lv = Math.max(1, Math.min(10, level));
      p.setData(ModAttachments.DATA, d.withProgress(s, lv, 0));
      ModNetwork.syncSpells(p);
   }

   private static void announce(ServerPlayer p, Spell s, int level) {
      p.sendSystemMessage(
         Component.literal(
               "✦ " + s.displayName() + " passe au niveau " + level + (level >= 10 ? " (maximum)" : "") + " : +" + bonusPercent(level) + " % de puissance"
            )
            .withColor(s.mancie().rgb())
      );
      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, 1.6F);
      p.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
   }
}
