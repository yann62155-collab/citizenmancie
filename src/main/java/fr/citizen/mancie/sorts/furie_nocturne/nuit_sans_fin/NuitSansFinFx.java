package fr.citizen.mancie.sorts.furie_nocturne.nuit_sans_fin;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Dragon;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Nuit Sans Fin : tout s'éteint, une ombre passe de proie en proie, silence, puis toutes les coupes s'ouvrent. */
@Animation("nuit_sans_fin")
public final class NuitSansFinFx extends Scene {
   private static final int F = NuitSansFin.NUIT_OUVERTURE;
   private static final double PAS = NuitSansFin.NUIT_ECART;
   private List<LivingEntity> proies;
   private final List<Coupe> coupes = new ArrayList<>();

   private static final class Coupe {
      final LivingEntity cible;
      final Vec3 de;
      final Vec3 vers;
      final Vec3 ecart;
      final double t;
      final double angle;
      Vec3 c;

      Coupe(LivingEntity cible, Vec3 de, int i) {
         this.cible = cible;
         this.ecart = new Vec3(0.0, cible.getBbHeight() * 0.6, 0.0);
         this.c = cible.position().add(this.ecart);
         this.de = de;
         Vec3 d = this.c.subtract(de);
         // Une proie seule est traversée dans un sens puis dans l'autre.
         this.vers = this.c.add((d.length() < 0.1 ? new Vec3(1.0, 0.0, 0.0) : d.normalize()).scale(2.6));
         this.t = NuitSansFin.NUIT_DEBUT + i * PAS;
         this.angle = i * 2.1 + 0.5;
      }
   }

   public NuitSansFinFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (this.mort()) {
         return false;
      }

      if (this.proies == null) {
         this.proies = this.proies(this.origin, NuitSansFin.NUIT_RAYON, 8.0).stream()
            .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(this.origin)))
            .limit(NuitSansFin.NUIT_PROIES)
            .toList();
      }

      if (a > 12 && a < NuitSansFin.NUIT_RETOUR) {
         Ambiance.cacher(this.lanceur());
      }

      int n = this.coupes.size();
      if (!this.proies.isEmpty() && n < NuitSansFin.NUIT_PASSAGES && a + 1 >= NuitSansFin.NUIT_DEBUT + n * PAS) {
         Vec3 de = n == 0 ? this.origin.add(0.0, 0.85, 0.0) : this.coupes.get(n - 1).vers.add(0.0, 0.25 * (n % 3 - 1), 0.0);
         this.coupes.add(new Coupe(this.proies.get(n % this.proies.size()), de, n));
      }

      Vec3 o = this.caster();
      if (a < 14 || a == NuitSansFin.NUIT_RETOUR) {
         for (int i = 0; i < (a < 14 ? 6 : 18); i++) {
            this.un(ParticleTypes.LARGE_SMOKE, o.add(0.0, this.alea() * 1.8, 0.0).add(this.jit(0.6)), new Vec3(0.0, 0.02, 0.0));
         }
      }

      for (Coupe c : this.coupes) {
         if (c.cible.isAlive()) {
            c.c = c.cible.position().add(c.ecart);
         }

         if (a == (int)Math.ceil(c.t + 3.0)) {
            for (int i = 0; i < 4; i++) {
               this.un(ParticleTypes.ELECTRIC_SPARK, c.c, new Vec3(this.gauss(), this.gauss(), this.gauss()).scale(0.5));
            }
         }
      }

      if (a == F) {
         for (int i = 0; i < Math.min(this.proies.size(), this.coupes.size()); i++) {
            this.gerbe(this.coupes.get(i).c, 26, 0x8A4DFF, 0.3, 0.45, 16, 0.1);
            this.gerbe(this.coupes.get(i).c, 12, 0xFFFFFF, 0.2, 0.6, 10, 0.1);
         }
      }

      if (a >= F && a < F + 14) {
         Ambiance.secouer(this.pres() * 0.35 * (1.0 - (a - F) / 14.0));
      }

      return a < 135;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double noir = t < F ? borne(t / 9.0) : Math.max(0.0, 1.0 - (t - F) / 16.0);
      p.voile(0x010004, 0.88 * noir * pres(p.oeil(), this.origin));
      Vec3 corps = this.corps();
      if (t > 8.0 && t < 23.0) {
         this.regard(p, corps.add(0.0, 1.55, 0.0), enveloppe(t - 8.0, 5.0, 12.0, 15.0));
      }

      boolean ouvre = t >= F;
      double g = ouvre ? 1.0 - borne((t - F) / 24.0) : 1.0;
      for (int i = 0; i < this.coupes.size(); i++) {
         this.passage(p, this.coupes.get(i), i % 2 != 0 ? 1.0 : -1.0, t, g, ouvre);
      }

      this.lame(p, corps, enveloppe(t - NuitSansFin.NUIT_RETOUR, 3.0, 34.0, 48.0));
   }

   /** Deux yeux verts à la place du lanceur, avant qu'il ne parte. */
   private void regard(Pinceau p, Vec3 c, double a) {
      Vec3 x = p.axes(c)[0];
      for (int s = -1; s <= 1; s += 2) {
         p.trait(c.add(x.scale(s * 0.1)), c.add(x.scale(s * 0.34)).add(0.0, 0.09, 0.0), 0.1, 0xC8FF60, a, a, 0.02);
         p.disque(c.add(x.scale(s * 0.2)), 0.5, 0x90FF50, 0.6 * a);
      }
   }

   private void passage(Pinceau p, Coupe c, double sens, double t, double g, boolean ouvre) {
      double u = (t - c.t) / PAS;
      if (u < 0.0 || g <= 0.0) {
         return;
      }

      double k = borne(u);
      Vec3 q = c.de.lerp(c.vers, k);
      Vec3 d = c.vers.subtract(c.de).normalize();
      double f = ouvre ? g : 0.35 + 0.65 * Math.max(0.0, 1.0 - (t - c.t) / 14.0);
      if (k > 0.02) {
         Vec3 m = c.de.lerp(q, 0.5);
         for (Vec3 b : new Vec3[]{c.de, q}) {
            p.trait(m, b, ouvre ? 0.5 * g : 0.13, 0x7A40FF, 0.8 * f, 0.8 * f, 0.02);
            p.trait(m, b, ouvre ? 0.16 * g : 0.03, 0xF4ECFF, f, f, 0.01);
         }
      }

      if (u < 1.25) {
         Dragon.voler(p, q, d, Dragon.Style.OMBRE, u < 1.0 ? 1.0 : 1.0 - (u - 1.0) * 4.0, t, 0.95, 0.5, sens * 0.8, 0.55, 0.5);
      }

      if (u < 2.4) {
         for (int j = 1; j < 3; j++) {
            double v = borne(u - j * 0.3);
            if (v > 0.0) {
               Dragon.voler(p, c.de.lerp(c.vers, v), d, Dragon.Style.OMBRE, 0.3 * (1.0 - j * 0.3) * borne(2.4 - u), t, 0.9, 0.0, sens * 0.8, 0.55, 0.5);
            }
         }
      }

      if (u > 0.6) {
         this.entaille(p, c, u, t, g, ouvre);
      }
   }

   /** Un trait fin sur la proie, qui s'ouvre avec toutes les autres. */
   private void entaille(Pinceau p, Coupe c, double u, double t, double g, boolean ouvre) {
      Vec3 o = c.cible.isAlive() ? position(c.cible, this.pt).add(c.ecart) : c.c;
      Vec3[] x = p.axes(o);
      Vec3 d = x[0].scale(Math.cos(c.angle)).add(x[1].scale(Math.sin(c.angle)));
      Vec3 n = d.cross(p.vers(o));
      double l = 2.6 * sortir((u - 0.6) * 2.0) * (ouvre ? 1.6 : 1.0);
      double w = ouvre ? 0.75 * enveloppe(t - F, 2.0, 4.0, 24.0) : 0.05;
      Vec3 a = o.subtract(d.scale(l));
      Vec3 b = o.add(d.scale(l));
      int[] teintes = {0x6A30FF, 0xB898FF, 0xFFFFFF};
      double[] larges = {1.0, 0.55, 0.25};
      for (int i = 0; i < 3; i++) {
         Vec3 m = n.scale(w * larges[i]);
         p.tri(a, o.add(m), b, teintes[i], 0.0, g, 0.0);
         p.tri(a, o.subtract(m), b, teintes[i], 0.0, g, 0.0);
      }

      p.trait(o, a, 0.04, 0xFFFFFF, 0.9 * g, 0.1 * g, 0.01);
      p.trait(o, b, 0.04, 0xFFFFFF, 0.9 * g, 0.1 * g, 0.01);
   }

   /** Le lanceur reparaît, lame de plasma baissée. */
   private void lame(Pinceau p, Vec3 pieds, double a) {
      if (a > 0.0 && this.lanceur() != moiEnPremierePersonne()) {
         Vec3 h = pieds.add(this.axe(0.42, 0.85, 0.15));
         Vec3 b = h.add(this.axe(0.55, -0.7, 0.9));
         p.trait(h, b, 0.13, 0x8A4DFF, a, a, 0.03);
         p.trait(h, b, 0.04, 0xFFFFFF, a, a, 0.01);
      }
   }

   private static int moiEnPremierePersonne() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.options.getCameraType().isFirstPerson() ? mc.player.getId() : -1;
   }
}
