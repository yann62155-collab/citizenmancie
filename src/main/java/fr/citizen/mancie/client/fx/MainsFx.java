package fr.citizen.mancie.client.fx;

import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Aura des mains : tant que le serveur la rappelle, les deux mains du mancien sont entourées de l'effet de sa mancie.
 * À la première personne, elle suit les mains à l'écran ; sinon, les mains du corps.
 */
@Animation({
   "mains_pyromancie", "mains_luminomancie", "mains_hematomancie", "mains_furynocturne",
   "mains_dragonblanc", "mains_dragonnoir", "mains_arcanes", "mains_necromancie"
})
public final class MainsFx extends Fx {
   private static final int REPIT = 30;
   private static final Vec3 X = new Vec3(1.0, 0.0, 0.0);
   private static final Vec3 Z = new Vec3(0.0, 0.0, 1.0);
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private final String mancie;
   private final List<Vec3[]> arcs = new ArrayList<>();
   private int fin = REPIT;

   public MainsFx(SpellVisualPayload p) {
      super(p);
      this.mancie = p.spellId().substring("mains_".length());
   }

   @Override
   public boolean couvre(SpellVisualPayload p) {
      if (this.memeSource(p)) {
         this.fin = this.age + REPIT;
         return true;
      }

      return false;
   }

   @Override
   public boolean durable() {
      return true;
   }

   private boolean premierePersonne() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getId() == this.lanceur() && mc.options.getCameraType().isFirstPerson();
   }

   /** Les deux mains : [droite, gauche]. */
   private Vec3[] mains(float pt) {
      Entity e = this.level.getEntity(this.lanceur());
      if (e == null) {
         return new Vec3[0];
      }

      if (this.premierePersonne()) {
         Vec3 oeil = e.getEyePosition(pt);
         Vec3 regard = e.getViewVector(pt);
         Vec3 droite = regard.cross(UP).normalize();
         Vec3 haut = droite.cross(regard).normalize();
         Vec3 c = oeil.add(regard.scale(0.62)).add(haut.scale(-0.34));
         return new Vec3[]{c.add(droite.scale(0.36)), c.add(droite.scale(-0.36))};
      }

      float corps = e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : e.getViewYRot(pt);
      double q = Math.toRadians(corps);
      Vec3 devant = new Vec3(-Math.sin(q), 0.0, Math.cos(q));
      Vec3 droite = devant.cross(UP).normalize();
      Vec3 p = e.getPosition(pt).add(0.0, e.isCrouching() ? 0.55 : 0.72, 0.0).add(devant.scale(0.06));
      return new Vec3[]{p.add(droite.scale(0.38)), p.add(droite.scale(-0.38))};
   }

   @Override
   public boolean tick() {
      if (this.level.getEntity(this.lanceur()) == null) {
         return false;
      }

      if (this.age < this.fin - 6) {
         double t = 0.6;
         for (Vec3 m : this.mains(1.0F)) {
            this.souffler(m, t);
         }
      }

      return this.age < this.fin;
   }

   private void souffler(Vec3 m, double echelle) {
      double s = this.premierePersonne() ? 0.6 : 1.0;
      switch (this.mancie) {
         case "pyromancie" -> {
            this.glow(m.add(this.jit(0.07 * s)), this.alea() < 0.5 ? 0xFF8A2A : 0xFFD27A, 0.09 * s, 0.85, 9, new Vec3(0.0, 0.05, 0.0));
            if (this.alea() < 0.3) {
               this.spark(m.add(this.jit(0.1 * s)), 0xFFB040, 0.04 * s, 24);
            }
         }
         case "luminomancie" -> {
            if (this.alea() < 0.6) {
               this.spark(m.add(this.jit(0.2 * s)), 0xFFF6C8, 0.05 * s, 14);
            }
         }
         case "hematomancie" -> {
            if (this.alea() < 0.4) {
               this.glow(m.add(this.jit(0.06 * s)).add(0.0, -0.06 * s, 0.0), 0xC0102A, 0.05 * s, 0.9, 14, new Vec3(0.0, -0.05, 0.0));
            }
         }
         case "furynocturne" -> {
            Vec3 v = this.jit(0.06);
            this.glow(m, 0xC49BFF, 0.05 * s, 0.9, 8, v);
            if (this.alea() < 0.08) {
               this.arcs.clear();
               this.arcs.add(this.eclair(m, m.add(this.jit(0.25 * s)), 5, 0.04 * s, false));
            }
         }
         case "dragonblanc" -> {
            if (this.alea() < 0.4) {
               this.glow(m.add(this.jit(0.18 * s)).add(0.0, 0.12 * s, 0.0), 0xE8F6FF, 0.04 * s, 0.9, 24, new Vec3(0.0, -0.012, 0.0));
            }

            this.glow(m.add(this.jit(0.05 * s)), 0xA8DCFF, 0.12 * s, 0.25, 18);
         }
         case "dragonnoir" -> {
            if (this.alea() < 0.3) {
               this.glow(m.add(this.jit(0.06 * s)), 0xFF5A40, 0.04 * s, 0.9, 10, this.jit(0.05).add(0.0, 0.03, 0.0));
            }

            if (this.alea() < 0.15) {
               this.arcs.clear();
               this.arcs.add(this.eclair(m, m.add(this.jit(0.1 * s)).add(0.0, 0.25 * s, 0.0), 5, 0.05 * s, false));
            }
         }
         case "arcanes" -> {
            if (this.alea() < 0.3) {
               double q = this.angle();
               Vec3 b = m.add(Math.cos(q) * 0.2 * s, 0.0, Math.sin(q) * 0.2 * s);
               this.glow(b, 0xE0C0FF, 0.04 * s, 0.9, 14, m.subtract(b).scale(0.06));
            }
         }
         case "necromancie" -> {
            if (this.alea() < 0.45) {
               this.glow(m.add(this.jit(0.06 * s)), 0x9CF0A8, 0.06 * s, 0.75, 26, new Vec3((this.alea() - 0.5) * 0.01, 0.025, (this.alea() - 0.5) * 0.01));
            }
         }
         default -> {
         }
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double f = Math.min(1.0, t / 10.0) * Math.clamp((this.fin - t) / 6.0, 0.0, 1.0);
      if (f <= 0.0) {
         return;
      }

      boolean fp = this.premierePersonne();
      double s = fp ? 0.55 : 1.0;
      Vec3[] ms = this.mains((float)this.pt);
      for (int i = 0; i < ms.length; i++) {
         this.main(p, ms[i], t, s, i == 0 ? 1.0 : -1.0, f * (fp ? 0.75 : 1.0));
      }

      if (!this.arcs.isEmpty() && this.age % 3 != 0) {
         foudre(p, this.arcs, this.mancie.equals("dragonnoir") ? 0xFF3A4A : 0xB07CFF, 0xFFFFFF, f, 0.02 * s);
      }
   }

   private void main(Pinceau p, Vec3 m, double t, double s, double cote, double a) {
      switch (this.mancie) {
         case "pyromancie" -> {
            p.disque(m, 0.22 * s, 0xFF7A20, 0.35 * a);
            p.arc(m.add(0.0, -0.1 * s, 0.0), 0.11 * s, 0.018 * s, 0xFF9A3A, 0.8 * a, t * 0.1, t * 0.1 + 5.4, X, Z);
         }
         case "luminomancie" -> {
            p.disque(m, 0.28 * s, 0xFFD35A, 0.4 * a);
            p.disque(m, 0.07 * s, 0xFFFFFF, 0.9 * a);
            for (int k = 0; k < 8; k++) {
               double q = t * 0.03 * cote + k * Math.PI / 4.0;
               double l = 0.18 + 0.03 * Math.sin(t * 0.15 + k);
               p.trait(this.at(m, q, 0.1 * s), this.at(m, q, l * s), 0.012 * s, 0xFFE08A, 0.6 * a, 0.0, 0.004 * s);
            }
         }
         case "hematomancie" -> {
            p.disque(m, 0.2 * s, 0xA0102A, 0.35 * a);
            for (int k = 0; k < 6; k++) {
               double q = t * 0.08 * cote + k * Math.PI / 3.0;
               Vec3 b = m.add(Math.cos(q) * 0.16 * s, Math.sin(q * 2.0) * 0.03 * s, Math.sin(q) * 0.16 * s);
               p.disque(b, 0.025 * s, 0xD01A36, 0.95 * a);
               p.disque(b, 0.05 * s, 0xFF3050, 0.35 * a);
            }

            p.arc(m, 0.12 * s, 0.012 * s, 0xFF5A70, 0.6 * a, t * 0.05, t * 0.05 + 2.2, X, Z);
            p.arc(m, 0.12 * s, 0.012 * s, 0xFF5A70, 0.6 * a, t * 0.05 + Math.PI, t * 0.05 + Math.PI + 2.2, X, Z);
         }
         case "furynocturne" -> {
            p.disque(m, 0.24 * s, 0x6A2AFF, 0.4 * a);
            p.os(m.add(0.0, -0.02 * s, 0.0), m.add(0.0, 0.02 * s, 0.0), 0.05 * s, 0.05 * s, 0x0C0818, 0.95 * a);
            p.disque(m, 0.09 * s, 0xB07CFF, 0.7 * a);
         }
         case "dragonblanc" -> {
            p.disque(m, 0.22 * s, 0x6AB8FF, 0.35 * a);
            for (int k = 0; k < 5; k++) {
               double q = t * 0.05 * cote + k * Math.PI * 2.0 / 5.0;
               Vec3 b = m.add(Math.cos(q) * 0.16 * s, Math.sin(q * 1.5) * 0.04 * s, Math.sin(q) * 0.16 * s);
               p.trait(b.add(0.0, -0.04 * s, 0.0), b.add(0.0, 0.04 * s, 0.0), 0.016 * s, 0xDFF3FF, 0.9 * a, 0.9 * a, 0.002 * s);
               p.disque(b, 0.035 * s, 0x9AD6FF, 0.35 * a);
            }
         }
         case "dragonnoir" -> {
            p.disque(m, 0.2 * s, 0xC0101E, 0.3 * a);
            p.disque(m.add(0.0, 0.05 * s, 0.0), 0.06 * s, 0xFF8A8A, 0.5 * a);
         }
         case "arcanes" -> {
            p.disque(m, 0.24 * s, 0x8A30F0, 0.35 * a);
            double r = 0.19 * s;
            double q0 = t * 0.03 * cote;
            p.arc(m, r, 0.012 * s, 0xC890FF, 0.9 * a, q0, q0 + Math.PI * 2.0, X, Z);
            p.arc(m, r * 0.8, 0.01 * s, 0xC890FF, 0.8 * a, -q0, -q0 + Math.PI * 2.0, X, Z);
            for (int k = 0; k < 8; k++) {
               double q = q0 + k * Math.PI / 4.0;
               Vec3 b = m.add(Math.cos(q) * r * 0.9, 0.0, Math.sin(q) * r * 0.9);
               p.trait(b.add(0.0, -0.02 * s, 0.0), b.add(0.0, 0.02 * s, 0.0), 0.008 * s, 0xF0DCFF, 0.95 * a, 0.95 * a, 0.008 * s);
            }
         }
         case "necromancie" -> {
            p.disque(m, 0.22 * s, 0x3AB05A, 0.35 * a);
            for (int k = 0; k < 4; k++) {
               p.disque(m.add(0.0, 0.08 * s, 0.0).add(this.at(Vec3.ZERO, k * Math.PI / 2.0 + t * 0.05, 0.05 * s)), 0.02 * s, 0xC8FFD0, (0.6 + 0.3 * Math.sin(t * 0.2 + k)) * a);
            }
         }
         default -> {
         }
      }
   }
}
