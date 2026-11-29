package fr.citizen.competences.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.citizen.competences.CitizenCompetences;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Touche O (modifiable dans Options > Commandes) : ouvre les compétences, comme /competences. */
public final class ClientEvents {
    public static final KeyMapping OUVRIR = new KeyMapping(
            "key.citizencompetences.open",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "key.categories.citizencompetences");

    private ClientEvents() {}

    @EventBusSubscriber(modid = CitizenCompetences.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(OUVRIR);
        }
    }

    @EventBusSubscriber(modid = CitizenCompetences.MODID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            while (OUVRIR.consumeClick()) {
                if (mc.screen != null) continue;
                // Même point d'entrée que la commande (et que le parchemin /citizen).
                mc.player.connection.sendCommand("competences");
            }
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientData.reset();
        }
    }
}
