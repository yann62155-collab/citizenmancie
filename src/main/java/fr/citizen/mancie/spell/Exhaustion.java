package fr.citizen.mancie.spell;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Épuisement : vider son mana affaiblit le corps jusqu'à ce que la réserve soit de nouveau pleine.
 * L'état est gardé dans la partie des données du joueur qui survit à la mort et à la déconnexion.
 */
public final class Exhaustion {
   /** Sous cette valeur, la barre affiche 0. */
   private static final double EMPTY = 1.0;
   private static final int SLOWNESS_LEVEL = 1;
   private static final int FATIGUE_LEVEL = 0;
   /** Un peu plus que l'intervalle d'une seconde entre deux rappels : boire du lait ne sert à rien. */
   private static final int EFFECT_TICKS = 50;
   private static final String KEY = "citizenmancie_epuise";

   private Exhaustion() {
   }

   public static boolean active(ServerPlayer p) {
      return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
   }

   static void check(ServerPlayer p, double mana) {
      if (mana < EMPTY && !p.isCreative() && !p.isSpectator() && !active(p)) {
         set(p, true);
         weaken(p);
         p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 0.6F);
         say(p, "Ton mana est à sec : ton corps cède, tu es épuisé.", 0xB0141E);
      }
   }

   static void end(ServerPlayer p) {
      if (active(p)) {
         set(p, false);
         say(p, "Ton mana est revenu : tu retrouves tes forces.", 0x7FD6A0);
      }
   }

   static void tickSecond(ServerPlayer p) {
      if (active(p) && p.isAlive() && !p.isCreative() && !p.isSpectator()) {
         weaken(p);
      }
   }

   private static void weaken(ServerPlayer p) {
      add(p, MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_LEVEL);
      add(p, MobEffects.DIG_SLOWDOWN, FATIGUE_LEVEL);
   }

   private static void add(ServerPlayer p, Holder<MobEffect> effect, int level) {
      p.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, level, false, false, true));
   }

   private static void set(ServerPlayer p, boolean on) {
      CompoundTag root = p.getPersistentData();
      CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
      if (on) {
         kept.putBoolean(KEY, true);
      } else {
         kept.remove(KEY);
      }

      root.put(Player.PERSISTED_NBT_TAG, kept);
   }

   private static void say(ServerPlayer p, String text, int rgb) {
      p.displayClientMessage(Component.literal(text).withColor(rgb), true);
   }
}
