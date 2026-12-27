package fr.citizen.mancie.client.compat;

import fr.citizen.mancie.CitizenMancie;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Émetteurs ParticleStorm (format de particules Bedrock), si le mod est installé.
 * Les effets sont décrits dans assets/citizenmancie/particle_definitions/*.json.
 * Lecture par réflexion : aucune dépendance de compilation.
 */
public final class StormEmitters {
    private static boolean tried = false;
    private static boolean ok = false;

    private static Constructor<?> emitterCtor;   // ParticleEmitter(Level, Vec3, ResourceLocation, MolangExp)
    private static Method addEmitter;            // MolangParticleEngine._addEmitter(ParticleEmitter)
    private static Object emptyExp;              // MolangExp.EMPTY
    private static Object engine;                // MolangParticleEngine.INSTANCE
    private static Constructor<?> expCtor;       // MolangExp(String)
    private static int budgetTick = -1;
    private static int used = 0;
    /** Émetteurs créés au maximum par tick, pour ne jamais surcharger le jeu. */
    public static final int BUDGET = 260;
    private static Method id2Emitter;            // Map<ResourceLocation, EmitterPreset> id2Emitter()

    private StormEmitters() {}

    public static boolean available() {
        if (tried) return ok;
        tried = true;
        if (!ModList.get().isLoaded("particlestorm")) return false;
        try {
            Class<?> emitter = Class.forName("org.mesdag.particlestorm.particle.ParticleEmitter");
            Class<?> exp = Class.forName("org.mesdag.particlestorm.data.molang.MolangExp");
            Class<?> eng = Class.forName("org.mesdag.particlestorm.particle.MolangParticleEngine");
            emitterCtor = emitter.getConstructor(Level.class, Vec3.class, ResourceLocation.class, exp);
            addEmitter = eng.getMethod("_addEmitter", emitter);
            emptyExp = exp.getField("EMPTY").get(null);
            expCtor = exp.getConstructor(String.class);
            engine = eng.getField("INSTANCE").get(null);
            id2Emitter = eng.getMethod("id2Emitter");
            ok = true;
            CitizenMancie.LOGGER.info("[Citizen Mancie] ParticleStorm détecté : émetteurs de sorts activés.");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            CitizenMancie.LOGGER.warn("[Citizen Mancie] ParticleStorm présent mais incompatible : {}", e.toString());
            ok = false;
        }
        return ok;
    }

    /** Lance l'émetteur citizenmancie:<name> à la position donnée. Renvoie false s'il n'existe pas. */
    public static boolean spawn(String name, Vec3 pos) {
        return spawn(name, pos, null);
    }

    /**
     * Lance l'émetteur citizenmancie:<name> avec des variables Molang (couleur, taille, vitesse…),
     * par exemple "variable.cr=1;variable.cg=0.5;". Renvoie false si l'émetteur n'existe pas
     * ou si le budget du tick est atteint.
     */
    public static boolean spawn(String name, Vec3 pos, String molang) {
        if (!available()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        int tick = (int) mc.level.getGameTime();
        if (tick != budgetTick) { budgetTick = tick; used = 0; }
        if (used >= BUDGET) return false;
        try {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CitizenMancie.MODID, name);
            Object presets = id2Emitter.invoke(engine);
            if (presets instanceof Map<?, ?> m && !m.containsKey(id)) return false;
            Object exp = molang == null || molang.isEmpty() ? emptyExp : expCtor.newInstance(molang);
            used++;
            Object e = emitterCtor.newInstance(mc.level, pos, id, exp);
            addEmitter.invoke(null, e);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
