package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;

/** Cône de 12 blocs. Blanc : la cible gèle. Noir : la foudre tombe (éclair envoyé par le serveur). */
public abstract class SouffleDragonFx extends Fx {
   private static final double PORTEE = 12.0;
   private static final int DEPART = SouffleDragon.DEPART;
   private final boolean blanc;
   private final int[] cols;
   private int impact = 12;
   private Vec3 pied;
   private List<Vec3[]> arcs = List.of();
   private List<Vec3[]> solArcs = List.of();

   protected SouffleDragonFx(SpellVisualPayload p, boolean blanc) {
      super(p);
      this.blanc = blanc;
      this.cols = blanc ? new int[]{0x3A8CFF, 0x90D8FF, 0xE0F6FF, 0x2060E0} : new int[]{0xE01808, 0xFF6A10, 0xFFB040, 0x900410};
      this.pied = this.end;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      int l = a - DEPART;
      Vec3 m = this.mouth();
      if (a == 0) {
         this.impact = SouffleDragon.vol(this.end.distanceTo(m)) - DEPART;
         this.pied = this.sousSol(this.end.add(this.devant.scale(0.3)));
         this.aspire(m, this.n(10), this.cols[1], 1.0, 4);
      }

      if (l >= 0 && l < 20) {
         this.cone(m, l);
      } else {
         this.arcs = List.of();
      }

      int depuis = l - this.impact;
      if (depuis == 0) {
         this.gerbe(this.end, this.n(20), this.cols[1], 0.28, 0.08, 14, 0.2);
         if (this.blanc) {
            this.pousser(this.pied, 0.75, 9, 1.5);
            this.pousser(this.pied, 1.4, 9, 0.8);
         }
      }

      if (depuis >= 0 && depuis < 12) {
         if (!this.blanc) {
            this.un(ParticleTypes.FLAME, this.end.add(this.jit(0.9)), new Vec3(0.0, 0.04, 0.0));
            this.un(ParticleTypes.ELECTRIC_SPARK, this.end.add(this.jit(1.5)));
         } else if (l % 2 != 0) {
            this.spark(this.end.add(this.jit(2.0)), 0xE0F6FF, 0.13, 22);
         }
      }

      if (this.blanc || depuis < 0 || depuis >= 8) {
         this.solArcs = List.of();
      } else if (l % 2 == 0 || this.solArcs.isEmpty()) {
         this.solArcs = this.rampants(this.pied, 6, 0.3, 2.2);
      }

      return a < 46;
   }

   private void cone(Vec3 m, int l) {
      double front = Math.min(PORTEE, (l + 1) * SouffleDragon.VITESSE);
      Vec3 source = m.subtract(this.dir.scale(0.6));
      for (int i = 0; i < this.n(24); i++) {
         double x = Math.pow(this.alea(), 0.75) * front;
         double s = (0.05 + x * 0.1) * 0.6;
         Vec3 q = m.add(this.dir.scale(x)).add(this.right.scale(this.gauss() * s)).add(this.up.scale(this.gauss() * s));
         this.glow(q, this.cols[this.rnd.nextInt(4)], 0.18 + x * 0.045, 0.85, 10, q.subtract(source).normalize().scale(0.16));
      }

      for (int i = 0; i < 6; i++) {
         SimpleParticleType type = !this.blanc ? ParticleTypes.FLAME : (i % 2 != 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.SOUL_FIRE_FLAME);
         this.un(type, m, this.dir.add(this.dir3().scale(0.16)).normalize().scale(0.4 + this.alea() * 0.25));
      }

      if (!this.blanc && l % 2 == 0) {
         this.arcs = new ArrayList<>();
         for (int i = 0; i < 2; i++) {
            this.arcs.add(this.eclair(m, m.add(this.dir.scale(front)).add(this.dir3().scale(front * 0.09)), 13, 0.28, false));
         }
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double l = t - DEPART;
      Vec3 m = this.mouth();
      Vec3 d = this.dir;
      int c1 = this.blanc ? 0x2878FF : 0xE01808;
      int c2 = this.blanc ? 0xD0F0FF : 0xFFC060;
      Cercles.dragon(this.blanc, p, this.sol(), t, 0.85 * enveloppe(t, 2.0, 20.0, 32.0));
      this.dessinerGlaces(p, t);
      if (l < 0.0) {
         p.disque(m, 0.2 + t * 0.12, c1, 0.8);
         return;
      }

      double fin = l < 18.0 ? 1.0 : Math.max(0.0, 1.0 - (l - 18.0) / 5.0);
      if (fin > 0.0) {
         double loin = Math.min(PORTEE, l * SouffleDragon.VITESSE);
         double front = Math.min(6.0, loin);
         Vec3[] pas = new Vec3[7];
         for (int i = 0; i < pas.length; i++) {
            pas[i] = m.add(d.scale(loin * i / 6.0));
         }

         p.ligne(pas, 0.15, c1, 0.6 * fin, null, 0.12 * fin, 0.15 + loin * 0.13);
         p.trait(m, m.add(d.scale(front)), 0.12, c1, 0.75 * fin, 0.0, 0.12 + front * 0.13);
         p.trait(m, m.add(d.scale(front * 0.7)), 0.06, c2, 0.9 * fin, 0.0, 0.1 + front * 0.03);
         p.disque(m, 0.35, c2, 0.8 * fin);
      }

      for (int i = 0; i < 9; i++) {
         double x = (l - i * 2.1) * SouffleDragon.VITESSE;
         if (x > 0.0 && x < PORTEE) {
            p.arc(m.add(d.scale(x)), 0.1 + x * 0.12, 0.1 + x * 0.02, i % 2 != 0 ? c1 : c2, 0.6 * (1.0 - x / 13.0), 0.0, TAU, this.right, this.up);
         }
      }

      double depuis = l - this.impact;
      foudre(p, this.arcs, 0xFF1028, 0xFFE0D8, fin, 0.8);
      foudre(p, this.solArcs, 0xFF1028, 0xFFE0D8, Math.max(0.0, 1.0 - depuis / 9.0), 1.0);
      this.ondeAuSol(p, this.pied, depuis, 9.0, 2.2, 0.25, c1, 0.9);
   }
}
