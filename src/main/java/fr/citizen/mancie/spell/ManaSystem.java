package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ModNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class ManaSystem {
   public static final double BASE = 50.0;
   public static final double BASE_PRIMORDIAL = 100.0;
   public static final double LIMIT = 150.0;
   public static final double LIMIT_PRIMORDIAL = 500.0;
   private static final double GROWTH_PER_SECOND = 0.0033333333333333335;
   private static final double GROWTH_PER_CAST = 0.5;
   private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();

   private ManaSystem() {
   }

   public static boolean primordial(ServerPlayer p, MancieData d) {
      for (Spell s : d.known()) {
         if (s.mancie().primordial() && FactionBridge.check(p, s.mancie()) == FactionBridge.Status.OK) {
            return true;
         }
      }

      return false;
   }

   public static double limit(boolean primordial) {
      return primordial ? 500.0 : 150.0;
   }

   private static double stored(MancieData d, boolean primordial) {
      return Math.max(d.maxMana(), primordial ? 100.0 : 50.0);
   }

   public static double max(ServerPlayer p, MancieData d) {
      boolean prim = primordial(p, d);
      return Math.min(stored(d, prim), limit(prim));
   }

   public static void tickSecond(ServerPlayer p) {
      MancieData d = (MancieData)p.getData(ModAttachments.DATA);
      if (d.spells().isEmpty()) {
         return;
      }

      if (!BloodWings.isActive(p)) {
         boolean prim = primordial(p, d);
         double limit = limit(prim);
         double stored = stored(d, prim);
         if (stored < limit) {
            stored = Math.min(limit, stored + 0.0033333333333333335 * (prim ? 3 : 1));
         }

         double max = Math.min(stored, limit);
         double regen = 1.0 + max / 100.0;
         double mana = Math.min(max, d.mana() + regen);
         p.setData(ModAttachments.DATA, d.withMana(mana, stored));
         sync(p, false);
         if (mana >= max) {
            Exhaustion.end(p);
         }
      }

      Exhaustion.tickSecond(p);
   }

   public static boolean canPay(ServerPlayer p, Spell s) {
      return !p.isCreative() && s.manaCost() > 0 ? ((MancieData)p.getData(ModAttachments.DATA)).mana() >= s.manaCost() : true;
   }

   public static void pay(ServerPlayer p, Spell s) {
      MancieData d = (MancieData)p.getData(ModAttachments.DATA);
      boolean prim = primordial(p, d);
      double stored = stored(d, prim);
      double limit = limit(prim);
      if (stored < limit) {
         stored = Math.min(limit, stored + 0.5 * (prim ? 3 : 1));
      }

      double mana = p.isCreative() ? d.mana() : Math.max(0.0, d.mana() - s.manaCost());
      p.setData(ModAttachments.DATA, d.withMana(mana, stored));
      sync(p, true);
      Exhaustion.check(p, mana);
   }

   public static double available(ServerPlayer p) {
      return p.getData(ModAttachments.DATA).mana();
   }

   /** Retire du mana sans compter comme un sort lancé ; renvoie ce qu'il reste. */
   public static double drain(ServerPlayer p, double amount) {
      MancieData d = p.getData(ModAttachments.DATA);
      double mana = Math.max(0.0, d.mana() - amount);
      p.setData(ModAttachments.DATA, d.withMana(mana, d.maxMana()));
      sync(p, false);
      Exhaustion.check(p, mana);
      return mana;
   }

   public static double setMax(ServerPlayer p, double value) {
      MancieData d = (MancieData)p.getData(ModAttachments.DATA);
      double v = Math.max(0.0, Math.min(500.0, value));
      boolean prim = primordial(p, d);
      double max = Math.min(Math.max(v, prim ? 100.0 : 50.0), limit(prim));
      p.setData(ModAttachments.DATA, d.withMana(max, v));
      sync(p, true);
      return max;
   }

   public static void sync(ServerPlayer p, boolean force) {
      MancieData d = (MancieData)p.getData(ModAttachments.DATA);
      double max = d.spells().isEmpty() ? 0.0 : max(p, d);
      int key = (int)Math.floor(d.mana()) * 1000 + (int)Math.floor(max);
      Integer last = LAST_SENT.get(p.getUUID());
      if (force || last == null || last != key) {
         LAST_SENT.put(p.getUUID(), key);
         ModNetwork.sendMana(p, (float)Math.min(d.mana(), max), (float)max);
      }
   }

   public static void clear(UUID id) {
      LAST_SENT.remove(id);
   }
}
