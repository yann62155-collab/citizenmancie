package fr.citizen.mancie.sorts.pyromancie.renaissance_du_phenix;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Seconde vie : l'oiseau éclate et se reforme. */
@Animation("eclat_phenix")
public final class EclatPhenixFx extends Scene {
   public EclatPhenixFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      if (this.age == 0) {
         Vec3 c = this.caster().add(0.0, 1.2, 0.0);
         this.gerbe(c, 70, 0xFF7A18, 0.5, 0.5, 22, 0.3);
         this.gerbe(c, 40, 0xFFF0B0, 0.35, 0.7, 16, 0.2);
         this.un(ParticleTypes.FLASH, c);
      }

      return this.age < 24;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 c = this.corps().add(0.0, 1.2, 0.0);
      double g = 1.0 - t / 25.0;
      for (int i = 0; i < 26; i++) {
         Vec3 d = new Vec3(hasard(i, 1) - 0.5, hasard(i, 2) - 0.4, hasard(i, 3) - 0.5).normalize();
         pic(p, c.add(d.scale(0.6 + 4.0 * sortir(t / 18.0))), d, 1.6 * g + 0.2, 0.2, 0xE04806, 0xFFB030, 0xFFF0B0, g, 0.5);
      }

      p.disque(c, 5.0 * sortir(t / 8.0), 0xFFB040, 0.8 * g);
   }
}
