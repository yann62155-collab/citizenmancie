package fr.citizen.mancie.sorts.necromancie.appel_des_heros;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;
import static fr.citizen.mancie.sorts.necromancie.NecroDessin.*;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.necromancie.NecroDessin;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Pentagramme géant, visible de très haut, sous un ciel d'orage ; un second sceau s'allume dans les nuages. Deux
 * colonnes d'âmes descendent du ciel sur les places des héros, la foudre frappe, et les héros se lèvent.
 */
@Animation("appel_des_heros")
public final class AppelDesHerosFx extends Fx {
   private static final double R = AppelDesHeros.RAYON;
   private static final int LEVER = AppelDesHeros.LEVER;
   private static final int FIN = AppelDesHeros.FIN;
   private static final double CIEL = 34.0;
   private final List<Vec3[]> arcs = new ArrayList<>();

   public AppelDesHerosFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean durable() {
      return true;
   }

   private Vec3 place(int i) {
      Vec3 cote = this.devant.cross(SOL).normalize();
      return this.sousSol(this.sol().add(this.devant.scale(AppelDesHeros.AVANT)).add(cote.scale(i == 0 ? AppelDesHeros.COTE : -AppelDesHeros.COTE)));
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 o = this.sol();
      if (a < LEVER) {
         this.crete(o, R * sortir(a / 40.0), 18, new int[]{VERT, SOMBRE, PALE}, 0.3, 20, 0.06);
         this.aspire(this.chest(), 4, a % 2 == 0 ? VERT : VIOLET, 5.0, 12);
         for (int i = 0; i < 3; i++) {
            this.glow(auSol(o, R * Math.sqrt(this.alea()), this.angle(), CIEL - 2.0), VERT, 0.3, 0.8, 30, new Vec3(0.0, -0.6, 0.0));
         }
      }

      for (int e : AppelDesHeros.ECLAIRS) {
         if (a == e) {
            Vec3 de = auSol(o, R * this.alea(), this.angle(), CIEL);
            this.arcs.clear();
            this.arcs.add(this.eclair(de, this.sousSol(new Vec3(de.x, o.y + 2.0, de.z)), 14, 1.6, false));
            Ambiance.secouer(0.12);
         }
      }

      if (a > LEVER - 24 && a < LEVER) {
         for (int i = 0; i < 2; i++) {
            Vec3 b = this.place(i);
            this.glow(b.add(this.jit(1.0)).add(0.0, CIEL * this.alea(), 0.0), PALE, 0.25, 0.9, 16, new Vec3(0.0, -0.9, 0.0));
            this.rise(b.add(this.jit(1.2)), VERT, 0.25, 0.2);
         }
      }

      if (a == LEVER) {
         Ambiance.secouer(0.5);
         for (int i = 0; i < 2; i++) {
            Vec3 b = this.place(i).add(0.0, 0.6, 0.0);
            this.gerbe(b, 70, VERT, 0.45, 0.6, 26, 0.6);
            this.gerbe(b, 30, OS, 0.25, 0.4, 18, 0.4);
            this.gerbe(b, 20, 0xFFFFFF, 0.3, 0.3, 10);
            this.un(ParticleTypes.FLASH, b.add(0.0, 1.0, 0.0));
            this.un(ParticleTypes.SONIC_BOOM, b.add(0.0, 1.0, 0.0));
         }
      }

      return a < FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      double a = enveloppe(t, 4.0, FIN - 20, FIN);
      // Orage : le ciel s'assombrit et prend une teinte verte.
      p.voile(NOIR, 0.55 * a);
      double f = sortir(t / 50.0);
      NecroDessin.pentagramme(p, o, R, t, f, a, 3.2);
      NecroDessin.pentagramme(p, o, R * 0.55, -t, sortir((t - 20.0) / 30.0), a * 0.8, 2.0);
      p.arc(o, R * 1.22, 0.6, SOMBRE, 0.7 * a * f);
      p.arc(o, R * 1.22, 0.2, VERT, 0.9 * a * f);
      for (int i = 0; i < 24; i++) {
         double q = TAU * i / 24.0 + t * 0.003;
         Vec3 b = auSol(o, R * 1.13, q, 0.03);
         p.ligne(new Vec3[]{b, auSol(o, R * 1.31, q + 0.04, 0.03)}, 0.16, PALE, 0.8 * a * f, SOL);
      }

      // Sceau dans les nuages, au-dessus du pentagramme.
      Vec3 ciel = o.add(0.0, CIEL, 0.0);
      double c = sortir((t - 25.0) / 30.0);
      NecroDessin.pentagramme(p, ciel, R * 0.7, -t * 1.5, c, a * 0.75, 2.6);
      p.disque(ciel, R * 0.5 * c, VERT, 0.12 * a);
      // Pointes reliées au ciel.
      for (int k = 0; k < 5; k++) {
         Vec3 b = NecroDessin.pointe(o, R, k, t * 0.004);
         double h = c * CIEL;
         p.os(b, b.add(0.0, h, 0.0), 0.7, 0.2, VERT, 0.25 * a * c);
         p.os(b, b.add(0.0, h, 0.0), 0.16, 0.06, PALE, 0.6 * a * c);
      }

      if (!this.arcs.isEmpty()) {
         foudre(p, this.arcs, VERT, 0xF0FFF4, a * (1.0 - this.entre(t % 8.0, 2.0, 6.0)), 2.2);
      }

      // Colonnes qui descendent sur les héros.
      for (int i = 0; i < 2; i++) {
         Vec3 b = this.place(i);
         double l = (t - (LEVER - 24)) / 50.0;
         if (l > 0.0 && l < 1.0) {
            double v = a * Math.sin(Math.PI * l);
            Vec3 haut = b.add(0.0, CIEL, 0.0);
            Vec3 bas = haut.lerp(b, sortir(l * 2.4));
            p.os(haut, bas, 1.6, 1.2, VERT, 0.35 * v);
            p.os(haut, bas, 0.4, 0.3, PALE, 0.9 * v);
            NecroDessin.pentagramme(p, b, 2.6, t * 3.0, sortir(l * 3.0), v, 0.8);
         }

         this.ondeAuSol(p, b, t - LEVER, 18.0, 9.0, 0.8, VERT, 0.95);
      }

      this.ondeAuSol(p, o, t - LEVER, 30.0, R * 1.3, 1.4, PALE, 0.8);
   }

   private double entre(double x, double a, double b) {
      return Math.clamp((x - a) / (b - a), 0.0, 1.0);
   }
}
