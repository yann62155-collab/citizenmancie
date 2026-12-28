package fr.citizen.mancie.sorts.luminomancie.laser_divin;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Une cathédrale de lumière se matérialise autour du lanceur, puis un rayon sacré suit son regard. */
@Sort(
   actif = true,
   id = "laser_divin",
   mancie = Mancie.LUMINOMANCIE,
   ordre = 5,
   nom = "Laser divin",
   description = "Une cathédrale de lumière se matérialise, puis un rayon sacré suit ton regard pendant 3 s (24 blocs) : {2} dégâts toutes les 0,25 s, double contre les morts-vivants.",
   recharge = 90,
   mana = 75,
   hereditaire = true
)
public final class LaserDivin extends Spell {
   public static final double PORTEE = 24.0;
   /** La cathédrale se forme pendant DEBUT ticks, puis le rayon frappe IMPULSIONS fois, toutes les PAS ticks. */
   public static final int DEBUT = 16;
   public static final int IMPULSIONS = 12;
   public static final int PAS = 5;
   public static final int FIN = DEBUT + IMPULSIONS * PAS + 8;

   @Override
   protected boolean lancer(ServerPlayer p) {
      ServerLevel lvl = level(p);
      sound(p, SoundEvents.BEACON_ACTIVATE, 1.8F);
      for (int i = 0; i < IMPULSIONS; i++) {
         acte(p, lvl, DEBUT + i * PAS, () -> {
            Vec3 eye = p.getEyePosition();
            Vec3 end = eye.add(p.getLookAngle().scale(PORTEE));
            BlockHitResult b = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (b.getType() != HitResult.Type.MISS) {
               end = b.getLocation();
            }
            Vec3 seg = end.subtract(eye);
            double len2 = seg.lengthSqr();
            for (LivingEntity e : lvl.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(0.8),
                  e -> e != p && e.isAlive() && !e.isSpectator())) {
               Vec3 c = e.getBoundingBox().getCenter();
               double t = len2 > 0.0 ? Math.clamp(c.subtract(eye).dot(seg) / len2, 0.0, 1.0) : 0.0;
               if (c.distanceToSqr(eye.add(seg.scale(t))) > 1.44) {
                  continue;
               }
               damage(p, e, e.isInvertedHealAndHarm() ? 4.0F : 2.0F);
               e.invulnerableTime = 0;
            }
            lvl.playSound(null, end.x, end.y, end.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 1.6F);
         });
      }
      return true;
   }
}
