package fr.citizen.mancie.client.fx;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.compat.ArsParticles;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.SpellTiming;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3f;

/** Animation d'un sort : tick() crée les particules, dessiner() trace les rubans à chaque image. */
public abstract class Fx {
   public static final DustParticleOptions SANG = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.05F), 1.2F);
   public final Vec3 origin;
   public final Vec3 end;
   public final Vec3 dir;
   public final Vec3 right;
   public final Vec3 up;
   /** Direction du regard ramenée à l'horizontale. */
   public final Vec3 devant;
   public final double power;
   private static final String SUITE = "suite_";
   private final int casterId;
   private final String id;
   public int age = -1;
   public double pt;
   public ClientLevel level;
   public RandomSource rnd;
   private final List<Glace> glaces = new ArrayList<>();

   private record Glace(Vec3 b, Vec3 d, double h, double w, int age) {
   }

   public Fx(SpellVisualPayload p) {
      Vec3 d = new Vec3(p.dx(), p.dy(), p.dz());
      this.dir = d.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
      this.origin = new Vec3(p.x(), p.y(), p.z());
      this.end = new Vec3(p.ex(), p.ey(), p.ez());
      this.right = SpellTiming.droite(this.dir);
      this.up = this.right.cross(this.dir).normalize();
      this.devant = Pinceau.SOL.cross(this.right).normalize();
      this.casterId = p.casterId();
      this.id = p.spellId().startsWith(SUITE) ? p.spellId().substring(SUITE.length()) : p.spellId();
      if (p.spellId().startsWith(SUITE)) {
         // Rappel reçu en cours de route : l'animation reprend à l'âge envoyé par le serveur.
         this.age = (int)Math.clamp(p.ex(), 0.0, 10000.0) - 1;
      }
      this.power = 1.0 + 0.1 * (Math.max(1, p.level()) - 1);
   }

   /** Avance d'un tick ; faux quand l'animation est finie. */
   public final boolean avancer(ClientLevel lvl) {
      this.age++;
      this.level = lvl;
      this.rnd = lvl.random;
      return this.tick();
   }

   public final void tracer(Pinceau p, float partialTick) {
      if (this.age >= 0) {
         this.pt = partialTick;
         this.dessiner(p, this.age + partialTick);
      }
   }

   /** Vrai si cette animation couvre déjà ce rappel : elle se prolonge, ou le lancement n'est pas encore fini. */
   public boolean couvre(SpellVisualPayload p) {
      return p.casterId() == this.casterId && (p.spellId().equals("aura_" + this.id) && this.age < Aura.RELAIS || p.spellId().equals(SUITE + this.id));
   }

   /** Une aura en cours ne doit pas céder sa place aux autres animations. */
   public boolean durable() {
      return false;
   }

   /** Vrai si l'animation en cours prend ce message pour elle. */
   public boolean recevoir(SpellVisualPayload p) {
      return false;
   }

   public boolean concerne(SpellVisualPayload p, String prefixe) {
      return p.casterId() == this.casterId && p.spellId().equals(prefixe + this.id);
   }

   public boolean memeSource(SpellVisualPayload p) {
      return p.casterId() == this.casterId && p.spellId().equals(this.id);
   }

   public abstract boolean tick();

   public abstract void dessiner(Pinceau p, double t);

   // ------------------------------------------------------------ calculs

   public static double sortir(double t) {
      return 1.0 - Math.pow(1.0 - Math.clamp(t, 0.0, 1.0), 3.0);
   }

   /** Monte pendant a ticks, tient, puis s'éteint entre b et c. */
   public static double enveloppe(double t, double a, double b, double c) {
      return t < 0.0 || t > c ? 0.0 : Math.min(1.0, t / a) * (t < b ? 1.0 : 1.0 - (t - b) / (c - b));
   }

   public int n(double base) {
      return Math.max(1, (int)Math.round(base * this.power));
   }

   public double alea() {
      return this.rnd.nextDouble();
   }

   public double angle() {
      return this.rnd.nextDouble() * TAU;
   }

   public double gauss() {
      return this.rnd.nextGaussian();
   }

   public Vec3 dir3(double haut) {
      Vec3 d = new Vec3(this.gauss(), this.gauss(), this.gauss()).normalize();
      return d.add(0.0, haut, 0.0).normalize();
   }

   public Vec3 dir3() {
      return this.dir3(0.0);
   }

   public Vec3 jit(double r) {
      return new Vec3(this.gauss() * r * 0.5, this.gauss() * r * 0.5, this.gauss() * r * 0.5);
   }

   public int lanceur() {
      return this.casterId;
   }

   /** Position du lanceur au dernier tick. */
   public Vec3 caster() {
      Entity e = this.level.getEntity(this.casterId);
      return e != null ? e.position() : this.origin.add(0.0, -0.15, 0.0);
   }

   /** Position du lanceur, lissée entre deux ticks. */
   public Vec3 corps() {
      Entity e = this.level.getEntity(this.casterId);
      return e != null ? e.getPosition((float)this.pt) : this.origin.add(0.0, -0.15, 0.0);
   }

   private Vec3 eye() {
      Entity e = this.level.getEntity(this.casterId);
      return e != null ? e.getEyePosition() : this.origin.add(0.0, 1.47, 0.0);
   }

   public Vec3 chest() {
      return this.caster().add(0.0, 1.2, 0.0);
   }

   public Vec3 hand() {
      return SpellTiming.main(this.eye(), this.dir);
   }

   public Vec3 mouth() {
      return SpellTiming.bouche(this.eye(), this.dir);
   }

   public Vec3 sol() {
      return this.origin.add(0.0, -0.1, 0.0);
   }

   /** Point du sol sous p, ou p s'il n'y a rien à moins de six blocs. */
   public Vec3 sousSol(Vec3 p) {
      Vec3 de = p.add(0.0, 0.1, 0.0);
      BlockHitResult hit = this.level.clip(new ClipContext(de, de.add(0.0, -6.0, 0.0), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
      return hit.getType() == Type.MISS ? p : hit.getLocation().add(0.0, 0.05, 0.0);
   }

   /** Point à l'angle a autour de p, dans le plan perpendiculaire au tir. */
   public Vec3 at(Vec3 p, double a, double r) {
      return p.add(this.right.scale(Math.cos(a) * r)).add(this.up.scale(Math.sin(a) * r));
   }

   /** Tête d'un projectile parti de « de », t ticks après son départ, pour un vol de T ticks. */
   public Vec3 tete(double t, Vec3 de, double T) {
      return de.lerp(this.end, Math.clamp(t / T, 0.0, 1.0));
   }

   // ------------------------------------------------------------ particules

   public void glow(Vec3 p, int rgb, double size, double alpha, int life, Vec3 v) {
      // Ars Nouveau divise la durée par deux : on la double pour obtenir celle voulue.
      ParticleOptions o = ArsParticles.glow(rgb, (float)size, (float)alpha, life * 2, false);
      this.un(o != null ? o : dust(rgb, size * 5.0), p, v);
   }

   public void glow(Vec3 p, int rgb, double size, double alpha, int life) {
      this.glow(p, rgb, size, alpha, life, Vec3.ZERO);
   }

   public void spark(Vec3 p, int rgb, double size, int life) {
      ParticleOptions o = ArsParticles.sparkle(rgb, (float)size, life);
      this.un(o != null ? o : dust(rgb, 0.6), p, Vec3.ZERO);
   }

   private static ParticleOptions dust(int rgb, double size) {
      return new DustParticleOptions(
         new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F), (float)Math.clamp(size, 0.4, 2.5)
      );
   }

   /** Particule unique, avec sa vitesse. */
   public void un(ParticleOptions type, Vec3 p, Vec3 v) {
      this.level.addParticle(type, true, p.x, p.y, p.z, v.x, v.y, v.z);
   }

   public void un(ParticleOptions type, Vec3 p) {
      this.un(type, p, Vec3.ZERO);
   }

   public void rise(Vec3 p, int rgb, double size, double speed) {
      this.glow(p, rgb, size, 0.85, 20, new Vec3(this.gauss() * 0.01, speed, this.gauss() * 0.01));
   }

   /** Gerbe : vitesses variées pour garder du vide entre les particules. */
   public void gerbe(Vec3 p, int n, int rgb, double taille, double vitesse, double vie, double haut) {
      for (int i = 0; i < n; i++) {
         Vec3 d = this.dir3(haut);
         double k = vitesse * (0.35 + this.alea() * 0.65);
         int life = (int)Math.round(vie * (0.7 + this.alea() * 0.5));
         this.glow(p.add(d.scale(0.15)), rgb, taille * (0.7 + this.alea() * 0.6), 0.9, life, d.scale(k));
      }
   }

   public void gerbe(Vec3 p, int n, int rgb, double taille, double vitesse, double vie) {
      this.gerbe(p, n, rgb, taille, vitesse, vie, 0.0);
   }

   /** Particules aspirées vers un point, qu'elles atteignent juste avant de disparaître. */
   public void aspire(Vec3 p, int n, int rgb, double r, int vie) {
      for (int i = 0; i < n; i++) {
         Vec3 d = this.dir3();
         this.glow(p.add(d.scale(r)), rgb, 0.16, 0.9, vie + 2, d.scale(-r / vie / 2.0));
      }
   }

   public interface Pas {
      /** f : avancée sur le segment, de 0 à 1. */
      void poser(Vec3 p, double f);
   }

   /** Traînée régulière entre deux positions de la tête. */
   public void chemin(Vec3 a, Vec3 b, double pas, Pas f) {
      int n = Math.max(1, (int)Math.round(a.distanceTo(b) / pas));
      for (int i = 0; i < n; i++) {
         f.poser(a.lerp(b, (i + this.alea()) / n), (double)i / n);
      }
   }

   /** Lueurs réparties sur un anneau au sol. */
   public void crete(Vec3 o, double r, int n, int[] rgbs, double taille, int vie, double haut, double pousse) {
      for (int i = 0; i < n; i++) {
         double q = TAU * (i + this.alea()) / n;
         Vec3 v = new Vec3(Math.cos(q) * pousse, haut * (0.4 + this.alea()), Math.sin(q) * pousse);
         this.glow(auSol(o, r, q, 0.05), rgbs[i % rgbs.length], taille, 0.85, vie, v);
      }
   }

   public void crete(Vec3 o, double r, int n, int[] rgbs, double taille, int vie, double haut) {
      this.crete(o, r, n, rgbs, taille, vie, haut, 0.03);
   }

   // ------------------------------------------------------------ rubans communs

   /** Onde vue de face, perpendiculaire au tir. */
   public void onde(Pinceau p, Vec3 o, double t, double duree, double r, double w, int rgb, double a, Vec3 u, Vec3 z) {
      if (t >= 0.0 && t < duree) {
         double f = t / duree;
         p.arc(o, 0.2 + r * sortir(f), w * (1.0 - f * 0.6), rgb, a * (1.0 - f), 0.0, TAU, u, z);
      }
   }

   public void onde(Pinceau p, Vec3 o, double t, double duree, double r, double w, int rgb, double a) {
      this.onde(p, o, t, duree, r, w, rgb, a, this.right, this.up);
   }

   public void ondeAuSol(Pinceau p, Vec3 o, double t, double duree, double r, double w, int rgb, double a) {
      this.onde(p, o, t, duree, r, w, rgb, a, new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0));
   }

   public Vec3[] eclair(Vec3 a, Vec3 b, int n, double amp, boolean plat) {
      Vec3[] z = new Vec3[n + 1];
      z[0] = a;
      z[n] = b;
      for (int i = 1; i < n; i++) {
         double y = plat ? Math.abs(this.gauss()) * amp * 0.25 : this.gauss() * amp;
         z[i] = a.lerp(b, (double)i / n).add(this.gauss() * amp, y, this.gauss() * amp);
      }

      return z;
   }

   /** Éclairs qui rampent au sol, du rayon r0 au rayon r1. */
   public List<Vec3[]> rampants(Vec3 o, int n, double r0, double r1) {
      List<Vec3[]> l = new ArrayList<>();
      for (int i = 0; i < n; i++) {
         double q = TAU * (i + this.alea() * 0.8) / n;
         l.add(this.eclair(auSol(o, r0, q), auSol(o, r1, q + this.gauss() * 0.12), 9, 0.2, true));
      }

      return l;
   }

   public static void foudre(Pinceau p, List<Vec3[]> arcs, int rgb, int clair, double f, double w) {
      if (f > 0.0) {
         for (Vec3[] z : arcs) {
            p.ligne(z, 0.12 * w, rgb, 0.8 * f, null, 0.3 * f, 0.04 * w);
            p.ligne(z, 0.04 * w, clair, f, null, 0.3 * f, 0.012 * w);
         }
      }
   }

   /** Cristaux de glace : poussent, tiennent, puis fondent. */
   public void pousser(Vec3 o, double r, int n, double h) {
      for (int i = 0; i < n; i++) {
         double q = TAU * (i + this.alea() * 0.7) / n;
         Vec3 d = auSol(new Vec3(0.0, 1.0, 0.0), 0.3 + this.alea() * 0.35, q).normalize();
         this.glaces.add(new Glace(auSol(o, r * (0.9 + this.alea() * 0.2), q), d, h * (0.6 + this.alea() * 0.7), 0.1 + this.alea() * 0.09, this.age));
      }
   }

   public void dessinerGlaces(Pinceau p, double t) {
      for (Glace g : this.glaces) {
         double l = t - g.age;
         double a = 0.85 * enveloppe(l, 1.0, 11.0, 22.0);
         if (l > 0.0 && a > 0.0) {
            p.cristal(g.b, g.d, g.h * sortir(l / 4.0), g.w, a);
         }
      }
   }
}
