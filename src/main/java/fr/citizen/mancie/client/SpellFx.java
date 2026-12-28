package fr.citizen.mancie.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.FxRegistre;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

/** Fait vivre les animations de sorts et dessine leurs rubans lumineux. Tout se passe sur le fil du client. */
@EventBusSubscriber(modid = "citizenmancie", value = Dist.CLIENT)
public final class SpellFx {
   private static final int MAX_ACTIVE = 24;
   private static final List<Fx> ACTIVE = new ArrayList<>();
   private static boolean warned = false;

   private SpellFx() {
   }

   public static void start(SpellVisualPayload p) {
      for (Fx fx : ACTIVE) {
         if (fx.couvre(p) || fx.recevoir(p)) {
            return;
         }
      }

      Fx fx = FxRegistre.creer(p);
      if (fx != null) {
         ACTIVE.add(fx);
         if (ACTIVE.size() > MAX_ACTIVE) {
            drop();
         }
      }
   }

   /** Retire la plus ancienne animation, en gardant de préférence celles qui durent. */
   private static void drop() {
      for (int i = 0; i < ACTIVE.size() - 1; i++) {
         if (!ACTIVE.get(i).durable()) {
            ACTIVE.remove(i);
            return;
         }
      }

      ACTIVE.remove(0);
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused()) {
         ACTIVE.removeIf(fx -> {
            try {
               return !fx.avancer(mc.level);
            } catch (RuntimeException e) {
               warn(e);
               return true;
            }
         });
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      ACTIVE.clear();
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES && !ACTIVE.isEmpty()) {
         float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
         Pinceau p = new Pinceau(event.getCamera().getPosition());
         ACTIVE.removeIf(fx -> {
            try {
               fx.tracer(p, pt);
               return false;
            } catch (RuntimeException e) {
               warn(e);
               return true;
            }
         });
         draw(p, event.getPoseStack().last().pose());
      }
   }

   private static void draw(Pinceau p, Matrix4f pose) {
      RenderSystem.enableBlend();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);

      try {
         RenderSystem.defaultBlendFunc();
         upload(p, pose, false);
         RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
         upload(p, pose, true);
      } finally {
         RenderSystem.defaultBlendFunc();
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
      }
   }

   private static void upload(Pinceau p, Matrix4f pose, boolean additif) {
      if (!p.vide(additif)) {
         BufferBuilder b = Tesselator.getInstance().begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
         p.ecrire(b, pose, additif);
         MeshData mesh = b.build();
         if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
         }
      }
   }

   private static void warn(RuntimeException e) {
      if (!warned) {
         warned = true;
         CitizenMancie.LOGGER.error("[Citizen Mancie] Effet de sort interrompu", e);
      }
   }
}
