package fr.citizen.mancie.sorts.hematomancie.ailes_de_sang;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Éclosion des ailes ; ensuite elles sont dessinées par BloodWingsRenderer. */
@Animation("ailes_de_sang")
public final class AilesDeSangFx extends Fx {
   public AilesDeSangFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a == 0) {
         Vec3 dos = this.chest().subtract(this.devant.scale(0.3));
         this.gerbe(dos, this.n(26), 0xC00818, 0.24, 0.1, 10);
         for (int i = 0; i < 4; i++) {
            this.un(ParticleTypes.CRIMSON_SPORE, dos.add(this.jit(0.7)));
         }
      }

      if (a < 8) {
         this.crete(this.caster(), 0.5 + a * 0.2, this.n(14), new int[]{0xB00010}, 0.18, 6, 0.01, 0.0);
      }

      return a < 23;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Cercles.sang(p, this.sol(), t, 0.8 * enveloppe(t, 2.0, 10.0, 22.0));
   }
}
