package fr.citizen.mancie.client;

import fr.citizen.mancie.client.compat.EpicFightBody;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

public final class ClientEvents {
   public static final KeyMapping ROULETTE = new KeyMapping("key.citizenmancie.roulette", Type.KEYSYM, 71, "key.categories.citizenmancie");
   /** Ordres aux serviteurs : seule, ils s'arrêtent ou repartent ; avec Maj, ils attaquent tout le monde ou épargnent la faction. */
   public static final KeyMapping ORDRES = new KeyMapping("key.citizenmancie.ordres", Type.KEYSYM, 72, "key.categories.citizenmancie");

   private ClientEvents() {
   }

   private static boolean necromancien() {
      for (String id : ClientSpellData.spells()) {
         fr.citizen.mancie.spell.Spell s = fr.citizen.mancie.spell.Spell.byId(id);
         if (s != null && s.mancie() == fr.citizen.mancie.spell.Mancie.NECROMANCIE) {
            return true;
         }
      }

      return false;
   }

   @EventBusSubscriber(modid = "citizenmancie", value = Dist.CLIENT)
   public static final class GameBus {
      @SubscribeEvent
      public static void onTick(Post event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            while (ClientEvents.ROULETTE.consumeClick()) {
               if (mc.screen == null && !ClientSpellData.spells().isEmpty()) {
                  mc.setScreen(new SpellWheelScreen());
               }
            }

            SpellShortcuts.tick(mc);
            while (ClientEvents.ORDRES.consumeClick()) {
               if (mc.screen == null && necromancien()) {
                  net.neoforged.neoforge.network.PacketDistributor.sendToServer(new fr.citizen.mancie.network.OrdrePayload(net.minecraft.client.gui.screens.Screen.hasShiftDown() ? 1 : 0));
               }
            }

            if (!mc.isPaused()) {
               ClientWings.tick(mc.level);
            }
         }
      }

      @SubscribeEvent
      public static void onMovement(MovementInputUpdateEvent event) {
         if (Minecraft.getInstance().screen instanceof SpellWheelScreen && event.getEntity() instanceof LocalPlayer player) {
            WheelMovement.apply(player, event.getInput());
         }

         if (event.getEntity() instanceof LocalPlayer player) {
            ClientWings.onInput(player, event.getInput());
         }
      }

      @SubscribeEvent
      public static void onLogout(LoggingOut event) {
         ClientSpellData.reset();
         ClientWings.reset();
      }
   }

   @EventBusSubscriber(modid = "citizenmancie", bus = Bus.MOD, value = Dist.CLIENT)
   public static final class ModBus {
      @SubscribeEvent
      public static void onSetup(FMLClientSetupEvent event) {
         event.enqueueWork(EpicFightBody::init);
      }

      @SubscribeEvent
      public static void onKeys(RegisterKeyMappingsEvent event) {
         event.register(ClientEvents.ROULETTE);
         event.register(ClientEvents.ORDRES);

         for (KeyMapping key : SpellShortcuts.KEYS) {
            event.register(key);
         }
      }

      @SubscribeEvent
      public static void onRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
         event.registerEntityRenderer(fr.citizen.mancie.spell.ModEntites.MORT.get(), ServiteurRenderer::new);
      }

      @SubscribeEvent
      public static void onGuiLayers(RegisterGuiLayersEvent event) {
         event.registerAboveAll(ResourceLocation.fromNamespaceAndPath("citizenmancie", "mana"), ManaHud::render);
      }
   }
}
