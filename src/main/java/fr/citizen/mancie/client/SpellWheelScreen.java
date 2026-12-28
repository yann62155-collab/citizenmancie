package fr.citizen.mancie.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import fr.citizen.mancie.network.CastSpellPayload;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellLevels;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

public class SpellWheelScreen extends Screen {
   private static final float INNER = 38.0F;
   private static final float OUTER = 100.0F;
   private static final double GAP = 0.025;
   private static final int GOLD = -3562420;
   private static final int DARK = -669774068;
   private final List<Spell> spells = new ArrayList<>();
   private int hovered = -1;
   private boolean done = false;
   private int age = 0;
   private boolean toggleMode = false;

   public SpellWheelScreen() {
      super(Component.literal("Roulette des sorts"));

      for (String id : ClientSpellData.spells()) {
         Spell s = Spell.byId(id);
         if (s != null) {
            this.spells.add(s);
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      this.age++;
      if (this.minecraft != null && !this.toggleMode) {
         if (KeyState.canPoll(ClientEvents.ROULETTE) && !KeyState.isHeld(ClientEvents.ROULETTE)) {
            this.onRouletteReleased();
         }
      }
   }

   private void onRouletteReleased() {
      if (!this.toggleMode) {
         if (this.age <= 6) {
            this.toggleMode = true;
         } else {
            this.castAndClose();
         }
      }
   }

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      if (ClientEvents.ROULETTE.matches(keyCode, scanCode)) {
         this.onRouletteReleased();
         return true;
      } else {
         return super.keyReleased(keyCode, scanCode, modifiers);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.toggleMode && ClientEvents.ROULETTE.matches(keyCode, scanCode)) {
         this.castAndClose();
         return true;
      } else if (this.assignShortcut(SpellShortcuts.slotForKey(keyCode, scanCode))) {
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   private boolean assignShortcut(int slot) {
      if (slot < 0 || this.hovered < 0 || this.hovered >= this.spells.size()) {
         return false;
      }

      SpellShortcuts.toggle(slot, this.spells.get(this.hovered));
      return true;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         this.castAndClose();
         return true;
      } else if (button == 1) {
         this.onClose();
         return true;
      } else if (ClientEvents.ROULETTE.matchesMouse(button)) {
         if (this.toggleMode) {
            this.castAndClose();
         }

         return true;
      } else if (this.assignShortcut(SpellShortcuts.slotForMouse(button))) {
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (ClientEvents.ROULETTE.matchesMouse(button)) {
         this.onRouletteReleased();
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   private void castAndClose() {
      if (!this.done) {
         this.done = true;
         if (this.hovered >= 0 && this.hovered < this.spells.size()) {
            PacketDistributor.sendToServer(new CastSpellPayload(this.spells.get(this.hovered).id()), new CustomPacketPayload[0]);
         }

         this.onClose();
      }
   }

   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      g.fill(0, 0, this.width, this.height, 1342177280);
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      if (this.spells.isEmpty()) {
         this.onClose();
      } else {
         float cx = this.width / 2.0F;
         float cy = this.height / 2.0F;
         int n = this.spells.size();
         double step = (Math.PI * 2) / n;
         double start = (-Math.PI / 2) - step / 2.0;
         double dx = mouseX - cx;
         double dy = mouseY - cy;
         if (dx * dx + dy * dy >= 361.0) {
            double a = Math.atan2(dy, dx) - start;
            a = (a % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2);
            this.hovered = Math.min(n - 1, (int)(a / step));
         } else {
            this.hovered = -1;
         }

         g.flush();
         arc(g, cx, cy, 102.0F, 104.0F, 0.0, Math.PI * 2, -3562420);
         arc(g, cx, cy, 34.0F, 36.0F, 0.0, Math.PI * 2, -3562420);
         arc(g, cx, cy, 0.0F, 34.0F, 0.0, Math.PI * 2, -669774068);

         for (int i = 0; i < n; i++) {
            Spell s = this.spells.get(i);
            double a0 = start + i * step + 0.025;
            double a1 = start + (i + 1) * step - 0.025;
            boolean hov = i == this.hovered;
            boolean cd = ClientSpellData.remainingSeconds(s.id()) > 0 || !enoughMana(s);
            int fill = hov ? withAlpha(s.mancie().color(), cd ? 112 : 200) : -669774068;
            arc(g, cx, cy, 38.0F, 100.0F, a0, a1, fill);
            arc(g, cx, cy, 96.0F, 100.0F, a0, a1, cd ? -11184811 : s.mancie().color());
         }

         for (int i = 0; i < n; i++) {
            Spell s = this.spells.get(i);
            double mid = start + (i + 0.5) * step;
            float r = 69.0F;
            float x = cx + (float)Math.cos(mid) * r;
            float y = cy + (float)Math.sin(mid) * r;
            int cd = ClientSpellData.remainingSeconds(s.id());
            boolean noMana = !enoughMana(s);
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(1.8F, 1.8F, 1.0F);
            String sym = s.mancie().symbol();
            int col = cd <= 0 && !noMana ? (i == this.hovered ? -1 : s.mancie().color()) : -8947849;
            g.drawString(this.font, sym, -this.font.width(sym) / 2, -4, col, false);
            g.pose().popPose();
            String label = cd > 0 ? cd + "s" : "Niv." + ClientSpellData.level(s.id());
            g.drawString(this.font, label, (int)x - this.font.width(label) / 2, (int)y + 10, cd > 0 ? -5592406 : (noMana ? -7712688 : -5715713), true);
            int slot = SpellShortcuts.slotOf(s);
            if (slot >= 0) {
               String tag = "#" + (slot + 1);
               g.drawString(this.font, tag, (int)x - this.font.width(tag) / 2, (int)y - 19, GOLD, true);
            }
         }

         String title = "✦ Roulette des sorts ✦";
         if (this.hovered >= 0) {
            int slot = SpellShortcuts.slotOf(this.spells.get(this.hovered));
            title = slot >= 0
               ? "Raccourci " + (slot + 1) + " : " + SpellShortcuts.keyName(slot)
               : "Appuie sur 1 à 0 pour en faire un raccourci";
         }

         g.drawString(this.font, title, (int)cx - this.font.width(title) / 2, (int)(cy - 100.0F - 30.0F), -3562420, true);
         String manaTxt = "Mana " + (int)ClientSpellData.mana() + " / " + (int)ClientSpellData.maxMana();
         g.drawString(this.font, manaTxt, (int)cx - this.font.width(manaTxt) / 2, (int)(cy - 100.0F - 18.0F), -5715713, true);
         if (this.hovered >= 0) {
            Spell s = this.spells.get(this.hovered);
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0.0F);
            g.pose().scale(2.5F, 2.5F, 1.0F);
            g.drawString(this.font, s.mancie().symbol(), -this.font.width(s.mancie().symbol()) / 2, -4, s.mancie().color(), false);
            g.pose().popPose();
            int y = (int)(cy + 100.0F + 12.0F);
            int lv = ClientSpellData.level(s.id());
            String bonus = lv > 1 ? "  +" + (lv - 1) * 10 + " %" : "";
            this.drawCentered(g, s.displayName() + "  ·  Niveau " + lv + bonus, cx, y, s.mancie().color());
            int cd = ClientSpellData.remainingSeconds(s.id());
            String info = s.mancie().displayName()
               + " · "
               + s.manaCost()
               + " mana"
               + (cd > 0 ? " · recharge " + cd + " s" : (!enoughMana(s) ? " · mana insuffisant" : " · prêt"));
            this.drawCentered(g, info, cx, y + 11, -4673899);
            this.drawCentered(g, s.description(lv), cx, y + 22, -1516097);
            String train = lv >= 10
               ? "Niveau maximum"
               : "Entraînement : " + ClientSpellData.xp(s.id()) + " / " + SpellLevels.xpNeeded(lv) + "  (touche des joueurs ou des mobs)";
            this.drawCentered(g, train, cx, y + 33, -6309734);
         } else {
            this.drawCentered(
               g,
               "Vise un sort, relâche " + ClientEvents.ROULETTE.getTranslatedKeyMessage().getString() + " pour le lancer",
               cx,
               (int)(cy + 100.0F + 12.0F),
               -4673899
            );
         }
      }
   }

   private static boolean enoughMana(Spell s) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.isCreative() ? true : ClientSpellData.mana() >= s.manaCost();
   }

   private void drawCentered(GuiGraphics g, String text, float cx, int y, int color) {
      g.drawString(this.font, text, (int)cx - this.font.width(text) / 2, y, color, true);
   }

   private static int withAlpha(int argb, int alpha) {
      return alpha << 24 | argb & 16777215;
   }

   private static void arc(GuiGraphics g, float cx, float cy, float r1, float r2, double a0, double a1, int color) {
      Matrix4f m = g.pose().last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder b = Tesselator.getInstance().begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      int segs = Math.max(2, (int)Math.ceil((a1 - a0) / 0.06));
      double d = (a1 - a0) / segs;

      for (int i = 0; i < segs; i++) {
         double t0 = a0 + i * d;
         double t1 = t0 + d;
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         float ix0 = cx + c0 * r1;
         float iy0 = cy + s0 * r1;
         float ix1 = cx + c1 * r1;
         float iy1 = cy + s1 * r1;
         float ox0 = cx + c0 * r2;
         float oy0 = cy + s0 * r2;
         float ox1 = cx + c1 * r2;
         float oy1 = cy + s1 * r2;
         b.addVertex(m, ix0, iy0, 0.0F).setColor(color);
         b.addVertex(m, ox0, oy0, 0.0F).setColor(color);
         b.addVertex(m, ox1, oy1, 0.0F).setColor(color);
         b.addVertex(m, ix0, iy0, 0.0F).setColor(color);
         b.addVertex(m, ox1, oy1, 0.0F).setColor(color);
         b.addVertex(m, ix1, iy1, 0.0F).setColor(color);
      }

      MeshData mesh = b.build();
      if (mesh != null) {
         BufferUploader.drawWithShader(mesh);
      }

      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(null);
   }
}
