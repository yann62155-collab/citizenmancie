package fr.citizen.competences.client;

import net.minecraft.client.Minecraft;

final class ClientHooks {
    private ClientHooks() {}

    static void onState(boolean open) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CompetencesScreen s) {
            s.reload();
        } else if (open && mc.player != null) {
            mc.setScreen(new CompetencesScreen());
        }
    }
}
