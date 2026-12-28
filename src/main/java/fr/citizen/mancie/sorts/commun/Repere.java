package fr.citizen.mancie.sorts.commun;

import fr.citizen.mancie.spell.SpellTiming;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Repère d'un grand sort, fixé au lancer : devant le lanceur, et à sa gauche. */
public record Repere(Vec3 o, Vec3 devant, Vec3 gauche) {
   private static final double ETAGE = 8.0;

   public static Repere de(ServerPlayer p) {
      Vec3 droite = SpellTiming.droite(p.getLookAngle());
      return new Repere(p.position(), new Vec3(0.0, 1.0, 0.0).cross(droite).normalize(), droite.scale(-1.0));
   }

   public double x(LivingEntity e) {
      return e.position().subtract(this.o).dot(this.gauche);
   }

   public double z(LivingEntity e) {
      return e.position().subtract(this.o).dot(this.devant);
   }

   public Vec3 point(double x, double z) {
      return this.o.add(this.gauche.scale(x)).add(this.devant.scale(z));
   }

   /** Créatures à moins de r blocs de o, à huit blocs de hauteur près. */
   public static List<LivingEntity> autour(ServerPlayer p, ServerLevel lvl, Vec3 o, double r) {
      return lvl.getEntitiesOfClass(
         LivingEntity.class, new AABB(o, o).inflate(r, ETAGE, r), e -> e != p && e.isAlive() && !e.isSpectator() && e.position().subtract(o).horizontalDistanceSqr() <= r * r
      );
   }
}
