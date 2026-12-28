package fr.citizen.mancie.sorts.pyromancie.comete_de_feu;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Le feu entoure le lanceur, puis une comète tombe du ciel sur la zone visée. */
@Sort(
   actif = true,
   id = "comete_de_feu",
   mancie = Mancie.PYROMANCIE,
   ordre = 5,
   nom = "Comète de feu",
   description = "Le feu t'entoure puis une comète tombe sur la zone visée (30 blocs) : {12} dégâts au centre, {6} jusqu'à 6 blocs, brûlure 6 s et recul.",
   recharge = 90,
   mana = 80,
   hereditaire = true
)
public final class CometeDeFeu extends Spell {
   public static final double PORTEE = 30.0;
   public static final double RAYON = 6.0;
   /** La comète touche le sol IMPACT ticks après le lancer. */
   public static final int IMPACT = 24;
   public static final int FIN = 58;

   /** Point du sol sous la zone visée. */
   public static Vec3 sol(ServerPlayer p, Vec3 vise) {
      BlockHitResult down = p.level().clip(new ClipContext(vise.add(0.0, 1.0, 0.0), vise.add(0.0, -12.0, 0.0),
         ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      return down.getType() == HitResult.Type.MISS ? vise : down.getLocation();
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Vec3 at = sol(p, raycast(p, PORTEE).end());
      ServerLevel lvl = level(p);
      sound(p, SoundEvents.FIRECHARGE_USE, 0.5F);
      acte(p, lvl, 10, () -> boom(lvl, at, SoundEvents.BLAZE_AMBIENT, 0.5F));
      acte(p, lvl, IMPACT, () -> {
         for (LivingEntity e : lvl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RAYON),
               e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(at) <= RAYON * RAYON)) {
            damage(p, e, e.distanceToSqr(at) <= 4.0 ? 12.0F : 6.0F);
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 120));
            push(e, 1.5, at);
         }
         boom(lvl, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.5F);
         boom(lvl, at, SoundEvents.BLAZE_SHOOT, 0.4F);
      });
      return true;
   }

   @Override
   protected double portee() {
      return PORTEE;
   }
}
