package fr.citizen.mancie.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Queue d'un dragon, en coordonnées du monde : chaque anneau est tiré par le précédent, elle traîne donc derrière le corps. */
final class DragonTail {
   private static final int RINGS = 15;
   private static final double STEP = 0.235;
   private static final double JUMP_SQR = 100.0;
   private Vec3[] now;
   private Vec3[] before;

   void tick(Player p, Matrix4f body, float spread, float bank, int age) {
      Vec3 base = p.position().add(new Vec3(body.transformPosition(new Vector3f(0.0F, 0.78F, 0.1F))));
      Vec3 rest = new Vec3(body.transformDirection(new Vector3f(-0.7F * bank, -0.38F, 1.0F))).normalize();
      double step = STEP * (0.25 + 0.75 * spread) * p.getScale();
      boolean fresh = this.now == null || this.now[0].distanceToSqr(base) > JUMP_SQR;
      Vec3[] old = this.now;
      if (fresh) {
         old = new Vec3[RINGS + 1];
         for (int i = 0; i <= RINGS; i++) {
            old[i] = base.add(rest.scale(step * i));
         }
      }

      Vec3[] next = new Vec3[RINGS + 1];
      next[0] = base;
      for (int i = 1; i <= RINGS; i++) {
         double k = (double)i / RINGS;
         double stiff = 0.45 - 0.33 * k;
         double sway = 0.16 * (0.4 + k);
         Vec3 d = old[i].subtract(next[i - 1]).normalize().scale(1.0 - stiff).add(rest.scale(stiff));
         // L'ondulation est de côté par rapport au corps, quelle que soit sa direction.
         Vec3 side = new Vec3(-rest.z, 0.0, rest.x).scale(Math.sin(age * 0.16 - i * 0.42) * sway);
         d = d.add(side).add(0.0, Math.sin(age * 0.11 - i * 0.3) * sway * 0.5, 0.0).normalize();
         Vec3 q = next[i - 1].add(d.scale(step));
         if (p.onGround()) {
            q = new Vec3(q.x, Math.max(p.getY() + 0.05 + 0.1 * (1.0 - k), q.y), q.z);
         }

         next[i] = q;
      }

      this.before = fresh ? next : old;
      this.now = next;
   }

   /** Anneaux relatifs à la caméra, ou null si la queue n'a pas encore bougé. */
   Vector3f[] at(Vec3 camera, float pt) {
      if (this.now == null) {
         return null;
      }

      Vector3f[] out = new Vector3f[RINGS + 1];
      for (int i = 0; i <= RINGS; i++) {
         out[i] = new Vector3f(
            (float)(Mth.lerp(pt, this.before[i].x, this.now[i].x) - camera.x),
            (float)(Mth.lerp(pt, this.before[i].y, this.now[i].y) - camera.y),
            (float)(Mth.lerp(pt, this.before[i].z, this.now[i].z) - camera.z)
         );
      }

      return out;
   }
}
