package fr.citizen.mancie.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Barre de mana en bas à gauche de l'écran, visible seulement pour les manciens. */
public final class ManaHud {
    private static final int W = 90;
    private static final int H = 7;

    private static float shown = -1;

    private ManaHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        float max = ClientSpellData.maxMana();
        if (max <= 0 || ClientSpellData.spells().isEmpty()) return;
        float mana = Math.min(ClientSpellData.mana(), max);

        // animation douce de la barre
        if (shown < 0) shown = mana;
        shown += (mana - shown) * 0.2f;

        int x = 8;
        int y = g.guiHeight() - 22;

        // cadre or ancien + fond sombre
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFFC9A44C);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF140F0C);

        int fill = (int) (W * (shown / max));
        if (fill > 0) {
            g.fillGradient(x, y, x + fill, y + H, 0xFF6FB4FF, 0xFF1E4FB8);
            g.fill(x, y, x + fill, y + 1, 0x66FFFFFF); // reflet
        }

        String txt = "✦ " + (int) mana + " / " + (int) max;
        g.drawString(mc.font, txt, x, y - 11, 0xFFA8C8FF, true);
    }
}
