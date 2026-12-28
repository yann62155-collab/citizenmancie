package fr.citizen.mancie.client.fx;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Suite d'une animation, autour du joueur, tant que le serveur la rappelle. Plus discrète que le lancement. */
public abstract class Aura extends Fx {
   /** Âge du lancement à partir duquel l'aura prend le relais en fondu. */
   public static final int RELAIS = 40;
   private static final double FONDU = 14.0;
   /** Deux rappels peuvent se perdre avant que l'aura s'éteigne. */
   private static final int REPIT = 30;
   private int fin = REPIT;

   public Aura(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public final boolean couvre(SpellVisualPayload p) {
      if (this.memeSource(p)) {
         this.fin = this.age + REPIT;
         return true;
      }

      return false;
   }

   @Override
   public final boolean durable() {
      return true;
   }

   @Override
   public final boolean tick() {
      if (this.level.getEntity(this.lanceur()) == null) {
         return false;
      }

      if (this.age < this.fin - FONDU) {
         this.souffler(this.caster());
      }

      return this.age < this.fin;
   }

   @Override
   public final void dessiner(Pinceau p, double t) {
      if (this.level.getEntity(this.lanceur()) != null) {
         double f = Math.min(1.0, t / FONDU) * Math.clamp((this.fin - t) / FONDU, 0.0, 1.0);
         this.entourer(p, this.corps(), t, this.dedans() ? 0.5 * f : f);
      }
   }

   /** Le joueur la voit de l'intérieur : on dégage son regard. */
   public final boolean dedans() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getId() == this.lanceur() && mc.options.getCameraType().isFirstPerson();
   }

   public abstract void souffler(Vec3 c);

   public abstract void entourer(Pinceau p, Vec3 c, double t, double f);
}
