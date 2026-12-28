package fr.citizen.mancie.sorts.pyromancie.renaissance_du_phenix;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Renaissance du Phénix : le lanceur brûle, l'oeuf se forme de ses cendres, l'oiseau suit son vol, puis il reparaît. */
@Animation({"renaissance_du_phenix", "suite_renaissance_du_phenix"})
public final class RenaissanceDuPhenixFx extends Scene {
   private static final int NAISSANCE = RenaissanceDuPhenix.ECLOSION;
   private static final int FIN = RenaissanceDuPhenix.FIN;
   private static final int[][] PLUMES = {{0xC82004, 0xFF5A08, 0xFFA030}, {0xFF6A08, 0xFFA820, 0xFFE080}, {0xFFB428, 0xFFF0A0, 0xFFFFFF}};
   private static final double[] LONGUEURS = {1.75, 1.05, 0.55};
   private static final int VIE_FLAMMES = 64;
   private final List<Flamme> trace = new ArrayList<>();
   private final List<Eclats> coque = new ArrayList<>();
   private final List<Eclats> chute = new ArrayList<>();
   private Vec3 cap;
   private Vec3 capO;
   private double virage;
   private double virageO;
   private double replie;
   private double replieO;
   private Vec3 centre;

   private record Flamme(Vec3 p, int ne) {
   }

   private record Eclats(Vec3 p, double w) {
   }

   public RenaissanceDuPhenixFx(SpellVisualPayload p) {
      super(p);
      this.cap = this.devant;
      this.capO = this.devant;
   }

   @Override
   public boolean recevoir(SpellVisualPayload p) {
      if (this.concerne(p, "fin_")) {
         this.age = Math.max(this.age, FIN + 60);
         return true;
      }

      return false;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Entity e = this.level.getEntity(this.lanceur());
      if (a > FIN + 46 || this.mort()) {
         return false;
      }

      this.preparer();
      Vec3 o = this.caster();
      if (a > 20 && a < FIN) {
         Ambiance.cacher(this.lanceur());
         if (e == Minecraft.getInstance().player) {
            Ambiance.vueExterieure();
         }
      }

      if (a < 24) {
         for (int i = 0; i < 6; i++) {
            this.un(ParticleTypes.FLAME, o.add(this.gauss() * 0.25, this.alea() * 1.8, this.gauss() * 0.25), new Vec3(0.0, 0.06, 0.0));
         }
      }

      if (a == 21) {
         for (int i = 0; i < 40; i++) {
            this.un(ParticleTypes.LARGE_SMOKE, o.add(0.0, this.alea() * 1.8, 0.0).add(this.jit(0.4)), new Vec3(0.0, -0.03, 0.0));
         }
      }

      if (a > 24 && a < NAISSANCE) {
         this.aspire(o.add(0.0, 1.6, 0.0), 8, a % 2 != 0 ? 0xFF5A08 : 0xFFD060, 5.0, 9);
         Ambiance.secouer(this.pres() * 0.03 * (a - 24) / 26.0);
      }

      if (a == NAISSANCE) {
         this.centre = o.add(0.0, 1.7, 0.0);
         this.gerbe(this.centre, 60, 0xFF7A18, 0.4, 0.4, 20, 0.4);
         for (int i = 0; i < 22; i++) {
            this.coque.add(new Eclats(this.dir3(0.4), this.alea() * 9.0));
         }
      }

      if (a >= NAISSANCE && a < NAISSANCE + 6) {
         Ambiance.secouer(this.pres() * 0.15);
      }

      if (a > NAISSANCE && a < FIN && e != null) {
         this.voler(e, a);
      }

      if (a == FIN) {
         this.gerbe(o.add(0.0, 1.0, 0.0), 30, 0xFFD060, 0.3, 0.2, 18, 0.5);
         for (int i = 0; i < 16; i++) {
            this.chute.add(new Eclats(o.add(this.gauss() * 1.8, 3.0 + this.alea() * 2.5, this.gauss() * 1.8), this.alea() * 6.0));
         }
      }

      this.trace.removeIf(q -> a - q.ne > VIE_FLAMMES);
      return true;
   }

   private void voler(Entity e, int a) {
      Vec3 p = e.position();
      Vec3 v = p.subtract(e.xo, e.yo, e.zo);
      Vec3 regard = Vec3.directionFromRotation(0.0F, e.getYRot());
      // Sur place, l'oiseau se redresse et fait face au regard ; en mouvement, il suit sa trajectoire.
      Vec3 voulu = v.length() > 0.12 ? v.normalize() : regard.add(0.0, 0.35, 0.0).normalize();
      this.capO = this.cap;
      Vec3 suite = this.cap.lerp(voulu, 0.3);
      this.cap = suite.length() < 0.05 ? regard : suite.normalize();
      this.virageO = this.virage;
      this.virage += (Math.clamp(this.capO.cross(this.cap).y * 6.0, -0.9, 0.9) - this.virage) * 0.35;
      this.replieO = this.replie;
      this.replie += ((e.onGround() || a > FIN - 10 ? 0.8 : 0.0) - this.replie) * 0.25;
      Vec3 c = p.add(0.0, 1.2, 0.0);
      for (int i = 0; i < 4; i++) {
         this.un(i < 2 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, c.add(this.jit(1.6)), new Vec3(0.0, -0.03, 0.0));
      }

      this.glow(c.add(this.jit(2.0)), 0xFFB030, 0.2, 0.9, 22, new Vec3(0.0, -0.05, 0.0));
      Vec3 sol = this.sousSol(p.add(0.0, 0.3, 0.0));
      if (sol.y < p.y + 0.29 && (this.trace.isEmpty() || this.trace.get(this.trace.size() - 1).p.distanceTo(sol) > 0.7)) {
         this.trace.add(new Flamme(sol, a));
      }

      if (a % 2 == 0) {
         for (LivingEntity cible : this.proies(p.add(0.0, -4.0, 0.0), 3.0, 6.0)) {
            this.un(ParticleTypes.FLAME, cible.position().add(this.gauss() * 0.3, this.alea() * cible.getBbHeight(), this.gauss() * 0.3), new Vec3(0.0, 0.05, 0.0));
            this.glow(cible.position().add(0.0, 1.0, 0.0), 0xFF7A18, 0.34, 0.8, 12, this.dir3(0.4).scale(0.15));
         }
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 pieds = this.corps();
      if (t < 26.0) {
         double f = enveloppe(t, 8.0, 18.0, 26.0);
         for (int i = 0; i < 9; i++) {
            double q = TAU * i / 9.0 + t * 0.1;
            pic(p, auSol(pieds, 0.5, q), auSol(new Vec3(0.0, 2.4, 0.0), -0.5, q).normalize(), 1.7 + 0.8 * hasard(i, (int)t), 0.3, 0xFF4A04, 0xFFA020, 0xFFF0A0, 0.8 * f, 0.3);
         }
      }

      if (t > 26.0 && t < NAISSANCE + 0.5) {
         this.oeuf(p, pieds.add(0.0, 1.9, 0.0), t);
      }

      double l = t - NAISSANCE;
      if (this.centre != null && l > 0.0 && l < 26.0) {
         for (Eclats q : this.coque) {
            Vec3 c = this.centre.add(q.p.scale(l * 0.24)).add(0.0, -0.012 * l * l, 0.0);
            pic(p, c, new Vec3(Math.sin(q.w + l * 0.4), Math.cos(q.w + l * 0.4), 0.3).normalize(), 0.7, 0.25, 0x5A1406, 0xC84008, 0xFFC040, 1.0 - l / 26.0, 0.5);
         }
      }

      this.flammes(p, t);
      if (t > NAISSANCE && t < FIN + 1) {
         double g = sortir(l / 10.0);
         double f = g * (1.0 - borne((t - FIN + 8.0) / 9.0));
         Vec3 cap = this.capO.lerp(this.cap, this.pt);
         oiseau(p, pieds.add(0.0, 1.2, 0.0), cap, 0.4 + 1.25 * g, t, f, this.virageO + (this.virage - this.virageO) * this.pt, this.replieO + (this.replie - this.replieO) * this.pt);
      }

      this.retour(p, pieds, t - FIN + 2.0);
   }

   /** Coque de plaques sombres entre lesquelles la lumière passe de plus en plus. */
   private void oeuf(Pinceau p, Vec3 c, double t) {
      double g = sortir((t - 26.0) / 16.0);
      double b = 0.5 + 0.5 * Math.sin(t * (0.5 + t * 0.012));
      int m = 8;
      int k = 12;
      p.disque(c, 3.0 + 2.0 * b, 0xFF6A08, 0.6 * g);
      p.disque(c, 2.2, 0xFFF0B0, g * (0.4 + 0.6 * b));
      double fissure = borne((t - 40.0) / 10.0);
      double jeu = 0.1 + 0.25 * borne((t - 30.0) / 20.0);
      Vec3 oeil = p.vers(c);
      for (int passe = 0; passe < 2; passe++) {
         for (int i = 0; i < m; i++) {
            for (int j = 0; j < k; j++) {
               double e = 1.5 * g * (1.0 + 0.04 * b) * (1.0 + 0.25 * fissure * hasard(i, j));
               Vec3[] z = {coque(i, j, e), coque(i, j + 1, e), coque(i + 1, j + 1, e), coque(i + 1, j, e)};
               Vec3 milieu = z[0].lerp(z[2], 0.5);
               // L'arrière d'abord, puis l'avant.
               if (milieu.dot(oeil) > 0.0 == (passe == 1)) {
                  int rgb = melange(0x3A0C04, 0xA83008, hasard(j, i) * 0.6 + 0.4 * b, 1.0);
                  for (int n = 0; n < 4; n++) {
                     z[n] = c.add(z[n].lerp(milieu, jeu));
                  }

                  p.tri(z[0], z[1], z[2], rgb, g, g, g);
                  p.tri(z[0], z[2], z[3], rgb, g, g, g);
               }
            }
         }
      }
   }

   private static Vec3 coque(int i, int j, double r) {
      double u = Math.PI * i / 8.0;
      double q = TAU * j / 12.0;
      double y = Math.cos(u);
      return new Vec3(Math.sin(u) * Math.cos(q) * r, y * r * (y > 0.0 ? 1.55 : 1.15), Math.sin(u) * Math.sin(q) * r);
   }

   private void flammes(Pinceau p, double t) {
      for (int i = 0; i < this.trace.size(); i++) {
         Flamme q = this.trace.get(i);
         double f = enveloppe(t - q.ne, 3.0, 34.0, VIE_FLAMMES);
         if (f > 0.0) {
            for (int j = 0; j < 2; j++) {
               Vec3 b = q.p.add((hasard(q.ne, j) - 0.5) * 1.3, 0.0, (hasard(j, q.ne) - 0.5) * 1.3);
               Vec3 d = new Vec3(0.35 * Math.sin(t * 0.4 + q.ne), 1.0, 0.35 * Math.cos(t * 0.33 + q.ne * 2)).normalize();
               pic(p, b, d, (1.0 + 1.1 * hasard(q.ne, j, (int)(t / 2.0))) * f, 0.34, 0xD83004, 0xFF9018, 0xFFE890, 0.85 * f, 0.3);
            }

            p.disque(q.p.add(0.0, 0.3, 0.0), 1.3, 0xFF5008, 0.22 * f);
         }
      }
   }

   /** Deux ailes de braise s'éteignent dans le dos du lanceur, et des plumes tombent. */
   private void retour(Pinceau p, Vec3 pieds, double l) {
      double r = enveloppe(l, 5.0, 24.0, 46.0);
      if (r > 0.0) {
         Entity e = this.level.getEntity(this.lanceur());
         Vec3 face = e != null ? Vec3.directionFromRotation(0.0F, e.getViewYRot((float)this.pt)) : this.devant;
         Vec3 cote = face.cross(SOL);
         for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 7; i++) {
               Vec3 d = cote.scale(s * (0.6 + i * 0.12)).add(face.scale(-0.35)).add(0.0, 1.1 - i * 0.3, 0.0).normalize();
               pic(p, pieds.add(cote.scale(s * 0.15)).add(face.scale(-0.2)).add(0.0, 1.3, 0.0), d, (2.3 - i * 0.17) * r, 0.16, 0xE04806, 0xFFB030, 0xFFF0B0, r, 0.5);
            }
         }
      }

      if (l > 0.0 && l < 44.0) {
         for (Eclats q : this.chute) {
            Vec3 c = q.p.add(Math.sin(l * 0.16 + q.w) * 0.5, -l * 0.075, 0.0);
            pic(p, c, new Vec3(Math.cos(l * 0.16 + q.w), 0.25, 0.3).normalize(), 0.6, 0.12, 0xFF5A08, 0xFFC040, 0xFFFFFF, 1.0 - l / 44.0, 0.5);
         }
      }
   }

   /** Oiseau de feu : plumes en éventail et longue traîne. Porté de phenix() dans hereditaires.js. */
   static void oiseau(Pinceau p, Vec3 o, Vec3 cap, double k, double t, double f, double penche, double replie) {
      if (f <= 0.0) {
         return;
      }

      Vec3 d = cap.normalize();
      Vec3 r0 = d.cross(Math.abs(d.y) > 0.97 ? new Vec3(1.0, 0.0, 0.0) : SOL).normalize();
      Vec3 u0 = r0.cross(d);
      Vec3 r = r0.scale(Math.cos(penche)).add(u0.scale(Math.sin(penche)));
      Vec3 u = u0.scale(Math.cos(penche)).subtract(r0.scale(Math.sin(penche)));
      Repere m = (x, y, z) -> o.add(r.scale(x * k)).add(u.scale(y * k)).add(d.scale(z * k));
      p.disque(o, 4.2 * k, 0xFF5008, 0.3 * f);
      traine(p, m, k, t, f);
      double bat = Math.sin(t * 0.32);
      for (int s = -1; s <= 1; s += 2) {
         for (int c = 0; c < 3; c++) {
            for (int i = 0; i < 15; i++) {
               double e = (i + 0.5) / 15.0;
               double bras = 2.7 * e * (1.0 - 0.65 * replie);
               double leve = (0.75 * bat * e + 0.22 * Math.sin(t * 0.32 - 1.1) * e * e) * (1.0 - replie) + 0.5 * replie;
               double q = 0.25 + 1.15 * e - 0.9 * replie;
               Vec3 a = m.at(s * (0.22 + bras * Math.cos(leve)), 0.12 + bras * Math.sin(leve), 0.55 * Math.sin(e * 2.6) - 0.1);
               Vec3 v = r.scale(s * Math.sin(q)).add(d.scale(-Math.cos(q))).add(u.scale(0.55 * leve - 0.25)).normalize();
               pic(p, a, v, k * LONGUEURS[c] * (0.75 + 0.75 * e), 0.17 * k, PLUMES[c][0], PLUMES[c][1], PLUMES[c][2], 0.95 * f, 0.5);
            }
         }
      }

      Vec3[] corps = {m.at(0.0, 0.0, -0.9), m.at(0.0, -0.04, -0.4), m.at(0.0, 0.0, 0.1), m.at(0.0, 0.12, 0.55), m.at(0.0, 0.42, 0.9), m.at(0.0, 0.62, 1.2)};
      tube(p, corps, new double[]{0.08 * k, 0.27 * k, 0.34 * k, 0.24 * k, 0.14 * k, 0.15 * k}, 0xFF8418, 0xFFE070, f, 8);
      Vec3 tete = m.at(0.0, 0.66, 1.22);
      pic(p, tete, d.subtract(u.scale(0.25)).normalize(), 0.5 * k, 0.09 * k, 0xFFE8A0, 0xFFFFFF, 0xFFFFFF, f, 0.2);
      for (int i = 0; i < 4; i++) {
         pic(p, tete, u.scale(0.9).add(d.scale(-0.3 - i * 0.3)).normalize(), (0.75 - i * 0.08) * k, 0.06 * k, 0xFF6A08, 0xFFD060, 0xFFFFFF, f, 0.4);
      }

      for (int s = -1; s <= 1; s += 2) {
         p.disque(m.at(s * 0.13, 0.7, 1.26), 0.13 * k, 0xFFFFFF, f);
      }
   }

   private interface Repere {
      Vec3 at(double x, double y, double z);
   }

   private static void traine(Pinceau p, Repere m, double k, double t, double f) {
      for (int i = 0; i < 7; i++) {
         double s = (i - 3) / 3.0;
         Vec3[] z = new Vec3[13];
         for (int n = 0; n < 13; n++) {
            double e = n / 12.0;
            z[n] = m.at(
               s * (0.15 + 1.3 * e) + 0.35 * e * Math.sin(t * 0.16 - n * 0.5 + i), -0.25 * e + 0.45 * e * Math.sin(t * 0.13 - n * 0.42), -0.8 - e * (5.2 - Math.abs(s) * 1.3)
            );
         }

         p.ligne(z, 0.4 * k, 0xFF4A04, 0.6 * f, null, 0.25 * f, 0.12 * k);
         p.ligne(z, 0.1 * k, 0xFFD060, 0.95 * f, null, 0.5 * f, 0.02 * k);
         p.disque(z[12], 0.5 * k, 0xFF8A18, 0.8 * f);
         p.disque(z[12], 0.18 * k, 0x60D8FF, f);
      }
   }
}
