package fr.citizen.mancie.sorts.furie_nocturne.pique_nocturne;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

/** Un bond invisible, puis un choc à l'arrivée. */
@Sort(
   actif = true,
   id = "pique_nocturne",
   mancie = Mancie.FURIE_NOCTURNE,
   ordre = 2,
   nom = "Piqué nocturne",
   description = "Fonce invisible sur 10 blocs puis frappe à l'arrivée : {6} dégâts, recul et ralentissement à 4 blocs.",
   recharge = 20,
   mana = 45
)
public final class PiqueNocturne extends Spell {
   /** Ticks entre le lancer et le choc. */
   public static final int ARRIVEE = 6;
   private final Map<UUID, Vec3> departs = new HashMap<>();

   @Override
   protected boolean lancer(ServerPlayer p) {
      Vec3 start = p.position();
      Vec3 look = p.getLookAngle();
      Vec3 eye = p.getEyePosition();
      BlockHitResult block = p.level().clip(new ClipContext(eye, eye.add(look.scale(10.0)), Block.COLLIDER, Fluid.NONE, p));
      double dist = block.getType() == Type.MISS ? 10.0 : Math.max(0.0, eye.distanceTo(block.getLocation()) - 0.8);
      Vec3 dest = start;

      for (double d = dist; d >= 0.0; d -= 0.5) {
         Vec3 cand = start.add(look.scale(d));
         if (p.level().noCollision(p, p.getBoundingBox().move(cand.subtract(start)))) {
            dest = cand;
            break;
         }
      }

      this.departs.put(p.getUUID(), start.add(0.0, 0.15, 0.0));
      p.teleportTo(dest.x, dest.y, dest.z);
      p.fallDistance = 0.0F;
      p.addEffect(eff(MobEffects.INVISIBILITY, 40, 0));

      Vec3 landing = dest;

      for (LivingEntity e : around(p, 4.0)) {
         strike(p, e, ARRIVEE, () -> {
            damage(p, e, 6.0F);
            e.addEffect(eff(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            push(e, 1.3, landing);
         });
      }

      p.level().playSound(null, dest.x, dest.y, dest.z, SoundEvents.PHANTOM_SWOOP, SoundSource.PLAYERS, 1.4F, 0.6F);
      ServerLevel lvl = level(p);
      later(
         p,
         ARRIVEE,
         () -> lvl.playSound(null, landing.x, landing.y, landing.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2F, 0.7F)
      );
      return true;
   }

   @Override
   protected Vec3 depart(ServerPlayer p, Vec3 pieds) {
      return this.departs.getOrDefault(p.getUUID(), pieds);
   }

   @Override
   protected void oublier(UUID id) {
      this.departs.remove(id);
   }
}
