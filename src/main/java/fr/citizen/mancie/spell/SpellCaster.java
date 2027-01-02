package fr.citizen.mancie.spell;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lancer d'un sort : conditions, coût, recharge, puis {@link Spell#lancer}. Les outils des sorts sont dans {@link Magie}. */
public final class SpellCaster {
   private SpellCaster() {
   }

   public static void cast(ServerPlayer p, String spellId) {
      Spell s = Spell.byId(spellId);
      if (s != null && !p.isSpectator() && p.isAlive()) {
         MancieData data = (MancieData)p.getData(ModAttachments.DATA);
         if (!s.actif()) {
            Magie.bar(p, Component.literal(s.displayName() + " est désactivé pour le moment.").withColor(8947848));
         } else if (!data.has(s)) {
            Magie.bar(p, Component.literal("Tu ne maîtrises pas ce sort.").withColor(11154227));
         } else if (s.ailes() != null && BloodWings.kind(p) == s.ailes()) {
            BloodWings.deactivate(p, !s.ailes().dragon() ? "Tes ailes de sang se dissolvent." : "Tes ailes de dragon se replient.");
         } else {
            FactionBridge.Status fs = FactionBridge.check(p, s.mancie());
            if (fs != FactionBridge.Status.OK) {
               Magie.bar(p, Component.literal(FactionBridge.message(fs, s.mancie())).withColor(11154227));
            } else {
               int wait = Cooldowns.left(p, s);
               if (wait > 0) {
                  int sec = (int)Math.ceil(wait / 20.0);
                  Magie.bar(p, Component.literal(s.displayName() + " se recharge… " + sec + " s").withColor(8947848));
               } else if (!ManaSystem.canPay(p, s)) {
                  int have = (int)Math.floor(((MancieData)p.getData(ModAttachments.DATA)).mana());
                  Magie.bar(p, Component.literal("Pas assez de mana : " + have + " / " + s.manaCost()).withColor(5934335));
               } else if (s.healthCost() > 0.0F && !p.isCreative() && p.getHealth() <= s.healthCost() + 1.0F) {
                  Magie.bar(p, Component.literal("Ton sang est trop faible pour ce sort.").withColor(11539486));
               } else {
                  float puissance = SpellLevels.power(p, s);
                  if (s.mancie() == Mancie.FURIE_NOCTURNE && p.level().isNight()) {
                     puissance *= 1.25F;
                  }

                  boolean[] ok = new boolean[1];
                  float force = puissance;
                  boolean touche = Magie.aTouche(() -> Magie.avecPuissance(force, () -> ok[0] = s.lancer(p)));
                  if (ok[0]) {
                     boolean useful = touche || s.toujoursUtile() || s.ailes() != null;
                     SpellLevels.train(p, s, useful);
                     showSpell(p, s);
                     if (s.healthCost() > 0.0F && !p.isCreative()) {
                        p.setHealth(Math.max(1.0F, p.getHealth() - s.healthCost()));
                     }

                     ManaSystem.pay(p, s);
                     Cooldowns.start(p, s, cooldown(p, s));
                     Magie.bar(p, Component.literal(s.mancie().symbol() + " " + s.displayName()).withColor(s.mancie().rgb()));
                     if (s.ailes() != null) {
                        BloodWings.activate(p, s.ailes());
                     }
                  }
               }
            }
         }
      }
   }

   private static void showSpell(ServerPlayer p, Spell s) {
      Vec3 feet = p.position().add(0.0, 0.15, 0.0);
      Vec3 end = s.portee() > 0.0 ? Magie.raycast(p, s.portee()).end() : feet;
      Magie.show(p, s, s.visuel(), s.depart(p, feet), end);
   }

   private static int cooldown(ServerPlayer p, Spell s) {
      double pct = p.getPersistentData().getCompound("citizencompetences").getDouble("reductionRecharge");
      pct = Math.max(0.0, Math.min(75.0, pct));
      return Math.max(1, (int)Math.round(s.cooldownTicks() * (1.0 - pct / 100.0)));
   }

   /** Lance la recharge d'un sort qui se termine plus tard que son lancer. */
   public static void recharger(ServerPlayer p, Spell s) {
      Cooldowns.start(p, s, cooldown(p, s));
   }

   public static void tick(ServerPlayer p) {
      Magie.runPending(p);
      for (Spell s : Sorts.parId().values()) {
         s.tick(p);
      }

      SpellAura.tick(p);
      AuraMains.tick(p);
   }

   public static void connexion(ServerPlayer p) {
      Cooldowns.sync(p);
      for (Spell s : Sorts.parId().values()) {
         s.connexion(p);
      }
   }

   public static void deconnexion(ServerPlayer p) {
      for (Spell s : Sorts.parId().values()) {
         s.deconnexion(p);
      }
   }

   public static void clear(UUID id) {
      Magie.oublier(id);
      for (Spell s : Sorts.parId().values()) {
         s.oublier(id);
      }
   }

   public static boolean amortit(ServerPlayer p) {
      for (Spell s : Sorts.parId().values()) {
         if (s.amortit(p)) {
            return true;
         }
      }

      return false;
   }

   /** Vrai si un sort annule cette mort. Un abri passe avant une seconde vie, pour ne pas la gâcher. */
   public static boolean survit(LivingEntity e, DamageSource source) {
      for (Spell s : Sorts.parId().values()) {
         if (s.protege(e, source)) {
            return true;
         }
      }

      if (e instanceof ServerPlayer p) {
         for (Spell s : Sorts.parId().values()) {
            if (s.renait(p, source)) {
               return true;
            }
         }
      }

      return false;
   }

   public static void coup(Player auteur, LivingEntity victime) {
      for (Spell s : Sorts.parId().values()) {
         s.coup(auteur, victime);
      }
   }
}
