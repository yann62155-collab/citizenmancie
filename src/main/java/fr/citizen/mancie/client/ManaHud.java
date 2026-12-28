package fr.citizen.mancie.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ManaHud {
   private static final int W = 90;
   private static final int H = 7;
   private static float shown = -1.0F;

   private ManaHud() {
   }

   public static void render(GuiGraphics g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui && !mc.player.isSpectator()) {
         float max = ClientSpellData.maxMana();
         if (!(max <= 0.0F) && !ClientSpellData.spells().isEmpty()) {
            float mana = Math.min(ClientSpellData.mana(), max);
            if (shown < 0.0F) {
               shown = mana;
            }

            shown = shown + (mana - shown) * 0.2F;
            int x = 8;
            int y = g.guiHeight() - 22;
            g.fill(x - 2, y - 2, x + 90 + 2, y + 7 + 2, -3562420);
            g.fill(x - 1, y - 1, x + 90 + 1, y + 7 + 1, -15462644);
            int fill = (int)(90.0F * (shown / max));
            if (fill > 0) {
               g.fillGradient(x, y, x + fill, y + 7, -9456385, -14790728);
               g.fill(x, y, x + fill, y + 1, 1728053247);
            }

            String txt = "✦ " + (int)mana + " / " + (int)max;
            g.drawString(mc.font, txt, x, y - 11, -5715713, true);
         }
      }
   }
}
