package fr.citizen.mancie.client.compat;

import fr.citizen.mancie.CitizenMancie;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.util.function.Supplier;

/**
 * Particules lumineuses colorées d'Ars Nouveau (glow, sparkle), si le mod est installé.
 * Lecture par réflexion : aucune dépendance de compilation, rien ne casse si Ars Nouveau est absent.
 */
public final class ArsParticles {
    private static boolean tried = false;
    private static boolean ok = false;

    private static Constructor<?> colorCtor;      // ParticleColor(int r, int g, int b)
    private static Constructor<?> glowCtor;       // ColorParticleTypeData(type, color, disableDepth, size, alpha, age)
    private static Constructor<?> dynamicCtor;    // ColoredDynamicTypeData(type, color, scale, age)
    private static ParticleType<?> glowType;
    private static ParticleType<?> sparkleType;
    private static ParticleType<?> lineType;

    private ArsParticles() {}

    public static boolean available() {
        if (tried) return ok;
        tried = true;
        if (!ModList.get().isLoaded("ars_nouveau")) return false;
        try {
            String base = "com.hollingsworth.arsnouveau.client.particle.";
            Class<?> color = Class.forName(base + "ParticleColor");
            Class<?> colorData = Class.forName(base + "ColorParticleTypeData");
            Class<?> dynamic = Class.forName(base + "ColoredDynamicTypeData");
            Class<?> reg = Class.forName("com.hollingsworth.arsnouveau.client.registry.ModParticles");

            colorCtor = color.getConstructor(int.class, int.class, int.class);
            glowCtor = colorData.getConstructor(ParticleType.class, color, boolean.class, float.class, float.class, int.class);
            dynamicCtor = dynamic.getConstructor(ParticleType.class, color, float.class, int.class);
            glowType = type(reg, "GLOW_TYPE");
            sparkleType = type(reg, "SPARKLE_TYPE");
            lineType = type(reg, "LINE_TYPE");
            ok = glowType != null;
            if (ok) CitizenMancie.LOGGER.info("[Citizen Mancie] Ars Nouveau détecté : particules lumineuses activées.");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Ars Nouveau présent mais incompatible, particules standard utilisées : {}", e.toString());
            ok = false;
        }
        return ok;
    }

    private static ParticleType<?> type(Class<?> reg, String field) {
        try {
            Object holder = reg.getField(field).get(null);
            return (ParticleType<?>) ((Supplier<?>) holder).get();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Object color(int rgb) throws ReflectiveOperationException {
        return colorCtor.newInstance((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255);
    }

    /** Halo lumineux coloré. size ~0.05-0.5, alpha 0-1, age en ticks. */
    public static ParticleOptions glow(int rgb, float size, float alpha, int age, boolean throughWalls) {
        if (!available()) return null;
        try {
            return (ParticleOptions) glowCtor.newInstance(glowType, color(rgb), throughWalls, size, alpha, age);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Étincelle colorée scintillante. */
    public static ParticleOptions sparkle(int rgb, float scale, int age) {
        if (!available() || sparkleType == null) return null;
        try {
            return (ParticleOptions) dynamicCtor.newInstance(sparkleType, color(rgb), scale, age);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Trait lumineux coloré (traînée). */
    public static ParticleOptions line(int rgb, float scale, int age) {
        if (!available() || lineType == null) return null;
        try {
            return (ParticleOptions) dynamicCtor.newInstance(lineType, color(rgb), scale, age);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
