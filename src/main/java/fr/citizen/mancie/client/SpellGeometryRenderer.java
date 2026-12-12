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
            drawSpellSignature(buffer, matrix, e, fade, c);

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


    /** Géométrie 3D dédiée à chaque sort : ces formes complètent le sceau commun. */
    private static void drawSpellSignature(BufferBuilder b, Matrix4f m, Effect e, float fade, float[] c) {
        double x = e.x, y = e.y, z = e.z;
        float pulse = 0.75F + 0.25F * (float)Math.sin(e.age * 0.24);
        float a = fade * pulse;
        switch (e.spellId) {
            case "trait_de_feu" -> {
                // Lance de feu : trois arêtes torsadées convergent vers une pointe.
                for (int i = 0; i < 3; i++) {
                    double ang = i * Math.PI * 2 / 3 + e.age * 0.06;
                    double sx = Math.cos(ang) * 0.38, sy = Math.sin(ang) * 0.38;
                    line(b,m,x+sx,y+0.45+sy,z+0.2,x+sx*0.35,y+0.45+sy*0.35,z+2.7,c,a);
                    line(b,m,x+sx*0.35,y+0.45+sy*0.35,z+2.7,x,y+0.45,z+3.35,c,a);
                }
                ring(b,m,x,y+0.45,z+1.1,0.42F,32,c,a);
                ring(b,m,x,y+0.45,z+2.1,0.25F,24,c,a);
            }
            case "embrasement" -> {
                // Couronne d'explosion et colonnes verticales.
                ring(b,m,x,y+0.12,z,2.7F,96,c,a);
                for(int i=0;i<16;i++){
                    double q=i*Math.PI*2/16+e.age*0.025, dx=Math.cos(q), dz=Math.sin(q);
                    line(b,m,x+dx*1.1,y+0.15,z+dz*1.1,x+dx*1.1,y+2.1,z+dz*1.1,c,a);
                    line(b,m,x+dx*1.1,y+2.1,z+dz*1.1,x+dx*1.65,y+1.45,z+dz*1.65,c,a);
                }
            }
            case "peau_de_braise" -> {
                // Armure sphérique en méridiens et parallèles.
                for(int j=0;j<5;j++){
                    double ang=j*Math.PI/5+e.age*0.025;
                    for(int i=0;i<48;i++){
                        double p1=Math.PI*i/48, p2=Math.PI*(i+1)/48;
                        double r1=0.82*Math.sin(p1), r2=0.82*Math.sin(p2);
                        line(b,m,x+Math.cos(ang)*r1,y+0.95+0.95*Math.cos(p1),z+Math.sin(ang)*r1,
                            x+Math.cos(ang)*r2,y+0.95+0.95*Math.cos(p2),z+Math.sin(ang)*r2,c,a);
                    }
                }
                for(int j=1;j<5;j++) ring(b,m,x,y+0.95+(j-2.5)*0.34,z,(float)(0.82*Math.sin(j*Math.PI/5)),48,c,a);
            }
            case "lumiere_guerisseuse" -> {
                // Croix volumétrique et quatre orbites d'étoiles.
                line(b,m,x-1.5,y+1.0,z,x+1.5,y+1.0,z,c,a);
                line(b,m,x,y-0.1,z,x,y+2.1,z,c,a);
                line(b,m,x,y+1.0,z-1.1,x,y+1.0,z+1.1,c,a);
                for(int i=0;i<4;i++){
                    double q=e.age*0.08+i*Math.PI/2;
                    double ox=Math.cos(q)*1.25, oz=Math.sin(q)*1.25;
                    line(b,m,x+ox-0.18,y+1.25,z+oz,x+ox+0.18,y+1.25,z+oz,c,a);
                    line(b,m,x+ox,y+1.07,z+oz,x+ox,y+1.43,z+oz,c,a);
                }
            }
            case "eblouissement" -> {
                // Étoile à douze rayons sur plusieurs plans.
                for(int i=0;i<12;i++){
                    double q=i*Math.PI/6+e.age*0.018;
                    double dx=Math.cos(q), dz=Math.sin(q);
                    line(b,m,x-dx*0.25,y+1.0-dz*0.25,z-dz*0.25,
                        x+dx*3.1,y+1.0+Math.sin(q*3)*0.35,z+dz*3.1,c,a);
                    line(b,m,x,y+0.2,z,x+dx*1.7,y+1.0+dz*0.8,z+dz*1.7,c,a);
                }
            }
            case "revelation" -> {
                // Sphères concentriques qui évoquent une onde de détection.
                for(int j=0;j<4;j++){
                    float r=0.65F+j*0.52F;
                    ring(b,m,x,y+0.9,z,r,64,c,a);
                    for(int i=0;i<32;i++){
                        double q=i*Math.PI/16+e.age*0.012;
                        double px=x+Math.cos(q)*r, pz=z+Math.sin(q)*r;
                        line(b,m,px,y+0.9-r*0.35,pz,px,y+0.9+r*0.35,pz,c,a);
                    }
                }
            }
            case "drain_de_sang" -> {
                // Six rubans aspirés vers le cœur du sceau.
                for(int i=0;i<6;i++){
                    double q=i*Math.PI/3+e.age*0.035;
                    double sx=Math.cos(q)*2.8, sz=Math.sin(q)*2.8;
                    line(b,m,x+sx,y+0.15,z+sz,x+sx*0.55,y+1.1,z+sz*0.55,c,a);
                    line(b,m,x+sx*0.55,y+1.1,z+sz*0.55,x,y+0.8,z,c,a);
                }
            }
            case "lame_de_sang" -> {
                // Lame verticale avec garde et pointe.
                line(b,m,x,y+0.1,z,x,y+3.0,z,c,a);
                line(b,m,x-0.65,y+0.55,z,x+0.65,y+0.55,z,c,a);
                line(b,m,x,y+3.0,z,x-0.28,y+2.35,z+0.12,c,a);
                line(b,m,x,y+3.0,z,x+0.28,y+2.35,z-0.12,c,a);
                line(b,m,x-0.65,y+0.55,z,x-0.38,y+0.25,z,c,a);
                line(b,m,x+0.65,y+0.55,z,x+0.38,y+0.25,z,c,a);
            }
            case "pacte_de_sang" -> {
                // Trois anneaux orbitaux inclinés autour du lanceur.
                for(int j=0;j<3;j++){
                    double tilt=j*Math.PI/3+e.age*0.018;
                    for(int i=0;i<64;i++){
                        double p1=i*Math.PI*2/64, p2=(i+1)*Math.PI*2/64;
                        double x1=Math.cos(p1)*1.65, z1=Math.sin(p1)*1.65;
                        double x2=Math.cos(p2)*1.65, z2=Math.sin(p2)*1.65;
                        line(b,m,x+x1,y+1.0+Math.sin(tilt)*z1,z+Math.cos(tilt)*z1,
                            x+x2,y+1.0+Math.sin(tilt)*z2,z+Math.cos(tilt)*z2,c,a);
                    }
                }
            }
            case "souffle_dragon_blanc", "souffle_dragon_noir" -> {
                // Cône de souffle composé de trois arêtes et de cercles transversaux.
                for(int i=0;i<3;i++){
                    double q=i*Math.PI*2/3+e.age*0.02;
                    line(b,m,x,y+1.0,z,x+Math.cos(q)*2.3,y+1.0+Math.sin(q)*2.3,z+3.2,c,a);
                }
                for(int j=1;j<=5;j++){
                    double d=j/5.0;
                    ring(b,m,x,y+1.0,z+(float)(d*3.2),(float)(d*2.3),48,c,a);
                }
            }
            case "rugissement_dragon_blanc", "rugissement_dragon_noir" -> {
                // Trois ondes de choc verticales et sphériques.
                for(int j=0;j<3;j++){
                    float r=1.0F+j*0.75F+(e.age%8)*0.035F;
                    ring(b,m,x,y+0.15F+j*0.42F,z,r,64,c,a);
                    ring(b,m,x,y+1.0F,z,r*0.72F,64,c,a);
                }
            }
            case "ailes_dragon_blanc", "ailes_dragon_noir" -> {
                // L'arc des ailes est complété par des nervures géométriques propres.
                for(int side:new int[]{-1,1}){
                    for(int i=0;i<8;i++){
                        double q=i/8.0;
                        double wx=side*(0.2+q*3.0), wy=0.8+Math.sin(q*Math.PI)*1.6;
                        line(b,m,x+side*0.2,y+0.85,z,x+wx,y+wy,z-q*0.9,c,a);
                        line(b,m,x+wx,y+wy,z-q*0.9,x+side*(0.2+q*2.7),y+wy-0.35,z-q*1.2,c,a);
                    }
                }
            }
            default -> { }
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
