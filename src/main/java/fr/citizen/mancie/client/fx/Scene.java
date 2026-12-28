package fr.citizen.mancie.client.fx;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;

import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Base des grands sorts : repère orienté comme le lanceur, relief du sol, et calculs communs. */
public abstract class Scene extends Fx {
   /** À gauche du lanceur : l'axe x de l'aperçu, où il regarde vers +z. */
   public final Vec3 gauche;
   public Relief relief;

   /** Morceau à tracer du plus loin au plus près. */
   public record Part(double loin, Runnable trace) {
   }

   public Scene(SpellVisualPayload p) {
      super(p);
      this.gauche = this.right.scale(-1.0);
   }

   @Override
   public boolean durable() {
      return true;
   }

   public void preparer() {
      if (this.relief == null) {
         this.relief = new Relief(this.level, this.origin.y - 0.15);
      }
   }

   public Vec3 loc(double x, double y, double z) {
      return this.origin.add(this.gauche.x * x + this.devant.x * z, y - 0.15, this.gauche.z * x + this.devant.z * z);
   }

   /** Direction du repère du sort. */
   public Vec3 axe(double x, double y, double z) {
      return new Vec3(this.gauche.x * x + this.devant.x * z, y, this.gauche.z * x + this.devant.z * z);
   }

   /** Point posé sur le terrain, y blocs au-dessus. */
   public Vec3 pose(double x, double y, double z) {
      return this.poser(this.loc(x, 0.0, z), y);
   }

   public Vec3 poser(Vec3 v, double y) {
      return new Vec3(v.x, this.relief.y(v.x, v.z) + y, v.z);
   }

   public boolean mort() {
      return this.level.getEntity(this.lanceur()) instanceof LivingEntity l && !l.isAlive();
   }

   public List<LivingEntity> proies(Vec3 o, double r, double haut) {
      return this.level.getEntitiesOfClass(
         LivingEntity.class,
         new AABB(o, o).inflate(r, haut, r),
         e -> e.getId() != this.lanceur() && e.isAlive() && !e.isSpectator() && e.position().subtract(o).horizontalDistanceSqr() <= r * r
      );
   }

   /** Présence du spectateur : 1 à moins de 32 blocs, 0 à 72. */
   public double pres() {
      return pres(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), this.origin);
   }

   public static double pres(Vec3 oeil, Vec3 o) {
      return Math.clamp((72.0 - oeil.distanceTo(o)) / 40.0, 0.0, 1.0);
   }

   public static Vec3 position(Entity e, double pt) {
      return e.getPosition((float)pt);
   }

   public static void tracer(List<Part> parts) {
      parts.sort(Comparator.comparingDouble(q -> -q.loin));
      parts.forEach(q -> q.trace.run());
   }

   public static double borne(double x) {
      return Math.clamp(x, 0.0, 1.0);
   }

   public static double doux(double x) {
      double k = borne(x);
      return k * k * (3.0 - 2.0 * k);
   }

   /** Hasard toujours identique pour une même place, entre 0 et 1. */
   public static double hasard(int a, int b, int c) {
      double s = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453;
      return s - Math.floor(s);
   }

   public static double hasard(int a, int b) {
      return hasard(a, b, 0);
   }

   public static int melange(int de, int vers, double t, double lumiere) {
      int out = 0;
      for (int bits = 16; bits >= 0; bits -= 8) {
         int a = de >> bits & 0xFF;
         int b = vers >> bits & 0xFF;
         out |= Math.clamp((int)((a + (b - a) * t) * lumiere), 0, 255) << bits;
      }

      return out;
   }

   /** Pointe à deux facettes : pic, plume, corne ou épée. */
   public static void pic(Pinceau p, Vec3 b, Vec3 d, double h, double w, int c0, int c1, int arete, double a, double creux) {
      Vec3 s = d.cross(p.vers(b)).normalize().scale(w);
      Vec3 m = b.add(d.scale(h * creux));
      Vec3 t = b.add(d.scale(h));
      p.tri(b, m.add(s), t, c0, a, a, a);
      p.tri(b, m.subtract(s), t, c1, a, a, a);
      p.trait(b, t, w * 0.16, arete, 0.9 * a, a, 0.01);
   }

   private record Face(double loin, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb) {
   }

   private static final Vec3 LUMIERE = new Vec3(0.35, 0.85, 0.4).normalize();

   /** Éclairage d'une face selon son orientation, de 0 à 1. */
   public static double jour(Vec3 n) {
      return Math.max(0.0, n.dot(LUMIERE));
   }

   /** Tube effilé, faces triées de la plus loin à la plus proche. */
   public static void tube(Pinceau p, Vec3[] q, double[] rayons, int c0, int c1, double f, int cotes) {
      int n = q.length - 1;
      Vec3[][] anneau = new Vec3[n + 1][cotes];
      Vec3[][] normale = new Vec3[n + 1][cotes];
      for (int i = 0; i <= n; i++) {
         Vec3 d = q[Math.min(n, i + 1)].subtract(q[Math.max(0, i - 1)]).normalize();
         Vec3 c = d.cross(Math.abs(d.y) > 0.95 ? new Vec3(0.0, 0.0, 1.0) : SOL).normalize();
         Vec3 h = c.cross(d);
         for (int j = 0; j < cotes; j++) {
            double a = Pinceau.TAU * j / cotes;
            normale[i][j] = c.scale(Math.cos(a)).add(h.scale(Math.sin(a)));
            anneau[i][j] = q[i].add(normale[i][j].scale(rayons[i]));
         }
      }

      List<Face> faces = new ArrayList<>(n * cotes);
      for (int i = 0; i < n; i++) {
         for (int j = 0; j < cotes; j++) {
            int k = (j + 1) % cotes;
            Vec3 milieu = anneau[i][j].lerp(anneau[i + 1][k], 0.5);
            int rgb = melange(c0, c1, (double)i / n, 0.45 + 0.9 * jour(normale[i][j]) + 0.14 * (i % 2));
            faces.add(new Face(p.loin(milieu), anneau[i][j], anneau[i][k], anneau[i + 1][k], anneau[i + 1][j], rgb));
         }
      }

      faces.sort((x, y) -> Double.compare(y.loin, x.loin));
      for (Face g : faces) {
         p.tri(g.a, g.b, g.c, g.rgb, f, f, f);
         p.tri(g.a, g.c, g.d, g.rgb, f, f, f);
      }
   }
}
