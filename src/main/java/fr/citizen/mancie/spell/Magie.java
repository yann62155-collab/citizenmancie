package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Boîte à outils des sorts : viser, blesser, repousser, attendre, faire du bruit. À utiliser depuis lancer(), avec
 * « import static fr.citizen.mancie.spell.Magie.*; ». Tout ce qui passe par damage et eff suit le niveau du sort.
 */
public final class Magie {
   private static final Map<UUID, List<Later>> PENDING = new HashMap<>();
   private static final Set<UUID> TOUCHED = new HashSet<>();
   private static float power = 1.0F;

   private Magie() {
   }

   /** Puissance du sort en cours : 1 au niveau 1, 1,9 au niveau 10. */
   public static float power() {
      return power;
   }

   /** Exécute l'action avec cette puissance, puis remet la précédente. */
   public static void avecPuissance(float puissance, Runnable action) {
      float avant = power;
      power = puissance;

      try {
         action.run();
      } finally {
         power = avant;
      }
   }

   /** Vrai si l'action a touché au moins une cible. */
   public static boolean aTouche(Runnable action) {
      TOUCHED.clear();
      action.run();
      boolean oui = !TOUCHED.isEmpty();
      TOUCHED.clear();
      return oui;
   }

   static void oublier(UUID id) {
      PENDING.remove(id);
   }

   /** Joue une animation chez les joueurs proches. */
   public static void show(ServerPlayer p, Spell spell, String visualId, Vec3 origin, Vec3 end) {
      montrer(p, spell, visualId, origin, p.getLookAngle(), end);
   }

   public static void montrer(ServerPlayer p, Spell spell, String visualId, Vec3 origin, Vec3 look, Vec3 end) {
      int lv = ((MancieData)p.getData(ModAttachments.DATA)).level(spell);
      SpellVisualPayload payload = new SpellVisualPayload(
         origin.x, origin.y, origin.z, look.x, look.y, look.z, end.x, end.y, end.z, p.getId(), lv, visualId
      );

      for (ServerPlayer viewer : level(p).players()) {
         if (!(viewer.distanceToSqr(origin) > 4096.0) && viewer.connection.hasChannel(SpellVisualPayload.TYPE)) {
            PacketDistributor.sendToPlayer(viewer, payload, new CustomPacketPayload[0]);
         }
      }
   }

   /** Garde l'animation « aura_id » autour du joueur pendant ce temps, tant que l'effet du sort dure. */
   public static void entourer(ServerPlayer p, Spell s, int ticks) {
      SpellAura.start(p, s, ticks);
   }

   static void showAura(ServerPlayer p, Spell spell, String visualId) {
      Vec3 feet = p.position().add(0.0, 0.15, 0.0);
      show(p, spell, visualId, feet, feet);
   }

   static void runPending(ServerPlayer p) {
      List<Later> all = PENDING.get(p.getUUID());
      if (all != null) {
         int now = p.getServer().getTickCount();
         List<Later> due = all.stream().filter(l -> l.when <= now).toList();
         all.removeAll(due);
         if (all.isEmpty()) {
            PENDING.remove(p.getUUID());
         }

         for (Later l : due) {
            power = l.power;

            try {
               l.action.run();
            } finally {
               power = 1.0F;
            }
         }
      }
   }

   /** Exécute l'action dans « delay » ticks, avec la puissance du sort en cours. */
   public static void later(ServerPlayer p, int delay, Runnable action) {
      PENDING.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(new Later(p.getServer().getTickCount() + delay, power, action));
   }

   /** Comme later, mais seulement si le lanceur est encore en vie et dans ce monde. */
   public static void acte(ServerPlayer p, ServerLevel lvl, int delay, Runnable action) {
      later(p, delay, () -> {
         if (p.isAlive() && p.level() == lvl) {
            action.run();
         }
      });
   }

   /** La cible est choisie au lancer ; elle est touchée quand l'effet l'atteint à l'écran. */
   public static void strike(ServerPlayer p, LivingEntity target, int delay, Runnable action) {
      touch(target);
      ServerLevel lvl = level(p);
      later(p, delay, () -> {
         if (target.isAlive() && target.level() == lvl) {
            action.run();
         }
      });
   }

   /** Repousse la cible loin du point « from ». */
   public static void push(LivingEntity target, double strength, Vec3 from) {
      target.knockback(strength, from.x - target.getX(), from.z - target.getZ());
      target.hurtMarked = true;
   }

   /** Main du lanceur, d'où part un projectile. */
   public static Vec3 hand(ServerPlayer p) {
      return SpellTiming.main(p.getEyePosition(), p.getLookAngle());
   }

   /** Bouche du lanceur, d'où part un souffle. */
   public static Vec3 mouth(ServerPlayer p) {
      return SpellTiming.bouche(p.getEyePosition(), p.getLookAngle());
   }

   /** Vrai si la cible a vraiment été blessée. */
   public static boolean damage(ServerPlayer caster, LivingEntity target, float amount) {
      DamageSource src = target instanceof Player ? caster.damageSources().magic() : caster.damageSources().indirectMagic(caster, caster);
      boolean wounded = target.hurt(src, amount * power);
      touch(target);
      if (target instanceof ServerPlayer victim && victim != caster) {
         SpellCaster.coup(caster, victim);
         victim.displayClientMessage(Component.literal("Tu es frappé par la mancie de " + caster.getGameProfile().getName() + " !").withColor(11539486), true);
      }

      return wounded;
   }

   /** Compte la cible comme touchée : le sort donnera son point d'expérience. */
   public static void touch(LivingEntity e) {
      if (e != null) {
         TOUCHED.add(e.getUUID());
      }
   }

   /** Effet de potion ; sa durée grandit avec le niveau. amplifier : 0 pour le niveau I. */
   public static MobEffectInstance eff(Holder<MobEffect> effect, int duration, int amplifier) {
      return new MobEffectInstance(effect, Math.round(duration * power), amplifier);
   }

   /** Ce que vise le joueur, jusqu'à range blocs : le point touché, et la créature s'il y en a une. */
   public static Hit raycast(ServerPlayer p, double range) {
      Vec3 start = p.getEyePosition();
      Vec3 end = start.add(p.getLookAngle().scale(range));
      BlockHitResult block = p.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, p));
      if (block.getType() != Type.MISS) {
         end = block.getLocation();
      }

      AABB box = p.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0);
      EntityHitResult ent = ProjectileUtil.getEntityHitResult(
         p, start, end, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != p, start.distanceToSqr(end)
      );
      return ent != null && ent.getEntity() instanceof LivingEntity le ? new Hit(ent.getLocation(), le) : new Hit(end, null);
   }

   /** Créatures à moins de r blocs, sans le lanceur. */
   public static List<LivingEntity> around(ServerPlayer p, double r) {
      return p.level()
         .getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= r * r);
   }

   /** Éclair sans dégâts : seulement l'image et le son. */
   public static void lightning(ServerLevel lvl, Vec3 at) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(lvl);
      if (bolt != null) {
         bolt.moveTo(at.x, at.y, at.z);
         bolt.setVisualOnly(true);
         lvl.addFreshEntity(bolt);
      }
   }

   /** Son entendu sur tout le champ de bataille. */
   public static void boom(ServerLevel lvl, Vec3 o, SoundEvent ev, float pitch) {
      lvl.playSound(null, o.x, o.y, o.z, ev, SoundSource.PLAYERS, 3.5F, pitch);
   }

   /** Son joué sur le lanceur. */
   public static void sound(ServerPlayer p, SoundEvent ev, float pitch) {
      p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ev, SoundSource.PLAYERS, 1.0F, pitch);
   }

   /** Message au-dessus de la barre d'objets. */
   public static void bar(ServerPlayer p, Component c) {
      p.displayClientMessage(c, true);
   }

   public static ServerLevel level(ServerPlayer p) {
      return p.serverLevel();
   }

   private record Later(int when, float power, Runnable action) {
   }

   /** target est null si rien de vivant n'est visé. */
   public record Hit(Vec3 end, LivingEntity target) {
   }
}
