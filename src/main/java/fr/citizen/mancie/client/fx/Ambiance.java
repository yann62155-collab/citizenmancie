package fr.citizen.mancie.client.fx;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Ciel de sang, secousses de caméra, joueurs cachés et vue extérieure, demandés à chaque tick par les grands sorts ; sans demande, tout revient à la normale. */
@EventBusSubscriber(modid = "citizenmancie", value = Dist.CLIENT)
public final class Ambiance {
   private static float voile;
   private static float voileO;
   private static float voileVoulu;
   private static float secousse;
   private static float secousseO;
   private static float secousseVoulue;
   private static int temps;
   private static Set<Integer> caches = Set.of();
   private static Set<Integer> cachesVoulus = new HashSet<>();
   private static boolean vueVoulue;
   private static boolean vueForcee;

   private Ambiance() {
   }

   /** Cache ce joueur jusqu'au prochain tick : il est devenu autre chose. */
   public static void cacher(int id) {
      cachesVoulus.add(id);
   }

   /** Passe en vue extérieure tant que c'est demandé, puis rend la vue d'avant. */
   public static void vueExterieure() {
      vueVoulue = true;
   }

   public static void secouer(double s) {
      secousseVoulue = Math.max(secousseVoulue, (float)Math.clamp(s, 0.0, 1.0));
   }

   public static void demander(double v, double s) {
      voileVoulu = Math.max(voileVoulu, (float)Math.clamp(v, 0.0, 1.0));
      secousseVoulue = Math.max(secousseVoulue, (float)Math.clamp(s, 0.0, 1.0));
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent.Pre event) {
      if (!Minecraft.getInstance().isPaused()) {
         voileO = voile;
         secousseO = secousse;
         voile = voileVoulu;
         secousse = secousseVoulue;
         voileVoulu = 0.0F;
         secousseVoulue = 0.0F;
         temps++;
         caches = cachesVoulus;
         cachesVoulus = new HashSet<>();
         reglerVue(Minecraft.getInstance());
         vueVoulue = false;
      }
   }

   private static void reglerVue(Minecraft mc) {
      if (vueVoulue && !vueForcee && mc.options.getCameraType().isFirstPerson()) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         vueForcee = true;
      } else if (!vueVoulue && vueForcee) {
         vueForcee = false;
         if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayer(RenderPlayerEvent.Pre event) {
      if (caches.contains(event.getEntity().getId())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onHand(RenderHandEvent event) {
      if (Minecraft.getInstance().player != null && caches.contains(Minecraft.getInstance().player.getId())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onFog(ViewportEvent.ComputeFogColor event) {
      float v = 0.92F * Mth.lerp((float)event.getPartialTick(), voileO, voile);
      if (v > 0.0F) {
         event.setRed(Mth.lerp(v, event.getRed(), 0.2F));
         event.setGreen(Mth.lerp(v, event.getGreen(), 0.005F));
         event.setBlue(Mth.lerp(v, event.getBlue(), 0.015F));
      }
   }

   @SubscribeEvent
   public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
      float pt = (float)event.getPartialTick();
      // Suit le réglage « Effets de distorsion » du joueur.
      float s = Mth.lerp(pt, secousseO, secousse) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
      if (s > 0.0F) {
         double q = (temps + pt) * 2.3;
         event.setPitch(event.getPitch() + (float)Math.sin(q * 2.3 + 1.0) * s * 5.0F);
         event.setYaw(event.getYaw() + (float)Math.sin(q * 1.7) * s * 5.0F);
         event.setRoll(event.getRoll() + (float)Math.sin(q * 1.1 + 2.0) * s * 4.0F);
      }
   }

   /** Assombrit le monde, mais pas l'interface. */
   @SubscribeEvent
   public static void onGui(RenderGuiEvent.Pre event) {
      float v = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(true), voileO, voile);
      int a = (int)(v * 48.0F);
      if (a > 0) {
         event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), a << 24 | 0x200004);
      }
   }
}
