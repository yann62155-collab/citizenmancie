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
import fr.citizen.mancie.client.compat.EpicFightBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Dessine les ailes dans le monde, sans passer par le modèle du joueur : elles restent visibles avec Epic Fight. */
@EventBusSubscriber(modid = "citizenmancie", value = Dist.CLIENT)
public final class BloodWingsRenderer {
   private static final Vector3f LIGHT = new Vector3f(0.35F, 0.85F, 0.4F).normalize();
   private static final double MAX_DISTANCE_SQR = 128.0 * 128.0;
   /** Inclinaison des ailes quand le corps est debout en l'air, pour qu'elles battent de haut en bas. */
   private static final float UPRIGHT_TILT = 60.0F * Mth.DEG_TO_RAD;
   private static boolean warned = false;

   private static final float TAIL_SCALE = 1.2F;

   private BloodWingsRenderer() {
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      List<Map<Integer, ClientWings.Wing>> wings = ClientWings.wings();
      Minecraft mc = Minecraft.getInstance();
      if (event.getStage() == Stage.AFTER_PARTICLES && wings.stream().anyMatch(m -> !m.isEmpty()) && mc.level != null) {
         float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
         Matrix4f view = event.getPoseStack().last().pose();
         RenderSystem.enableBlend();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);

         try {
            RenderSystem.defaultBlendFunc();
            List<Drawn> drawn = new ArrayList<>();
            for (Map<Integer, ClientWings.Wing> group : wings) {
               collect(drawn, mc, event.getCamera(), group, pt);
            }

            draw(view, drawn, false);
            drawTrails(event.getCamera().getPosition(), view, wings, pt, false);
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
            draw(view, drawn, true);
            drawTrails(event.getCamera().getPosition(), view, wings, pt, true);
         } catch (RuntimeException e) {
            if (!warned) {
               warned = true;
               CitizenMancie.LOGGER.error("[Citizen Mancie] Erreur de rendu des ailes de sang", e);
            }
         } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
         }
      }
   }

   /** Aile prête à dessiner, relative à la caméra. */
   private record Drawn(WingPose pose, WingStyle style, float alpha, List<Vector3f> arc, float time, float scale, Vector3f[] tail, float tailScale) {
   }

   private static void collect(List<Drawn> out, Minecraft mc, Camera camera, Map<Integer, ClientWings.Wing> wings, float pt) {
      Vec3 cam = camera.getPosition();

      for (Map.Entry<Integer, ClientWings.Wing> entry : wings.entrySet()) {
         ClientWings.Wing w = entry.getValue();
         if (w.spread + w.spreadO > 0.0F && mc.level.getEntity(entry.getKey()) instanceof Player p && visible(mc, camera, p)) {
            Vec3 pos = p.getPosition(pt).subtract(cam);
            if (pos.lengthSqr() < MAX_DISTANCE_SQR) {
               Matrix4f body = body(p, w, pt);
               float scale = body.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).length();
               for (int side = -1; side <= 1; side += 2) {
                  WingPose pose = pose(body, w, side, pt, pos.toVector3f());
                  w.trail(side).head = pose.fingers[0][3];
                  out.add(new Drawn(pose, w.style, Mth.lerp(pt, w.spreadO, w.spread), arc(pose, w, side, entry.getKey()), w.age + pt, scale,
                     w.tail != null && side < 0 ? w.tail.at(cam, pt) : null, TAIL_SCALE * p.getScale()));
               }
            }
         }
      }
   }

   private static void draw(Matrix4f view, List<Drawn> wings, boolean glow) {
      BufferBuilder b = Tesselator.getInstance().begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      WingBrush brush = new WingBrush((v, rgb, a) -> vertex(b, view, v, rgb, a), glow);

      for (Drawn w : wings) {
         if (w.tail != null) {
            DragonSkin.tail(brush, w.tail, w.style, w.alpha, w.time, w.tailScale);
         }

         if (w.style.dragon()) {
            DragonSkin.wing(brush, w.pose, w.style, w.alpha, w.time, w.scale);
         }

         if (glow) {
            bones(b, view, w.pose, w.style.glow, 0.24F * w.alpha, 2.4F);
            for (int i = 0; i < w.arc.size() - 1; i++) {
               bone(b, view, w.arc.get(i), w.arc.get(i + 1), 0.05F, 0.04F, 0xFF1028, 0.8F * w.alpha);
               bone(b, view, w.arc.get(i), w.arc.get(i + 1), 0.018F, 0.014F, 0xFFE0D8, w.alpha);
            }
         } else {
            if (!w.style.dragon()) {
               for (Vector3f[][] grid : w.pose.skins) {
                  skin(b, view, grid, w.style, w.alpha);
               }
            }

            bones(b, view, w.pose, w.style.bone, w.alpha, 1.0F);
         }
      }

      MeshData mesh = b.build();
      if (mesh != null) {
         BufferUploader.drawWithShader(mesh);
      }
   }

   /** Petit éclair qui court par moments du poignet au bout d'un doigt, sur les ailes du dragon noir. */
   private static List<Vector3f> arc(WingPose pose, ClientWings.Wing w, int side, int entityId) {
      if (!w.style.lightning || w.age % 5 >= 3) {
         return List.of();
      }

      RandomSource r = RandomSource.create(entityId * 31L + w.age / 5);
      if (r.nextBoolean() != side > 0) {
         return List.of();
      }

      Vector3f[] finger = pose.fingers[r.nextInt(4)];
      List<Vector3f> out = new ArrayList<>();
      for (int i = 0; i <= 6; i++) {
         int k = Math.min(2, i / 2);
         Vector3f v = new Vector3f(finger[k]).lerp(finger[k + 1], i / 2.0F - k);
         if (i % 6 != 0) {
            v.add((r.nextFloat() - 0.5F) * 0.4F, (r.nextFloat() - 0.5F) * 0.4F, (r.nextFloat() - 0.5F) * 0.4F);
         }

         out.add(v);
      }

      return out;
   }

   private static boolean visible(Minecraft mc, Camera camera, Player p) {
      boolean firstPerson = p == camera.getEntity() && !camera.isDetached();
      return !firstPerson && !p.isSpectator() && !p.isInvisibleTo(mc.player);
   }

   /** Voile dégradé, plus clair vers le bord et là où il prend la lumière. */
   private static void skin(BufferBuilder b, Matrix4f m, Vector3f[][] g, WingStyle style, float alpha) {
      int n = g.length - 1;
      for (int i = 0; i < n; i++) {
         float r = (i + 0.5F) / n;
         float a0 = (0.94F - 0.2F * i / n) * alpha;
         float a1 = (0.94F - 0.2F * (i + 1) / n) * alpha;
         for (int j = 0; j < g[0].length - 1; j++) {
            Vector3f p = g[i][j];
            Vector3f q = g[i][j + 1];
            Vector3f s = g[i + 1][j];
            Vector3f t = g[i + 1][j + 1];
            Vector3f normal = new Vector3f(t).sub(p).cross(new Vector3f(s).sub(q));
            float light = normal.lengthSquared() > 1.0E-10F ? 0.5F + 0.75F * Math.abs(normal.normalize().dot(LIGHT)) : 0.5F;
            int rgb = shade(style, 16, r, light) | shade(style, 8, r, light) | shade(style, 0, r, light);
            vertex(b, m, p, rgb, a0);
            vertex(b, m, q, rgb, a0);
            vertex(b, m, t, rgb, a1);
            vertex(b, m, p, rgb, a0);
            vertex(b, m, t, rgb, a1);
            vertex(b, m, s, rgb, a1);
            if (i == n - 1) {
               bone(b, m, s, t, 0.014F, 0.014F, style.edge, 0.8F * alpha);
            }
         }
      }
   }

   private static int shade(WingStyle style, int bits, float t, float light) {
      int from = style.skin >> bits & 0xFF;
      int to = style.skinEdge >> bits & 0xFF;
      return Math.min(255, (int)((from + (to - from) * t) * light)) << bits;
   }

   private static void bones(BufferBuilder b, Matrix4f m, WingPose w, int rgb, float a, float k) {
      bone(b, m, w.arm[0], w.arm[1], 0.085F * k, 0.065F * k, rgb, a);
      bone(b, m, w.arm[1], w.arm[2], 0.065F * k, 0.05F * k, rgb, a);
      bone(b, m, w.claw[0], w.claw[1], 0.045F * k, 0.004F * k, rgb, a);
      for (int n = 0; n < w.fingers.length; n++) {
         float r = (n == 0 ? 0.046F : 0.034F) * k;
         for (int i = 0; i < 3; i++) {
            bone(b, m, w.fingers[n][i], w.fingers[n][i + 1], r * (1.0F - i * 0.3F), r * (0.7F - i * 0.3F), rgb, a);
         }
      }
   }

   private static void drawTrails(Vec3 cam, Matrix4f view, List<Map<Integer, ClientWings.Wing>> wings, float pt, boolean glow) {
      BufferBuilder b = Tesselator.getInstance().begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      for (Map<Integer, ClientWings.Wing> group : wings) {
         for (ClientWings.Wing w : group.values()) {
            for (int side = -1; side <= 1; side += 2) {
               trail(b, view, w.trail(side), cam, w.style, w.age + pt, glow);
               if (glow) {
                  w.trail(side).head = null;
               }
            }
         }
      }

      MeshData mesh = b.build();
      if (mesh != null) {
         BufferUploader.drawWithShader(mesh);
      }
   }

   /** Sillage lumineux : un filet coloré, visible même en plein jour, dans un halo ; lissé de près et assez épais pour rester visible de loin. */
   private static void trail(BufferBuilder b, Matrix4f m, WingTrail t, Vec3 cam, WingStyle style, float time, boolean glow) {
      int rgb = style.trail;
      List<WingTrail.Point> points = t.points();
      int n = points.size();
      Vector3f[] p = new Vector3f[n];
      for (int i = 0; i < n; i++) {
         p[i] = points.get(i).at().subtract(cam).toVector3f();
      }

      // Le dernier point est la fin du tick en cours : l'aile n'y est pas encore, on s'arrête à son bout réel.
      boolean growing = !t.isCut() && n > 0;
      if (growing && t.head != null) {
         p[n - 1] = t.head;
      }

      for (int i = 1; i < n; i++) {
         float a0 = points.get(i - 1).strength(time);
         float a1 = points.get(i).strength(time);
         if (points.get(i).linked() && a0 + a1 > 0.0F) {
            Vector3f before = i > 1 && points.get(i - 1).linked() ? p[i - 2] : p[i - 1];
            Vector3f after = i < n - 1 && points.get(i + 1).linked() ? p[i + 1] : p[i];
            float distance = p[i].length();
            int steps = distance < 48.0F ? 3 : 1;
            float width = style.trailWidth * Math.max(0.035F, distance * 0.0016F);
            Vector3f from = p[i - 1];
            for (int k = 1; k <= steps; k++) {
               float u = (float)k / steps;
               Vector3f to = k == steps ? p[i] : curve(before, p[i - 1], p[i], after, u);
               float f0 = Mth.lerp((float)(k - 1) / steps, a0, a1);
               float f1 = Mth.lerp(u, a0, a1);
               // S'efface juste devant la caméra, sinon le sillage qu'on suit barrerait l'écran.
               float a = 0.5F * (f0 + f1) * Mth.clamp((Math.min(from.length(), to.length()) - 1.0F) / 4.0F, 0.0F, 1.0F);
               if (glow) {
                  bone(b, m, from, to, 3.5F * width * f0, 3.5F * width * f1, rgb, 0.22F * a);
               } else {
                  bone(b, m, from, to, width * (0.3F + 0.7F * f0), width * (0.3F + 0.7F * f1), rgb, 0.85F * a);
               }

               from = to;
            }
         }
      }
   }

   /** Courbe de Catmull-Rom entre b et c. */
   static Vector3f curve(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u) {
      float u2 = u * u;
      float u3 = u2 * u;
      return new Vector3f(a).mul(0.5F * (-u3 + 2.0F * u2 - u))
         .fma(0.5F * (3.0F * u3 - 5.0F * u2 + 2.0F), b)
         .fma(0.5F * (-3.0F * u3 + 4.0F * u2 + u), c)
         .fma(0.5F * (u3 - u2), d);
   }

   /** Trait tourné vers la caméra, qui est à l'origine du repère. */
   private static void bone(BufferBuilder b, Matrix4f m, Vector3f from, Vector3f to, float r0, float r1, int rgb, float a) {
      Vector3f side = new Vector3f(to).sub(from).cross(from);
      if (side.lengthSquared() > 1.0E-8F) {
         side.normalize();
         Vector3f a0 = new Vector3f(side).mul(r0).add(from);
         Vector3f a1 = new Vector3f(side).mul(-r0).add(from);
         Vector3f b0 = new Vector3f(side).mul(r1).add(to);
         Vector3f b1 = new Vector3f(side).mul(-r1).add(to);
         vertex(b, m, a0, rgb, a);
         vertex(b, m, b0, rgb, a);
         vertex(b, m, b1, rgb, a);
         vertex(b, m, a0, rgb, a);
         vertex(b, m, b1, rgb, a);
         vertex(b, m, a1, rgb, a);
      }
   }

   private static void vertex(BufferBuilder b, Matrix4f m, Vector3f v, int rgb, float a) {
      b.addVertex(m, v.x, v.y, v.z).setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, a);
   }

   private static WingPose pose(Matrix4f body, ClientWings.Wing w, int side, float pt, Vector3f offset) {
      float flap = w.flapAge < ClientWings.Wing.FLAP_TICKS ? (w.flapAge + pt) / ClientWings.Wing.FLAP_TICKS : -1.0F;
      WingPose.State state = new WingPose.State(
         Mth.lerp(pt, w.spreadO, w.spread),
         w.flying(pt),
         Mth.lerp(pt, w.diveO, w.dive),
         side * Mth.lerp(pt, w.bankO, w.bank),
         Mth.lerp(pt, w.phaseO, w.phase),
         Mth.lerp(pt, w.ampO, w.amp),
         flap,
         w.age + pt,
         // L'aile gauche passe un peu sous la droite.
         Mth.lerp(pt, w.cocoonO, w.cocoon) * (1.0F + 0.05F * side)
      );
      return new WingPose(state).place(body, side, offset);
   }

   /** Le torse animé par Epic Fight s'il dessine le joueur, sinon le corps normal du jeu. */
   private static Matrix4f torso(Player p, float pt) {
      Matrix4f m = EpicFightBody.chest(p, pt);
      return m != null ? m : vanillaBody(p, pt);
   }

   /** Attache des ailes : le torse, redressé et agrandi en vol. */
   private static Matrix4f body(Player p, ClientWings.Wing w, float pt) {
      Matrix4f m = torso(p, pt);
      // Corps debout en l'air : les ailes se dressent au-dessus du dos ; plus il se penche, moins elles en ont besoin.
      float up = m.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize().y;
      float lean = (float)Math.acos(Mth.clamp(up, -1.0F, 1.0F)) / Mth.HALF_PI;
      float tilt = UPRIGHT_TILT * Math.max(0.0F, 1.0F - lean) * w.flying(pt);
      return m.translate(0.0F, 1.3F, 0.16F).rotateX(-tilt).scale(Mth.lerp(w.flying(pt), w.style.groundScale, w.style.airScale)).translate(0.0F, -1.3F, -0.16F);
   }

   /** Mêmes rotations que le corps du joueur : debout, il regarde vers -z ; en vol, il s'allonge. */
   private static Matrix4f vanillaBody(Player p, float pt) {
      float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
      Matrix4f m = new Matrix4f().scale(p.getScale()).rotateY((180.0F - yaw) * Mth.DEG_TO_RAD);
      if (p.isFallFlying()) {
         float t = p.getFallFlyingTicks() + pt;
         float lie = Mth.clamp(t * t / 100.0F, 0.0F, 1.0F);
         m.rotateX(lie * (-90.0F - p.getViewXRot(pt)) * Mth.DEG_TO_RAD);
         Vec3 look = p.getViewVector(pt);
         Vec3 speed = p.getDeltaMovement();
         double norm = speed.horizontalDistance() * look.horizontalDistance();
         if (norm > 1.0E-5) {
            double cos = Mth.clamp((speed.x * look.x + speed.z * look.z) / norm, -1.0, 1.0);
            m.rotateY((float)(Math.signum(speed.x * look.z - speed.z * look.x) * Math.acos(cos)));
         }
      } else if (p.isCrouching()) {
         m.translate(0.0F, -0.2F, 0.0F);
      }

      return m;
   }

   /** Traînées en vol, et gouttes au bout des ailes : rares au sol, plus nombreuses pendant un battement. */
   static void drip(ClientLevel level, Player p, ClientWings.Wing w) {
      if (w.tail != null) {
         w.tail.tick(p, torso(p, 1.0F), w.spread, w.bank, w.age);
      }

      RandomSource r = level.random;
      Minecraft mc = Minecraft.getInstance();
      boolean flapping = w.flapAge < ClientWings.Wing.FLAP_TICKS;
      float chance = flapping ? 0.8F : (p.isFallFlying() ? 0.35F : 0.12F);
      if (w.kind.dragon() && w.glide > 0.4F) {
         // Une pluie de givre ou d'étincelles accompagne un dragon en vol.
         chance = 1.0F;
      }

      boolean drop = r.nextFloat() < chance;
      boolean flying = w.glide > 0.4F && !w.opening();
      int dropSide = r.nextBoolean() ? 1 : -1;
      boolean shown = visible(mc, mc.gameRenderer.getMainCamera(), p);
      // En vue à la première personne, on ne voit pas ses ailes mais on laisse quand même son sillage.
      boolean traced = flying && !p.isSpectator() && !p.isInvisible();
      double speed = Math.sqrt(p.distanceToSqr(p.xo, p.yo, p.zo));
      Matrix4f body = traced || drop && shown ? body(p, w, 1.0F) : null;
      for (int side = -1; side <= 1; side += 2) {
         boolean drips = drop && shown && side == dropSide;
         if (!traced) {
            w.trail(side).cut();
         }

         if (traced || drips) {
            Vector3f[][] fingers = pose(body, w, side, 1.0F, new Vector3f()).fingers;
            if (traced) {
               w.trail(side).add(p.position().add(new Vec3(fingers[0][3])), speed, w.age);
            }

            if (drips) {
               Vector3f v = fingers[r.nextInt(4)][3];
               level.addParticle(w.style.drop, p.getX() + v.x, p.getY() + v.y, p.getZ() + v.z, 0.0, -0.05, 0.0);
            }
         }
      }
   }
}
