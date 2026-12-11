package fr.citizen.mancie.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.citizen.mancie.CitizenMancie;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Rendu de géométrie réelle (segments 3D), indépendant du système de particules.
 * Les coordonnées reçues du serveur sont rendues dans le monde, donc visibles par les clients proches.
 */
@EventBusSubscriber(modid = CitizenMancie.MODID, value = Dist.CLIENT)
public final class SpellGeometryRenderer {
    private static final CopyOnWriteArrayList<Effect> EFFECTS = new CopyOnWriteArrayList<>();

    private SpellGeometryRenderer() {}

    public static void add(double x, double y, double z, String spellId) {
        EFFECTS.add(new Effect(x, y, z, spellId == null ? "" : spellId));
        while (EFFECTS.size() > 32) EFFECTS.remove(0);
    }

    private static boolean warned = false;

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || EFFECTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { EFFECTS.clear(); return; }

        // CORRECTIF CRASH : on retire les effets terminés AVANT de dessiner.
        // Avant, le dernier effet expiré laissait le tampon vide et buildOrThrow() faisait crasher le jeu.
        EFFECTS.removeIf(e -> e.ageTicks() > 34);
        java.util.List<Effect> alive = java.util.List.copyOf(EFFECTS);
        if (alive.isEmpty()) return;

        var poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            poseStack.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f matrix = poseStack.last().pose();

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.lineWidth(2.2F);
            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);

        for (Effect e : alive) {
            e.age = e.ageTicks();
            float fade = Math.max(0.08F, 1.0F - e.age / 36.0F);
            float progress = Math.min(1.0F, e.age / 12.0F);
            float radius = 0.8F + progress * 2.4F;
            float[] c = color(e.spellId);
            ring(buffer, matrix, e.x, e.y + 0.035, e.z, radius, 96, c, fade);
            ring(buffer, matrix, e.x, e.y + 0.055, e.z, radius * 0.66F, 72,
                    new float[]{Math.min(1, c[0] + 0.22F), Math.min(1, c[1] + 0.18F), Math.min(1, c[2] + 0.18F)}, fade);
            // Douze runes angulaires en relief : chaque glyphe possède une hampe et deux branches.
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * i / 12.0 + e.age * 0.012;
                float r = radius * 0.84F;
                double cx = e.x + Math.cos(a) * r;
                double cz = e.z + Math.sin(a) * r;
                double tx = -Math.sin(a), tz = Math.cos(a);
                line(buffer, matrix, cx, e.y + 0.07, cz,
                        cx + Math.cos(a) * 0.18, e.y + 0.07, cz + Math.sin(a) * 0.18, c, fade);
                line(buffer, matrix, cx, e.y + 0.07, cz,
                        cx + tx * 0.13, e.y + 0.07, cz + tz * 0.13, c, fade);
                line(buffer, matrix, cx, e.y + 0.07, cz,
                        cx - tx * 0.13, e.y + 0.07, cz - tz * 0.13, c, fade);
            }
            // Colonne hélicoïdale en volume, formée de deux rubans croisés.
            for (int i = 0; i < 48; i++) {
                double a1 = i * Math.PI * 2 / 48.0 + e.age * 0.09;
                double a2 = (i + 1) * Math.PI * 2 / 48.0 + e.age * 0.09;
                double y1 = e.y + 0.15 + i * 0.055;
                double y2 = e.y + 0.15 + (i + 1) * 0.055;
                double r1 = 0.42 + 0.10 * Math.sin(i * 0.2);
                double r2 = 0.42 + 0.10 * Math.sin((i + 1) * 0.2);
                line(buffer, matrix, e.x + Math.cos(a1) * r1, y1, e.z + Math.sin(a1) * r1,
                        e.x + Math.cos(a2) * r2, y2, e.z + Math.sin(a2) * r2, c, fade);
            }
            if (e.spellId.contains("ailes_dragon")) {
                boolean ice = e.spellId.endsWith("blanc");
                float[] wing = ice ? new float[]{0.40F, 0.82F, 1.0F} : new float[]{0.70F, 0.16F, 1.0F};
                for (int side : new int[]{-1, 1}) {
                    for (int i = 0; i < 22; i++) {
                        double q1 = i / 22.0, q2 = (i + 1) / 22.0;
                        double x1 = side * (0.18 + q1 * 3.25);
                        double x2 = side * (0.18 + q2 * 3.25);
                        double y1 = 0.75 + Math.sin(q1 * Math.PI) * (ice ? 1.5 : 1.85);
                        double y2 = 0.75 + Math.sin(q2 * Math.PI) * (ice ? 1.5 : 1.85);
                        line(buffer, matrix, e.x + x1, e.y + y1, e.z - q1 * 0.8,
                                e.x + x2, e.y + y2, e.z - q2 * 0.8, wing, fade);
                        if (i % 3 == 0) line(buffer, matrix, e.x + x1, e.y + y1, e.z - q1 * 0.8,
                                e.x + side * (0.18 + q1 * 3.0), e.y + y1 + 0.24, e.z - q1 * 1.05, wing, fade);
                    }
                }
            }
        }
            // build() renvoie null si rien n'a été dessiné : jamais de crash sur un tampon vide
            MeshData mesh = buffer.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        } catch (RuntimeException ex) {
            // un effet visuel ne doit jamais faire crasher le jeu
            EFFECTS.clear();
            if (!warned) {
                warned = true;
                CitizenMancie.LOGGER.error("[Citizen Mancie] Erreur de rendu des effets de sorts (effets désactivés pour cette frame)", ex);
            }
        } finally {
            RenderSystem.lineWidth(1.0F);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            poseStack.popPose();
        }
    }

    private static void ring(BufferBuilder b, Matrix4f m, double x, double y, double z,
                             float r, int segments, float[] c, float alpha) {
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments, a2 = Math.PI * 2 * (i + 1) / segments;
            line(b, m, x + Math.cos(a1) * r, y, z + Math.sin(a1) * r,
                    x + Math.cos(a2) * r, y, z + Math.sin(a2) * r, c, alpha);
        }
    }

    private static void line(BufferBuilder b, Matrix4f m,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             float[] c, float alpha) {
        b.addVertex(m, (float)x1, (float)y1, (float)z1).setColor(c[0], c[1], c[2], alpha);
        b.addVertex(m, (float)x2, (float)y2, (float)z2).setColor(c[0], c[1], c[2], alpha);
    }

    private static float[] color(String id) {
        if (id.contains("feu") || id.equals("embrasement") || id.equals("peau_de_braise"))
            return new float[]{1.0F, 0.28F, 0.035F};
        if (id.contains("lumiere") || id.contains("eblouissement") || id.contains("revelation"))
            return new float[]{1.0F, 0.78F, 0.20F};
        if (id.contains("sang")) return new float[]{0.88F, 0.025F, 0.10F};
        if (id.contains("blanc")) return new float[]{0.36F, 0.78F, 1.0F};
        return new float[]{0.62F, 0.12F, 1.0F};
    }

    private static final class Effect {
        final double x, y, z;
        final String spellId;
        final long start = System.currentTimeMillis();
        int age;
        Effect(double x, double y, double z, String spellId) {
            this.x = x; this.y = y; this.z = z; this.spellId = spellId;
        }
        /** Âge en ticks (20/s), indépendant du nombre d'images par seconde. */
        int ageTicks() {
            return (int) ((System.currentTimeMillis() - start) / 50L);
        }
    }
}
