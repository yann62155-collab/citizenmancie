package fr.citizen.mancie.client.compat;

import fr.citizen.mancie.CitizenMancie;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public final class StormEmitters {
   private static boolean tried = false;
   private static boolean ok = false;
   private static Constructor<?> emitterCtor;
   private static Method addEmitter;
   private static Object emptyExp;
   private static Object engine;
   private static Method id2Emitter;

   private StormEmitters() {
   }

   public static boolean available() {
      if (tried) {
         return ok;
      }

      tried = true;
      if (!ModList.get().isLoaded("particlestorm")) {
         return false;
      }

      try {
         Class<?> emitter = Class.forName("org.mesdag.particlestorm.particle.ParticleEmitter");
         Class<?> exp = Class.forName("org.mesdag.particlestorm.data.molang.MolangExp");
         Class<?> eng = Class.forName("org.mesdag.particlestorm.particle.MolangParticleEngine");
         emitterCtor = emitter.getConstructor(Level.class, Vec3.class, ResourceLocation.class, exp);
         addEmitter = eng.getMethod("_addEmitter", emitter);
         emptyExp = exp.getField("EMPTY").get(null);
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

   public static boolean spawn(String name, Vec3 pos) {
      if (!available()) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return false;
      }

      try {
         ResourceLocation id = ResourceLocation.fromNamespaceAndPath("citizenmancie", name);
         if (id2Emitter.invoke(engine) instanceof Map<?, ?> m && !m.containsKey(id)) {
            return false;
         } else {
            Object e = emitterCtor.newInstance(mc.level, pos, id, emptyExp);
            addEmitter.invoke(null, e);
            return true;
         }
      } catch (ReflectiveOperationException | RuntimeException e) {
         return false;
      }
   }
}
