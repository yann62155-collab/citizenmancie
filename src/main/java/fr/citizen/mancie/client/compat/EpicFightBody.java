package fr.citizen.mancie.client.compat;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.ClientWings;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.client.neoevent.UpdatePlayerMotionEvent;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/** Epic Fight dessine le joueur avec son propre squelette : on y lit la position du torse, et on y choisit la posture. */
public final class EpicFightBody {
   private static final float MODEL_SCALE = 0.9375F;
   private static boolean on = false;

   private EpicFightBody() {
   }

   /** À appeler une fois au démarrage du client. */
   public static void init() {
      if (ModList.get().isLoaded("epicfight")) {
         try {
            Link.listen();
            on = true;
         } catch (RuntimeException | LinkageError e) {
            fail(e);
         }
      }
   }

   /** Du repère du corps debout (pieds à l'origine, face à -z) vers le monde, en suivant le torse animé ; null sans Epic Fight. */
   public static Matrix4f chest(Player p, float pt) {
      if (on) {
         try {
            return Link.chest(p, pt);
         } catch (RuntimeException | LinkageError e) {
            fail(e);
         }
      }

      return null;
   }

   private static void fail(Throwable e) {
      on = false;
      CitizenMancie.LOGGER.warn("[Citizen Mancie] Epic Fight incompatible, les ailes suivent le corps normal : {}", e.toString());
   }

   /** À part : cette classe n'est chargée que si Epic Fight est là. */
   private static final class Link {
      static void listen() {
         NeoForge.EVENT_BUS.addListener(UpdatePlayerMotionEvent.BaseLayer.class, Link::posture);
      }

      private static void posture(UpdatePlayerMotionEvent.BaseLayer event) {
         if (!event.inaction() && event.getPlayerPatch().getOriginal() instanceof Player p && p.isAlive()) {
            switch (ClientWings.posture(p)) {
               case CHARGE -> event.setMotion(LivingMotions.KNEEL);
               case HOVER -> event.setMotion(LivingMotions.CREATIVE_IDLE);
               case HOVER_FORWARD -> event.setMotion(LivingMotions.CREATIVE_FLY);
               case NONE -> {
               }
            }
         }
      }

      static Matrix4f chest(Player p, float pt) {
         AbstractClientPlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(p, AbstractClientPlayerPatch.class);
         if (patch == null || !patch.overrideRender()) {
            return null;
         }

         Armature armature = patch.getArmature();
         OpenMatrix4f[] joints = armature.getPoseAsTransformMatrix(patch.getAnimator().getPose(pt), true);
         // Epic Fight dessine toujours le joueur à la même taille, quelle que soit son échelle.
         return new Matrix4f()
            .rotateY((float)Math.PI)
            .mul(OpenMatrix4f.exportToMojangMatrix(patch.getModelMatrix(pt)))
            .mul(OpenMatrix4f.exportToMojangMatrix(joints[armature.searchJointByName("Chest").getId()]))
            .scale(1.0F / MODEL_SCALE);
      }
   }
}
