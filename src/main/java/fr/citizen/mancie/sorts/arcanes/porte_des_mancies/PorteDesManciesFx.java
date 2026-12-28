package fr.citizen.mancie.sorts.arcanes.porte_des_mancies;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.Portes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * Cercle géant en six parts, une par mancie. Chacune trace son emblème puis en fait surgir son élément, pendant qu'un
 * second cercle s'allume dans le ciel noirci. Pendant l'union, l'arche gothique monte au milieu du cercle ; à la fin
 * le ciel descend en entonnoir et tout explose. L'arche reste ensuite ouverte jusqu'à ce que le lanceur la referme.
 */
@Animation("porte_des_mancies")
public final class PorteDesManciesFx extends Fx {
   private static final int SILENCE = 100;
   private static final int ECLAT = 170;
   private static final int EXTINCTION = 34;
   private static final double HAUT = -Math.PI / 2.0;
   private static final double CIEL = 18.0;
   /** Sans nouvelles du serveur pendant ce temps, l'arche s'efface : on s'est éloigné ou elle n'existe plus. */
   private static final int OUBLI = 100;
   /** Taille de l'arche et hauteur de son centre au-dessus du sol. */
   private static final double ECHELLE = 1.5;
   private static final double ARCHE = 3.15;
   private static final int[] VIF = {0xFF6A10, 0xFFB830, 0xB00418, 0x7A40FF, 0x58B0FF, 0xFF2030};
   private static final int[] CLAIR = {0xFFE0A0, 0xFFF4D0, 0xFF9098, 0xD0C0FF, 0xE0F6FF, 0xFFD0C8};
   private static final int VOILE = 0x8A30F0;
   private final Vec3 o;
   private final boolean enZ;
   private int phase = -1;
   private int debut;
   private int duree;
   private int nouvelle;
   private final ArrayDeque<Matrix4d> pile = new ArrayDeque<>();
   private Matrix4d m = new Matrix4d();
   private Pinceau pinceau;
   private double montee;
   private double clarte;
   /** Éclairs de l'orage, refaits tous les quatre ticks. */
   private List<Vec3[]> arcs = new ArrayList<>();
   /** Proximité de la caméra, de 0 à 1 : de loin, ni nuit ni secousse. */
   private double pres;

   public PorteDesManciesFx(SpellVisualPayload p) {
      super(p);
      this.o = this.origin.add(0.0, 0.07, 0.0);
      this.enZ = p.dy() > 0.5;
      this.lire(p, 0);
   }

   private void lire(SpellVisualPayload p, int age) {
      int ph = (int)Math.round(p.dx());
      int d = age - (int)Math.round(p.ex());
      if (ph != this.phase || Math.abs(d - this.debut) > 5) {
         this.debut = d;
      }

      this.phase = ph;
      this.duree = Math.max(1, (int)Math.round(p.ey()));
      this.nouvelle = age;
   }

   @Override
   public boolean recevoir(SpellVisualPayload p) {
      if (!p.spellId().equals(Portes.SORT) || p.x() != this.origin.x || p.y() != this.origin.y || p.z() != this.origin.z) {
         return false;
      }

      int ph = (int)Math.round(p.dx());
      int age = Math.max(0, this.age);
      if (this.phase == PorteDesMancies.RITE) {
         if (ph == Portes.PORTE) {
            return false;
         }

         this.lire(p, age);
         return true;
      } else if (this.phase == PorteDesMancies.OUVERTE || this.phase == Portes.PORTE) {
         if (ph == Portes.PORTE) {
            this.nouvelle = age;
            return true;
         } else if (ph == Portes.DISSIPE) {
            this.phase = Portes.DISSIPE;
            this.debut = age;
            this.nouvelle = age;
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean durable() {
      return true;
   }

   // ------------------------------------------------------------ déroulement

   /** Part déjà dessinée par la mancie n° i, de 0 à 1. */
   private double avance(int i, double f) {
      return Math.clamp(f / PorteDesMancies.PAS - i, 0.0, 1.0);
   }

   /** Union des six mancies, à la fin du rituel. */
   private double union(double f) {
      return this.entre(f, 6.0 * PorteDesMancies.PAS, 0.98);
   }

   private double entre(double x, double a, double b) {
      return Math.clamp((x - a) / (b - a), 0.0, 1.0);
   }

   private Vec3 embleme(int i) {
      return auSol(this.o, PorteDesMancies.EMBLEME, HAUT + TAU * (i + 0.5) / 6.0);
   }

   /** Point du plan du portail : x en largeur, y en hauteur. */
   private Vec3 cadre(double x, double y) {
      return this.o.add(this.enZ ? 0.0 : x, y, this.enZ ? x : 0.0);
   }

   @Override
   public boolean tick() {
      int u = this.age - this.debut;
      if (this.phase == PorteDesMancies.RITE) {
         double f = Math.min(1.0, (double)u / this.duree);
         for (int i = 0; i < 6; i++) {
            double d = this.avance(i, f);
            if (d > 0.0 && d < 1.0) {
               Vec3 plume = auSol(this.o, PorteDesMancies.RAYON, HAUT + TAU * (i + d) / 6.0);
               this.glow(plume.add(this.jit(0.2)), CLAIR[i], 0.22, 0.95, 18, new Vec3(this.gauss() * 0.02, 0.06 + this.alea() * 0.06, this.gauss() * 0.02));
               this.rise(plume, VIF[i], 0.26, 0.06);
            }

            if (d > 0.4 && this.alea() < 0.4) {
               this.essence(i, auSol(this.embleme(i), 1.9 * Math.sqrt(this.alea()), this.angle()));
            }
         }

         double g = this.union(f);
         double part = PorteDesMancies.PAS * this.duree;
         double eveil = u % part - PorteDesMancies.EVEIL * part;
         double choc = u < 6.0 * part && eveil >= 0.0 && eveil < 16.0 ? 0.22 * (1.0 - eveil / 16.0) : 0.0;
         Ambiance.secouer(this.pres * Math.max(choc, 0.14 * g * g));
         if (choc > 0.0 && eveil < 1.0) {
            int i = (int)(u / part);
            this.gerbe(this.embleme(i).add(0.0, 1.0, 0.0), 40, VIF[i], 0.32, 0.4, 26.0, 0.5);
            this.crete(this.embleme(i), 2.1, 24, new int[]{VIF[i], CLAIR[i]}, 0.24, 24, 0.22);
         }

         this.orage(u, part, g);
         if (g > 0.0) {
            for (int k = 0; k < 2; k++) {
               int i = (int)(this.alea() * 6.0);
               Vec3 b = this.embleme(i).add(0.0, 0.3 + this.alea() * 2.0, 0.0);
               this.glow(b, VIF[i], 0.2, 0.9, 20, this.cadre(0.0, 3.0).subtract(b).scale(1.0 / 40.0));
            }

            this.glow(this.cadre((this.alea() - 0.5) * 5.0, this.alea() * 6.5), VOILE, 0.16, 0.8, 20, new Vec3(0.0, 0.03, 0.0));
         }

         return this.age - this.nouvelle < SILENCE + 20;
      }

      if (this.phase == Portes.PORTE) {
         this.vivre();
         return this.age - this.nouvelle < OUBLI;
      }

      if (this.phase == PorteDesMancies.OUVERTE && u >= ECLAT) {
         this.phase = Portes.PORTE;
         this.debut = this.age;
         this.nouvelle = this.age;
         return true;
      }

      if (this.phase == PorteDesMancies.OUVERTE) {
         Ambiance.secouer(this.pres * 0.85 * Math.pow(1.0 - this.entre(u, 0.0, 60.0), 2.0));
         if (u < 110) {
            this.rise(this.cadre((this.alea() - 0.5) * 6.0, 0.2), VOILE, 0.24, 0.1 + 0.12 * this.alea());
            this.glow(this.cadre((this.alea() - 0.5) * 4.0, 1.0 + this.alea() * 5.0), 0xD8B0FF, 0.14, 0.9, 24, new Vec3(this.gauss() * 0.05, 0.02, this.gauss() * 0.05));
         }
      }

      if (u == 0 && this.phase == PorteDesMancies.OUVERTE) {
         this.crete(this.o, 3.0, 70, VIF, 0.4, 40, 0.18, 0.5);
         this.gerbe(this.cadre(0.0, 3.0), 70, VOILE, 0.34, 0.5, 40.0, 0.1);
         for (int i = 0; i < 6; i++) {
            this.gerbe(this.cadre(0.0, 3.0), 16, VIF[i], 0.26, 0.45, 40.0, 0.2);
            for (int k = 0; k < 10; k++) {
               this.essence(i, auSol(this.embleme(i), 1.6 * this.alea(), this.angle(), this.alea()));
            }
         }
      } else if (u == 0) {
         for (int i = 0; i < 36; i++) {
            Vec3 b = this.phase == PorteDesMancies.BRISEE ? auSol(this.o, PorteDesMancies.RAYON * this.alea(), this.angle(), 0.2) : this.cadre((this.alea() - 0.5) * 6.0, this.alea() * 7.0);
            this.glow(b, i % 2 == 0 ? VOILE : VIF[i % 6], 0.2, 0.9, 30, new Vec3(this.gauss() * 0.03, -0.02 + this.alea() * 0.06, this.gauss() * 0.03));
         }
      }

      return this.phase == PorteDesMancies.OUVERTE || u < EXTINCTION;
   }

   /** Souffle de l'ouverture, tant que l'arche reste ouverte. */
   private void vivre() {
      Vec3 c = this.cadre(0.0, 3.0);
      for (int i = 0; i < 2; i++) {
         double q = this.angle();
         double r = 0.4 + 1.6 * this.alea();
         Vec3 b = this.cadre(Math.cos(q) * r, 3.0 + Math.sin(q) * r);
         this.glow(b, i == 0 ? VOILE : 0xD8B0FF, 0.14, 0.85, 22, c.subtract(b).scale(0.04));
      }

      if (this.alea() < 0.3) {
         this.un(ParticleTypes.REVERSE_PORTAL, this.cadre((this.alea() - 0.5) * 3.0, 1.6 + 2.8 * this.alea()));
      }
   }

   private void orage(int u, double part, double g) {
      if (this.age % 4 == 0) {
         double l = u - (5.0 + PorteDesMancies.EVEIL) * part;
         this.arcs = new ArrayList<>();
         if (l > 0.0 && g < 0.6) {
            Vec3 m = this.embleme(5);
            Vec3 c = m.add(0.0, 4.6 * sortir(l / 30.0), 0.0);
            this.arcs.add(this.eclair(c, auSol(m, 2.2, this.angle()), 7, 0.25, false));
            this.arcs.add(this.eclair(c, auSol(m, 2.2, this.angle()), 7, 0.25, false));
            this.arcs.add(this.eclair(auSol(m, 2.0, this.angle(), CIEL), c, 10, 0.5, false));
         }

         if (g > 0.3) {
            // Le ciel frappe le cadre qui se monte.
            this.arcs.add(this.eclair(auSol(this.o, 5.0, this.angle(), CIEL), this.cadre((this.alea() - 0.5) * 5.0, 6.6), 12, 0.6, false));
            this.arcs.add(this.eclair(this.cadre(-2.5, 0.5 + 6.0 * this.alea()), this.cadre(2.5, 0.5 + 6.0 * this.alea()), 8, 0.3, false));
         }
      }
   }

   /** Particule propre à la mancie n° i. */
   private void essence(int i, Vec3 b) {
      if (i == 0) {
         this.un(ParticleTypes.FLAME, b, new Vec3(0.0, 0.05, 0.0));
      } else if (i == 1) {
         this.un(ParticleTypes.END_ROD, b, new Vec3(0.0, 0.05, 0.0));
      } else if (i == 2) {
         this.un(SANG, b.add(0.0, 0.8 * this.alea(), 0.0));
      } else if (i == 3) {
         this.un(ParticleTypes.WITCH, b.add(0.0, 0.8 * this.alea(), 0.0));
      } else if (i == 4) {
         this.un(ParticleTypes.SNOWFLAKE, b.add(0.0, 1.5, 0.0), new Vec3(0.0, -0.03, 0.0));
      } else {
         this.un(ParticleTypes.SMOKE, b, new Vec3(0.0, 0.05, 0.0));
         this.spark(b.add(0.0, 0.6 * this.alea(), 0.0), 0xFF5040, 0.14, 10);
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double u = Math.max(0.0, t - this.debut);
      this.pres = 1.0 - this.entre(p.loin(this.o), 45.0, 80.0);
      if (this.phase == Portes.DISSIPE) {
         double a = Math.clamp(1.0 - u / EXTINCTION, 0.0, 1.0);
         this.arche(p, t, 1.0 - 0.6 * sortir(u / EXTINCTION), a * (0.7 + 0.3 * Math.sin(t * 2.6)));
         for (int i = 0; i < 6; i++) {
            this.ondeAuSol(p, this.o, u - 3.0 * i, 20.0, 6.0, 0.3, VIF[i], 0.9);
         }

         return;
      }

      if (this.phase == Portes.PORTE) {
         this.arche(p, t, 1.0, (1.0 - this.entre(t - this.nouvelle, OUBLI - 20, OUBLI)) * Math.min(1.0, 0.4 + u / 10.0));
         return;
      }

      double f = this.phase == PorteDesMancies.RITE ? Math.min(1.0, u / this.duree) : 1.0;
      double a = 1.0 - this.entre(t - this.nouvelle, SILENCE, SILENCE + 20);
      if (this.phase == PorteDesMancies.OUVERTE) {
         a = 1.0 - this.entre(u, 50.0, ECLAT);
      } else if (this.phase == PorteDesMancies.BRISEE) {
         a = Math.clamp(1.0 - u / EXTINCTION, 0.0, 1.0) * (0.65 + 0.35 * Math.sin(t * 2.6));
      }

      if (a <= 0.0) {
         return;
      }

      double g = this.phase == PorteDesMancies.BRISEE ? 0.0 : this.union(f);
      double nuit = this.phase == PorteDesMancies.RITE ? this.entre(f, 0.0, 0.65) : a;
      p.voile(0x05010C, 0.62 * nuit * this.pres * Math.min(1.0, a));
      if (this.phase != PorteDesMancies.BRISEE) {
         this.ciel(p, t, f, a, g, this.phase == PorteDesMancies.OUVERTE ? u : 0.0);
      }

      for (int i = 0; i < 6; i++) {
         double d = this.avance(i, f);
         if (d > 0.0) {
            // Âge de cette part : l'emblème pousse à son tour, puis continue de tourner.
            double l = this.phase == PorteDesMancies.RITE ? u - i * PorteDesMancies.PAS * this.duree : t;
            this.secteur(p, i, l, d, a, g);
         }
      }

      if (g > 0.0) {
         this.unir(p, t, a, g);
      }

      if (this.phase == PorteDesMancies.RITE) {
         for (int i = 0; i < 6; i++) {
            double l = u - (i + PorteDesMancies.EVEIL) * PorteDesMancies.PAS * this.duree;
            if (l > 0.0) {
               this.element(p, i, l, a, g);
            }
         }

         foudre(p, this.arcs, 0xFF2030, 0xFFE8F0, a * (1.0 - this.entre((t + 4.0 - this.debut) % 4.0, 1.5, 4.0)), 1.7);
         this.arche(p, t, g, a * Math.min(1.0, 4.0 * g));
      } else if (this.phase == PorteDesMancies.OUVERTE) {
         this.ouverture(p, u, a);
         this.arche(p, t, 1.0, 1.0);
      } else {
         this.arche(p, t, 1.0 - sortir(u / EXTINCTION), Math.clamp(1.6 - 1.6 * u / EXTINCTION, 0.0, 1.0));
      }
   }

   /** Part du cercle dessinée par une mancie. l : son âge ; d : part tracée. */
   private void secteur(Pinceau p, int i, double l, double d, double a, double g) {
      double r = PorteDesMancies.RAYON;
      double q = HAUT + TAU * i / 6.0;
      double fin = q + TAU / 6.0 * d;
      int n = 10;
      for (int k = 0; k < n * d; k++) {
         // Sol assombri : en plein jour, les traits gardent leur couleur.
         Vec3 b = auSol(this.o, r * 1.03, q + TAU / 6.0 * k / n, -0.02);
         Vec3 c = auSol(this.o, r * 1.03, q + TAU / 6.0 * (k + 1) / n, -0.02);
         p.tri(this.o.add(0.0, -0.02, 0.0), b, c, 0x08040C, 0.35 * a, 0.6 * a, 0.6 * a);
      }

      p.arc(this.o, r, 0.17, VIF[i], a, q, fin);
      p.arc(this.o, r, 0.06, CLAIR[i], a, q, fin);
      p.arc(this.o, r * 0.94, 0.05, VIF[i], 0.9 * a, q, fin);
      p.arc(this.o, r * 1.06, 0.06, VIF[i], 0.7 * a, q, fin);
      for (int k = 0; k < 12 * d; k++) {
         double s = q + TAU / 6.0 * (k + 0.5) / 12.0;
         double h = k % 3 == 0 ? 0.55 : 0.28;
         p.ligne(new Vec3[]{auSol(this.o, r * 1.08, s), auSol(this.o, r * 1.08 + h, s)}, 0.07, VIF[i], a, SOL, 0.0, 0.01);
      }

      Vec3 m = this.embleme(i);
      double e = this.entre(d, 0.12, 0.35);
      if (e > 0.0) {
         p.arc(m, 2.05, 0.09, VIF[i], a, HAUT, HAUT + TAU * e);
         p.arc(m, 2.05, 0.03, CLAIR[i], a, HAUT, HAUT + TAU * e);
         this.signe(p, i, m, l - 0.12 * PorteDesMancies.PAS * this.duree, a);
      }

      double c = this.entre(d, 0.35, 0.95);
      if (c > 0.0) {
         // Une branche de la grande étoile part de l'emblème et rejoint celui d'en face.
         Vec3 v = this.embleme(i + 2).subtract(m).normalize();
         Vec3 b = m.add(v.scale(2.05));
         Vec3 z = b.lerp(this.embleme(i + 2).subtract(v.scale(2.05)), c);
         Vec3[] branche = {b, z};
         p.ligne(branche, 0.12, VIF[i], a, SOL);
         p.ligne(branche, 0.04, CLAIR[i], a, SOL);
         p.arc(this.o, 3.05, 0.07, VIF[i], a, q, q + TAU / 6.0 * c);
         p.mur(m, 1.95, (1.2 + 3.5 * g) * sortir(c) * (1.0 + 0.12 * Math.sin(l * 0.15 + i)), VIF[i], (0.35 + 0.25 * g) * a, 28);
      }
   }

   private void signe(Pinceau p, int i, Vec3 m, double l, double a) {
      if (i == 0) {
         Cercles.feu(p, m, l, a);
      } else if (i == 1) {
         Cercles.soleil(p, m, l, a);
      } else if (i == 2) {
         Cercles.sang(p, m, l, a, 1.2, 30.0);
      } else if (i == 3) {
         Cercles.lune(p, m, l, a);
      } else if (i == 4) {
         Cercles.glace(p, m, l, a);
      } else {
         Cercles.foudre(p, m, l, a);
      }
   }

   /** Les six couleurs quittent leurs emblèmes et s'enroulent jusqu'au cœur du portail. */
   private void unir(Pinceau p, double t, double a, double g) {
      Vec3 coeur = this.cadre(0.0, 3.0);
      for (int i = 0; i < 6; i++) {
         Vec3[] z = new Vec3[33];
         for (int k = 0; k < 33; k++) {
            double c = Math.min(1.0, 1.5 * g) * k / 32.0;
            z[k] = auSol(this.o, PorteDesMancies.EMBLEME * (1.0 - c), HAUT + TAU * (i + 0.5) / 6.0 + 4.0 * c + 0.12 * Math.sin(t * 0.12 + i), 3.6 + 1.6 * Math.sin(c * Math.PI) * Math.sin(t * 0.05 + i * 2.0));
         }

         p.ligne(z, 0.2, VIF[i], 0.8 * a, null);
         p.ligne(z, 0.06, CLAIR[i], a, null);
         p.disque(z[(int)(t * 0.8 + i * 5) % 33], 0.38, CLAIR[i], 0.9 * a);
         p.arc(this.o, 2.75 - 0.32 * i, 0.05, VIF[i], a * g, t * 0.03 * (i % 2 == 0 ? 1 : -1), t * 0.03 * (i % 2 == 0 ? 1 : -1) + TAU * g);
      }

      for (int i = 0; i < 3; i++) {
         // Sphère armillaire autour du portail.
         double q = t * (0.05 + 0.02 * i) + i * 2.1;
         Vec3 x = new Vec3(Math.cos(q), 0.0, Math.sin(q));
         Vec3 z = new Vec3(-Math.sin(q) * Math.cos(q * 0.7), Math.sin(q * 0.7), Math.cos(q) * Math.cos(q * 0.7));
         p.arc(coeur, 4.7 + 0.35 * i, 0.13, VIF[2 * i], 0.9 * a * g, 0.0, TAU * g, x, z);
         p.arc(coeur, 4.7 + 0.35 * i, 0.04, CLAIR[2 * i + 1], a * g, 0.0, TAU * g, x, z);
      }

      double cri = this.entre(g, 0.85, 1.0);
      p.disque(coeur, 0.8 + 1.6 * g + 2.6 * cri + 0.15 * Math.sin(t * 0.6), VOILE, 0.7 * a * g);
      p.disque(coeur, 0.5 * g + 1.1 * cri * (0.8 + 0.2 * Math.sin(t * 2.0)), 0xFFFFFF, a * g);
   }

   // ------------------------------------------------------------ arche

   /**
    * Arche gothique de la porte : montants de métal sombre, ouverture ronde en tourbillon, cristal d'améthyste
    * suspendu dans deux anneaux d'or. m : part montée, du bas vers le haut ; a : opacité.
    */
   private void arche(Pinceau p, double t, double m, double a) {
      if (a <= 0.0 || m <= 0.0) {
         return;
      }

      this.pinceau = p;
      this.montee = -2.05 + 6.6 * m;
      this.clarte = a;
      this.m = new Matrix4d();
      this.pile.clear();
      double temps = t * 0.035;
      this.montants();
      this.reliefs(temps);
      double ouvert = this.entre(m, 0.55, 0.85);
      if (ouvert > 0.0) {
         this.clarte = a * ouvert;
         this.ouvertureRonde(temps);
         this.voileOuverture(t, a * ouvert);
      }

      double cristal = this.entre(m, 0.8, 1.0);
      if (cristal > 0.0) {
         this.clarte = a * cristal;
         this.cristal(temps);
      }

      this.pinceau = null;
   }

   private void pousser() {
      this.pile.push(new Matrix4d(this.m));
   }

   private void reprendre() {
      this.m = this.pile.pop();
   }

   /** Point de l'arche vers le monde : x en largeur, y en hauteur, z en épaisseur. */
   private Vec3 monde(Vector3d v) {
      double x = v.x * ECHELLE;
      double z = v.z * ECHELLE;
      return this.o.add(this.enZ ? z : x, ARCHE + v.y * ECHELLE, this.enZ ? x : z);
   }

   private void seg(double x1, double y1, double z1, double x2, double y2, double z2, double r, double g, double b) {
      Vector3d a = this.m.transformPosition(new Vector3d(x1, y1, z1));
      Vector3d c = this.m.transformPosition(new Vector3d(x2, y2, z2));
      if (Math.max(a.y, c.y) > this.montee) {
         return;
      }

      int rgb = (int)(Math.clamp(r, 0.0, 1.0) * 255.0) << 16 | (int)(Math.clamp(g, 0.0, 1.0) * 255.0) << 8 | (int)(Math.clamp(b, 0.0, 1.0) * 255.0);
      Vec3 d = this.monde(a);
      Vec3 e = this.monde(c);
      if (Math.max(r, Math.max(g, b)) < 0.45) {
         // Pierre et métal sombres : surfaces pleines, visibles même en plein jour.
         this.pinceau.os(d, e, 0.075, 0.075, rgb, 0.95 * this.clarte);
      } else {
         this.pinceau.trait(d, e, 0.075, rgb, 0.55 * this.clarte, 0.55 * this.clarte, 0.075);
         this.pinceau.trait(d, e, 0.025, 0xFFFFFF, 0.35 * this.clarte, 0.35 * this.clarte, 0.025);
      }
   }

   private void montants() {
      for (double x : new double[]{-1.72, 1.72}) {
         double s = Math.signum(x);
         this.seg(x, -1.95, 0.0, x, 1.35, 0.0, 0.12, 0.10, 0.16);
         this.seg(x + s * 0.13, -1.82, 0.04, x + s * 0.13, 1.28, 0.04, 0.34, 0.22, 0.39);
         this.seg(x, -1.95, 0.0, x + s * 0.18, -1.76, 0.0, 0.62, 0.38, 0.68);
         for (int y = -1; y <= 1; y++) {
            this.seg(x - 0.12, y * 0.82, -0.04, x + 0.12, y * 0.82, -0.04, 0.72, 0.35, 0.68);
         }

         this.seg(x, 1.35, 0.0, x, 1.67, 0.0, 0.58, 0.31, 0.64);
         this.seg(x, 1.67, 0.0, x - s * 0.19, 1.42, 0.0, 0.58, 0.31, 0.64);
         this.seg(x, 1.67, 0.0, x + s * 0.19, 1.42, 0.0, 0.58, 0.31, 0.64);
         for (double y : new double[]{-0.95, 0.0, 0.95}) {
            this.seg(x, y + 0.18, -0.07, x + 0.12, y, -0.07, 0.95, 0.28, 0.78);
            this.seg(x + 0.12, y, -0.07, x, y - 0.18, -0.07, 0.95, 0.28, 0.78);
            this.seg(x, y - 0.18, -0.07, x - 0.12, y, -0.07, 0.95, 0.28, 0.78);
            this.seg(x - 0.12, y, -0.07, x, y + 0.18, -0.07, 0.95, 0.28, 0.78);
         }
      }

      for (int i = 0; i < 48; i++) {
         double a0 = Math.PI * i / 48.0;
         double a1 = Math.PI * (i + 1) / 48.0;
         double x0 = Math.cos(a0) * 1.72;
         double y0 = 1.25 + Math.sin(a0) * 0.78;
         double x1 = Math.cos(a1) * 1.72;
         double y1 = 1.25 + Math.sin(a1) * 0.78;
         this.seg(x0, y0, 0.0, x1, y1, 0.0, 0.16, 0.11, 0.19);
         this.seg(x0 * 0.91, y0 - 0.12, 0.035, x1 * 0.91, y1 - 0.12, 0.035, 0.70, 0.31, 0.66);
      }

      for (double y : new double[]{-1.94, -1.78, 1.26}) {
         this.seg(-1.78, y, 0.0, 1.78, y, 0.0, 0.22, 0.16, 0.25);
      }
   }

   /** Épaisseur de l'arche : arcs avant et arrière, contreforts, socle, chaînes et runes flottantes. */
   private void reliefs(double temps) {
      for (double z : new double[]{-0.24, 0.28}) {
         for (int i = 0; i < 64; i++) {
            double a0 = Math.PI * i / 64.0;
            double a1 = Math.PI * (i + 1) / 64.0;
            this.seg(Math.cos(a0) * 1.58, 0.08 + Math.sin(a0) * 1.58, z, Math.cos(a1) * 1.58, 0.08 + Math.sin(a1) * 1.58, z, 0.24, 0.17, 0.29);
         }
      }

      for (double s : new double[]{-1.0, 1.0}) {
         double x = s * 1.78;
         for (double z : new double[]{-0.34, 0.34}) {
            this.seg(x, -1.82, z, x, 1.22, z, 0.19, 0.14, 0.22);
            this.seg(x - s * 0.18, -1.72, z, x - s * 0.18, 1.12, z, 0.42, 0.29, 0.43);
         }

         for (double y : new double[]{-0.95, -0.05, 0.85}) {
            this.seg(s * 1.55, y, -0.42, s * 2.02, y, -0.42, 0.31, 0.22, 0.35);
            this.seg(s * 2.02, y, -0.42, s * 2.02, y + 0.16, -0.42, 0.95, 0.62, 0.22);
         }

         this.seg(s * 1.78, 1.0, 0.0, s * 2.12, 1.48, 0.0, 0.38, 0.25, 0.42);
         this.seg(s * 2.12, 1.48, 0.0, s * 1.94, 1.12, 0.0, 0.72, 0.48, 0.18);
         this.seg(s * 2.12, 1.48, 0.0, s * 2.30, 1.12, 0.0, 0.72, 0.48, 0.18);
      }

      for (double z : new double[]{-0.46, 0.38}) {
         this.seg(-2.08, -1.98, z, 2.08, -1.98, z, 0.24, 0.18, 0.27);
         this.seg(-1.92, -1.78, z, 1.92, -1.78, z, 0.55, 0.38, 0.18);
      }

      for (double x : new double[]{-1.92, 1.92}) {
         for (double z : new double[]{-0.46, 0.38}) {
            this.seg(x - 0.10, -1.88, z, x, -1.76, z, 0.95, 0.68, 0.24);
            this.seg(x, -1.76, z, x + 0.10, -1.88, z, 0.95, 0.68, 0.24);
         }
      }

      for (int s = -1; s <= 1; s += 2) {
         double lx = s * 1.18;
         double ly = 2.02;
         for (int i = 1; i <= 12; i++) {
            double k = i / 12.0;
            double x = s * (1.18 + (0.62 - 1.18) * k);
            double y = 2.02 + (3.02 - 2.02) * k + Math.sin(temps * 2.0 + i * 0.8) * 0.025;
            this.seg(lx, ly, -0.08, x, y, -0.08, 0.78, 0.48, 0.16);
            lx = x;
            ly = y;
         }
      }

      for (int i = 0; i < 8; i++) {
         double q = temps * 0.24 + i * Math.PI / 4.0;
         double x = Math.cos(q) * 2.28;
         double y = Math.sin(q) * 1.82 - 0.1;
         double r = 0.55 * (0.65 + 0.35 * Math.sin(temps * 3.0 + i));
         this.seg(x - 0.07, y, -0.52, x, y + 0.10, -0.52, r, 0.28, 1.0);
         this.seg(x, y + 0.10, -0.52, x + 0.07, y, -0.52, r, 0.28, 1.0);
         this.seg(x + 0.07, y, -0.52, x, y - 0.10, -0.52, r, 0.28, 1.0);
         this.seg(x, y - 0.10, -0.52, x - 0.07, y, -0.52, r, 0.28, 1.0);
      }
   }

   /** Ouverture ronde : anneaux qui tournent en sens contraires, trois bras de tourbillon, fissures d'énergie. */
   private void ouvertureRonde(double temps) {
      this.pousser();
      this.m.translate(0.0, -0.12, -0.12);
      for (int anneau = 0; anneau < 4; anneau++) {
         double r = 1.34 - anneau * 0.19;
         double tour = temps * (anneau % 2 == 0 ? 1.0 : -1.25) + anneau * 0.8;
         boolean pair = anneau % 2 == 0;
         for (int i = 0; i < 96; i++) {
            double a0 = TAU * i / 96.0 + tour;
            double a1 = TAU * (i + 1) / 96.0 + tour;
            this.seg(Math.cos(a0) * r, Math.sin(a0) * r, -0.04, Math.cos(a1) * r, Math.sin(a1) * r, -0.04, pair ? 0.88 : 0.38, pair ? 0.22 : 0.68, pair ? 0.95 : 1.0);
         }
      }

      for (int bras = 0; bras < 3; bras++) {
         double px = 0.0;
         double py = 0.0;
         for (int i = 0; i <= 100; i++) {
            double k = i / 100.0;
            double q = k * Math.PI * 5.0 + temps * 2.1 + bras * TAU / 3.0;
            double r = 0.08 + k * 1.12;
            double x = Math.cos(q) * r;
            double y = Math.sin(q) * r;
            if (i > 0) {
               this.seg(px, py, -0.045, x, y, -0.045, 0.88, 0.28 + 0.25 * k, 1.0);
            }

            px = x;
            py = y;
         }
      }

      for (int i = 0; i < 12; i++) {
         double q = i * Math.PI / 6.0 + temps * 0.7;
         double r0 = 0.92 + 0.12 * Math.sin(temps * 5.0 + i);
         this.seg(Math.cos(q) * r0, Math.sin(q) * r0, -0.08, Math.cos(q + 0.08) * 1.28, Math.sin(q + 0.08) * 1.28, -0.08, 0.22, 0.78, 1.0);
      }

      this.reprendre();
   }

   /** Voile violet tendu dans l'ouverture. */
   private void voileOuverture(double t, double a) {
      Vec3 c = this.monde(new Vector3d(0.0, -0.12, -0.12));
      int n = 32;
      for (int i = 0; i < n; i++) {
         double q0 = TAU * i / n;
         double q1 = TAU * (i + 1) / n;
         Vec3 d = this.monde(new Vector3d(Math.cos(q0) * 1.34, -0.12 + Math.sin(q0) * 1.34, -0.12));
         Vec3 e = this.monde(new Vector3d(Math.cos(q1) * 1.34, -0.12 + Math.sin(q1) * 1.34, -0.12));
         double v = 0.32 * a;
         this.pinceau.tri(c, d, e, 0x3A1466, v, v * (0.5 + 0.5 * Math.sin(3.0 * q0 - t * 0.2)), v * (0.5 + 0.5 * Math.sin(3.0 * q1 - t * 0.2)));
      }

      this.pinceau.disque(c, 1.2 + 0.1 * Math.sin(t * 0.3), VOILE, 0.35 * a);
   }

   /** Cristal à facettes suspendu, ses éclats, deux anneaux d'or inclinés, un halo et quatre satellites. */
   private void cristal(double temps) {
      this.pousser();
      this.m.translate(0.0, 3.28 + Math.sin(temps * 1.4) * 0.10, -0.02);
      this.m.rotateY(temps * 0.35);
      double[][] tour = new double[8][];
      for (int i = 0; i < 8; i++) {
         double q = i * Math.PI / 4.0;
         tour[i] = new double[]{Math.cos(q) * 0.43, Math.sin(q) * 0.43};
      }

      for (int i = 0; i < 8; i++) {
         int n = (i + 1) % 8;
         this.seg(0.0, 1.05, 0.0, tour[i][0], 0.0, tour[i][1], 0.72, 0.36, 1.0);
         this.seg(tour[i][0], 0.0, tour[i][1], 0.0, -1.05, 0.0, 0.42, 0.18, 0.82);
         this.seg(tour[i][0], 0.0, tour[i][1], tour[n][0], 0.0, tour[n][1], 0.92, 0.62, 1.0);
         this.seg(tour[i][0], 0.0, tour[i][1], tour[i][0] * 0.42, 0.58, tour[i][1] * 0.42, 0.92, 0.72, 1.0);
         this.seg(tour[i][0], 0.0, tour[i][1], tour[i][0] * 0.42, -0.58, tour[i][1] * 0.42, 0.52, 0.28, 0.92);
      }

      for (double s : new double[]{-1.0, 1.0}) {
         this.seg(s * 0.24, 0.25, 0.0, s * 0.78, 0.62, 0.0, 0.85, 0.45, 1.0);
         this.seg(s * 0.78, 0.62, 0.0, s * 0.72, -0.12, 0.0, 0.65, 0.30, 0.96);
         this.seg(s * 0.72, -0.12, 0.0, s * 0.24, 0.25, 0.0, 0.75, 0.38, 1.0);
      }

      this.anneauDor(0.86, temps * 1.15, 0.92, 0.0);
      this.anneauDor(0.98, -temps * 0.82, 0.0, 0.92);
      this.anneauDor(1.16, temps * 0.28, 0.18, 0.18);
      for (int i = 0; i < 4; i++) {
         double q = temps * 0.42 + i * Math.PI / 2.0;
         double x = Math.cos(q) * 1.28;
         double z = Math.sin(q) * 1.28;
         double y = Math.sin(temps * 1.3 + i) * 0.12;
         this.seg(x, y + 0.22, z, x + 0.12, y, z, 0.72, 0.34, 1.0);
         this.seg(x + 0.12, y, z, x, y - 0.22, z, 0.92, 0.58, 1.0);
         this.seg(x, y - 0.22, z, x - 0.12, y, z, 0.62, 0.28, 0.92);
         this.seg(x - 0.12, y, z, x, y + 0.22, z, 0.92, 0.58, 1.0);
      }

      this.reprendre();
   }

   private void anneauDor(double r, double tour, double penteX, double penteZ) {
      this.pousser();
      this.m.rotateY(tour);
      this.m.rotateX(penteX);
      this.m.rotateZ(penteZ);
      for (int i = 0; i < 64; i++) {
         double a0 = TAU * i / 64.0;
         double a1 = TAU * (i + 1) / 64.0;
         this.seg(Math.cos(a0) * r, 0.0, Math.sin(a0) * r, Math.cos(a1) * r, 0.0, Math.sin(a1) * r, 1.0, 0.72, 0.20);
      }

      this.reprendre();
   }

   // ------------------------------------------------------------ éléments

   /** Élément de la mancie n° i, dressé au-dessus de son emblème. l : son âge ; g : union, qui l'aspire. */
   private void element(Pinceau p, int i, double l, double a, double g) {
      Vec3 m = this.embleme(i);
      if (l < 24.0) {
         // Le ciel frappe l'emblème, l'élément en sort.
         double f = 1.0 - l / 24.0;
         p.mur(m, 1.5, CIEL * sortir(l / 4.0), VIF[i], 0.8 * f * a, 24);
         p.mur(m, 0.6, CIEL * sortir(l / 3.0), CLAIR[i], 0.9 * f * a, 16);
         p.disque(m.add(0.0, 1.5, 0.0), 3.5 * sortir(l / 8.0), CLAIR[i], f * f * a);
         this.ondeAuSol(p, m, l, 24.0, 8.0, 0.55, VIF[i], a);
      }

      double k = sortir(l / 30.0) * (1.0 - this.entre(g, 0.2, 0.7));
      if (k > 0.0) {
         if (i == 0) {
            this.tornade(p, m, l, k, a);
         } else if (i == 1) {
            this.astre(p, m.add(0.0, 4.2 * k, 0.0), l, k, a);
         } else if (i == 2) {
            this.coeurDeSang(p, m, l, k, a);
         } else if (i == 3) {
            this.croissantDeLune(p, m.add(0.0, 4.4 * k, 0.0), l, k, a);
         } else if (i == 4) {
            this.glacier(p, m, l, k, a);
         } else {
            this.tempete(p, m.add(0.0, 4.6 * k, 0.0), l, k, a);
         }
      }
   }

   private void tornade(Pinceau p, Vec3 m, double l, double k, double a) {
      for (int b = 0; b < 7; b++) {
         Vec3[] z = new Vec3[23];
         for (int j = 0; j < 23; j++) {
            double c = j / 22.0;
            double r = (0.3 + 1.7 * Math.pow(c, 1.4)) * k;
            double sway = 0.35 * c * Math.sin(l * 0.09 + c * 3.0);
            z[j] = auSol(m.add(sway, 0.0, 0.0), r, TAU * b / 7.0 + c * 5.5 - l * 0.32, 0.1 + 5.6 * c * k);
         }

         p.ligne(z, 0.22, b % 2 == 0 ? 0xFF5A08 : 0xFF9A20, 0.85 * a, null, 0.15 * a, 0.5);
         if (b % 2 == 0) {
            p.ligne(z, 0.06, 0xFFF0C0, a, null, 0.2 * a, 0.12);
         }
      }

      p.disque(m.add(0.0, 0.8 * k, 0.0), 1.3 * k, 0xFF8A20, 0.8 * a);
   }

   private void astre(Pinceau p, Vec3 c, double l, double k, double a) {
      Vec3[] x = p.axes(c);
      for (int j = 0; j < 16; j++) {
         double q = l * 0.02 + TAU * j / 16.0;
         Vec3 d = x[0].scale(Math.cos(q)).add(x[1].scale(Math.sin(q)));
         double r = (j % 2 == 0 ? 2.9 : 2.0) + 0.25 * Math.sin(l * 0.2 + j * 2.0);
         p.trait(c.add(d.scale(1.05 * k)), c.add(d.scale(r * k)), 0.17 * k, 0xFFB830, a, 0.0, 0.02);
      }

      for (int j = 0; j < 2; j++) {
         double q = l * 0.05 + j * 1.6;
         Vec3 u = new Vec3(Math.cos(q), 0.0, Math.sin(q));
         p.arc(c, (1.7 + 0.3 * j) * k, 0.07, 0xFFD878, 0.9 * a, 0.0, TAU, u, new Vec3(-Math.sin(q) * 0.5, 0.86, Math.cos(q) * 0.5));
      }

      p.disque(c, 2.6 * k, 0xF08A28, 0.6 * a);
      p.disque(c, 1.35 * k, 0xFFC850, a);
      p.disque(c, 0.9 * k, 0xFFFFFF, a);
   }

   private void coeurDeSang(Pinceau p, Vec3 m, double l, double k, double a) {
      double x = l * 0.045 % 1.0;
      double bat = Math.exp(-90.0 * (x - 0.1) * (x - 0.1)) + 0.6 * Math.exp(-120.0 * (x - 0.32) * (x - 0.32));
      Vec3 c = m.add(0.0, 3.7 * k, 0.0);
      for (int b = 0; b < 7; b++) {
         Vec3[] z = new Vec3[13];
         for (int j = 0; j < 13; j++) {
            double s = j / 12.0;
            z[j] = auSol(m, 1.9 * (1.0 - s * s) * k, TAU * b / 7.0 + 1.6 * s + 0.12 * Math.sin(l * 0.1 + b + 4.0 * s), 3.5 * Math.sin(s * Math.PI / 2.0) * k);
         }

         for (int j = 0; j < 12; j++) {
            p.os(z[j], z[j + 1], 0.13 - 0.005 * j, 0.125 - 0.005 * j, 0x5A0008, 0.95 * a);
         }

         p.ligne(z, 0.09, 0xE01028, 0.8 * a, null);
         p.disque(z[(int)(l * 0.35 + b * 3) % 13], 0.3, 0xFF4058, 0.9 * a);
      }

      for (int j = 0; j < 12; j++) {
         double q = TAU * j / 12.0 + l * 0.05;
         p.disque(auSol(c, (1.9 + 0.3 * bat) * k, q, 0.5 * Math.sin(3.0 * q + l * 0.08)), 0.17, 0xFF2038, a);
      }

      p.disque(c, (1.9 + 0.7 * bat) * k, 0xD00820, 0.8 * a);
      p.disque(c, (1.0 + 0.35 * bat) * k, 0xFF3048, a);
      p.disque(c, (0.35 + 0.25 * bat) * k, 0xFFD0D8, a);
   }

   private void croissantDeLune(Pinceau p, Vec3 c, double l, double k, double a) {
      Vec3[] x = p.axes(c);
      double q = 0.6 + 0.12 * Math.sin(l * 0.04);
      Vec3 u = x[0].scale(Math.cos(q)).add(x[1].scale(Math.sin(q)));
      Vec3 z = x[1].scale(Math.cos(q)).subtract(x[0].scale(Math.sin(q)));
      p.disque(c, 2.9 * k, 0x7A40FF, 0.6 * a);
      p.croissant(c.add(z.scale(0.8 * k)), u, z, 1.65 * k, 1.05 * k, 0xE4DCFF, a);
      p.croissant(c.add(z.scale(0.8 * k)), u, z, 1.65 * k, 0.5 * k, 0xFFFFFF, a);
      Vec3[] ciel = new Vec3[10];
      for (int j = 0; j < 10; j++) {
         ciel[j] = auSol(c, 2.4 * k, TAU * j / 9.0 - l * 0.03, 0.9 * Math.sin(j % 9 * 2.4) * k);
      }

      p.ligne(ciel, 0.05, 0x3AA8FF, 0.8 * a, null);
      for (int j = 0; j < 9; j++) {
         double b = 0.9 + 0.4 * Math.sin(l * 0.3 + j * 2.0);
         p.disque(ciel[j], 0.34 * b, j % 2 == 0 ? 0x3AA8FF : 0xA070FF, a);
         p.disque(ciel[j], 0.11 * b, 0xFFFFFF, a);
      }
   }

   private void glacier(Pinceau p, Vec3 m, double l, double k, double a) {
      double fond = this.entre(k, 0.0, 1.0);
      for (int j = 0; j < 14; j++) {
         double s = sortir((l - 1.5 * j) / 9.0) * fond;
         if (s > 0.0) {
            double r = j == 0 ? 0.0 : j < 6 ? 0.75 : 1.6;
            double h = j == 0 ? 5.4 : j < 6 ? 3.6 + 0.35 * (j % 3) : 1.9 + 0.3 * (j % 4);
            Vec3 b = auSol(m, r, j * 2.4);
            p.cristal(b, auSol(SOL, 0.2 * r, j * 2.4).normalize(), h * s, j == 0 ? 0.6 : 0.4, a);
         }
      }

      double y = l * 0.03 % 1.0;
      p.arc(m.add(0.0, 5.0 * y * k, 0.0), (2.0 - 1.5 * y) * k, 0.09, 0x90D8FF, a * Math.sin(Math.PI * y));
      p.disque(m.add(0.0, 5.2 * k, 0.0), 0.9 * k, 0xE0F6FF, 0.8 * a);
      p.disque(m.add(0.0, 2.0 * k, 0.0), 2.6 * k, 0x2868C8, 0.45 * a);
   }

   private void tempete(Pinceau p, Vec3 c, double l, double k, double a) {
      double n = 0.85 + 0.15 * Math.sin(l * 1.7);
      for (int j = 0; j < 3; j++) {
         double q = l * (0.11 + 0.03 * j) + j * 2.0;
         Vec3 u = new Vec3(Math.cos(q), 0.35, Math.sin(q)).normalize();
         Vec3 z = u.cross(new Vec3(0.3 * j, 1.0, 0.2)).normalize();
         p.arc(c, (1.5 + 0.35 * j) * k, 0.1, 0xE01020, a, q, q + 4.2, u, z);
         p.arc(c, (1.5 + 0.35 * j) * k, 0.03, 0xFFD0C8, a, q, q + 4.2, u, z);
      }

      p.disque(c, 2.7 * k * n, 0xA00818, 0.7 * a);
      p.disque(c, 1.2 * k * n, 0xFF2030, a);
      p.disque(c, 0.55 * k * n, 0xFFFFFF, a);
   }

   /** Second cercle, dans le ciel : il s'allume part après part, puis descend en entonnoir vers le portail. */
   private void ciel(Pinceau p, double t, double f, double a, double g, double eclate) {
      double large = 1.0 + 1.6 * sortir(eclate / 40.0);
      Vec3 c = this.o.add(0.0, CIEL, 0.0);
      double tour = t * 0.006 + 0.03 * eclate;
      double noir = 0.75 * a * this.entre(f, 0.05, 0.65);
      for (int i = 0; i < 24; i++) {
         p.tri(c, auSol(c, 15.0 * large, TAU * i / 24.0), auSol(c, 15.0 * large, TAU * (i + 1) / 24.0), 0x07020E, noir, 0.0, 0.0);
      }

      for (int i = 0; i < 6; i++) {
         double d = this.avance(i, f);
         if (d > 0.0) {
            double q = HAUT + TAU * i / 6.0 - tour;
            double r = 11.0 * large;
            p.arc(c, r, 0.28, VIF[i], a, q, q + TAU / 6.0 * d);
            p.arc(c, r, 0.09, CLAIR[i], a, q, q + TAU / 6.0 * d);
            p.arc(c, r * 0.72, 0.14, VIF[i], 0.8 * a, q, q + TAU / 6.0 * d);
            Vec3 b = auSol(c, r, q);
            Vec3[] branche = {b, b.lerp(auSol(c, r, q + TAU / 3.0), d)};
            p.ligne(branche, 0.2, VIF[i], 0.9 * a, SOL);
            p.ligne(branche, 0.06, CLAIR[i], a, SOL);
            Vec3[] bras = new Vec3[25];
            for (int k = 0; k < 25; k++) {
               double s = k / 24.0;
               bras[k] = auSol(c, r * 0.72 * (1.0 - 0.95 * s), q + 3.4 * s - t * 0.05, -(CIEL - 6.6) * g * s * s);
            }

            p.ligne(bras, 0.5, VIF[i], 0.55 * a * d, null, 0.9 * a * d, 0.16);
            p.ligne(bras, 0.12, CLAIR[i], 0.5 * a * d, null, a * d, 0.05);
         }
      }
   }

   private void ouverture(Pinceau p, double u, double a) {
      // Les faisceaux retombent vite, pour découvrir le portail.
      double jet = a * (1.0 - this.entre(u, 24.0, 80.0));
      if (u < 14.0) {
         p.voile(0xE8D8FF, 0.75 * (1.0 - u / 14.0) * this.pres);
      }

      // Bulle de choc.
      double b = this.entre(u, 0.0, 34.0);
      if (b < 1.0) {
         double r = 34.0 * sortir(b);
         for (int i = 0; i < 4; i++) {
            double q = Math.PI * i / 4.0 + 0.02 * u;
            p.arc(this.o, r, 0.5, 0xB070FF, 0.8 * (1.0 - b), 0.0, Math.PI, new Vec3(Math.cos(q), 0.0, Math.sin(q)), SOL);
            p.arc(this.o.add(0.0, r * Math.sin(0.35 * i), 0.0), r * Math.cos(0.35 * i), 0.5, 0xE0C0FF, 0.8 * (1.0 - b));
         }
      }

      for (int i = 0; i < 6; i++) {
         // Les six forces montent en vrille autour du faisceau.
         Vec3[] z = new Vec3[31];
         for (int k = 0; k < 31; k++) {
            double s = k / 30.0 * sortir(u / 16.0);
            z[k] = auSol(this.o, 3.4 + 4.0 * s, TAU * i / 6.0 + 7.0 * s - u * 0.12, 34.0 * s);
         }

         p.ligne(z, 0.5, VIF[i], 0.9 * a, null, 0.0, 1.0);
         p.ligne(z, 0.14, CLAIR[i], a, null, 0.0, 0.3);
      }

      Vec3 c = this.cadre(0.0, 3.0);
      p.disque(c, 2.0 + 9.0 * sortir(u / 12.0), 0xD8B0FF, 0.95 * (1.0 - this.entre(u, 2.0, 26.0)));
      p.mur(this.o, 2.9, 46.0 * sortir(u / 12.0), VOILE, 0.6 * jet, 36);
      for (int i = 0; i < 6; i++) {
         Vec3 m = this.embleme(i);
         p.mur(m, 1.2, 22.0 * sortir((u - 2.0 * i) / 12.0), VIF[i], 0.7 * jet, 24);
         p.mur(m, 0.5, 26.0 * sortir((u - 2.0 * i) / 10.0), CLAIR[i], 0.7 * jet, 16);
         this.ondeAuSol(p, this.o, u - 6.0 * i, 36.0, 20.0, 0.7, VIF[i], 0.95);
      }
   }
}
