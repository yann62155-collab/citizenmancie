package fr.citizen.mancie.client;

import fr.citizen.mancie.network.ChoixMondePayload;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Choix du monde où mènera la Porte des six mancies. */
public final class PorteMondesScreen extends Screen {
   private static final int VIOLET = 0xD8B0FF;
   private static final int LARGEUR = 180;
   private static final int HAUTEUR = 20;
   private static final int ECART = 4;
   private final List<String> mondes;
   private int page;

   private PorteMondesScreen(List<String> mondes) {
      super(Component.literal("Porte des six mancies"));
      this.mondes = mondes;
   }

   public static void ouvrir(List<String> mondes) {
      Minecraft.getInstance().setScreen(new PorteMondesScreen(mondes));
   }

   private int parPage() {
      return Math.max(1, (this.height - 110) / (HAUTEUR + ECART));
   }

   @Override
   protected void init() {
      int n = this.parPage();
      int pages = Math.max(1, (this.mondes.size() + n - 1) / n);
      this.page = Math.min(this.page, pages - 1);
      int x = (this.width - LARGEUR) / 2;
      int y = 62;
      for (int i = this.page * n; i < Math.min(this.mondes.size(), (this.page + 1) * n); i++) {
         String monde = this.mondes.get(i);
         this.addRenderableWidget(Button.builder(Component.literal(joli(monde)), b -> this.choisir(monde)).bounds(x, y, LARGEUR, HAUTEUR).build());
         y += HAUTEUR + ECART;
      }

      int bas = this.height - 32;
      if (pages > 1) {
         Button avant = Button.builder(Component.literal("◀"), b -> {
            this.page--;
            this.rebuildWidgets();
         }).bounds(x, bas, 30, HAUTEUR).build();
         Button apres = Button.builder(Component.literal("▶"), b -> {
            this.page++;
            this.rebuildWidgets();
         }).bounds(x + LARGEUR - 30, bas, 30, HAUTEUR).build();
         avant.active = this.page > 0;
         apres.active = this.page < pages - 1;
         this.addRenderableWidget(avant);
         this.addRenderableWidget(apres);
      }

      this.addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> this.onClose()).bounds(x + 36, bas, LARGEUR - 72, HAUTEUR).build());
   }

   private void choisir(String monde) {
      PacketDistributor.sendToServer(new ChoixMondePayload(monde));
      this.onClose();
   }

   /** « citizen_capitale » devient « Citizen capitale ». */
   static String joli(String monde) {
      String s = switch (monde) {
         case "overworld" -> "Monde principal";
         case "nether" -> "Nether";
         case "end" -> "End";
         default -> monde.substring(monde.indexOf(':') + 1).replace('_', ' ');
      };
      return s.isEmpty() ? monde : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      g.drawCenteredString(this.font, Component.literal("✦ Porte des six mancies ✦"), this.width / 2, 24, VIOLET);
      g.drawCenteredString(this.font, Component.literal("Choisis le monde où mènera la porte"), this.width / 2, 40, 0xB8B0C8);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
