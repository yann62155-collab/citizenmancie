package fr.citizen.mancie.client;

import fr.citizen.mancie.network.ChoixPayload;
import fr.citizen.mancie.network.ReponsePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Liste où le joueur coche ce que son sort doit prendre (par exemple les joueurs à invoquer). */
public final class ChoixScreen extends Screen {
   private static final int LARGEUR = 200;
   private static final int HAUTEUR = 20;
   private static final int ECART = 3;
   private final ChoixPayload demande;
   private final List<String> pris = new ArrayList<>();
   private int page;

   private ChoixScreen(ChoixPayload demande) {
      super(Component.literal(demande.titre()));
      this.demande = demande;
   }

   public static void ouvrir(ChoixPayload demande) {
      Minecraft.getInstance().setScreen(new ChoixScreen(demande));
   }

   private int parPage() {
      return Math.max(1, (this.height - 120) / (HAUTEUR + ECART));
   }

   @Override
   protected void init() {
      List<String> options = this.demande.options();
      int n = this.parPage();
      int pages = Math.max(1, (options.size() + n - 1) / n);
      this.page = Math.min(this.page, pages - 1);
      int x = (this.width - LARGEUR) / 2;
      int y = 62;
      for (int i = this.page * n; i < Math.min(options.size(), (this.page + 1) * n); i++) {
         String o = options.get(i);
         String marque = this.pris.contains(o) ? "☑ " : "☐ ";
         this.addRenderableWidget(Button.builder(Component.literal(marque + o), b -> this.cocher(o)).bounds(x, y, LARGEUR, HAUTEUR).build());
         y += HAUTEUR + ECART;
      }

      int bas = this.height - 32;
      if (pages > 1) {
         Button avant = Button.builder(Component.literal("◀"), b -> {
            this.page--;
            this.rebuildWidgets();
         }).bounds(x, bas - HAUTEUR - 4, 30, HAUTEUR).build();
         Button apres = Button.builder(Component.literal("▶"), b -> {
            this.page++;
            this.rebuildWidgets();
         }).bounds(x + LARGEUR - 30, bas - HAUTEUR - 4, 30, HAUTEUR).build();
         avant.active = this.page > 0;
         apres.active = this.page < pages - 1;
         this.addRenderableWidget(avant);
         this.addRenderableWidget(apres);
      }

      Button valider = Button.builder(Component.literal("Valider"), b -> this.valider()).bounds(x, bas, LARGEUR / 2 - 2, HAUTEUR).build();
      valider.active = !this.pris.isEmpty();
      this.addRenderableWidget(valider);
      this.addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> this.onClose()).bounds(x + LARGEUR / 2 + 2, bas, LARGEUR / 2 - 2, HAUTEUR).build());
   }

   private void cocher(String o) {
      if (this.pris.contains(o)) {
         this.pris.remove(o);
      } else if (this.demande.max() == 1) {
         this.pris.clear();
         this.pris.add(o);
      } else if (this.pris.size() < this.demande.max()) {
         this.pris.add(o);
      }

      this.rebuildWidgets();
   }

   private void valider() {
      PacketDistributor.sendToServer(new ReponsePayload(this.demande.sort(), List.copyOf(this.pris)));
      this.onClose();
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      g.drawCenteredString(this.font, this.title, this.width / 2, 24, 0x9CF0A8);
      String aide = this.demande.max() > 1 ? "Choisis jusqu'à " + this.demande.max() + " (" + this.pris.size() + "/" + this.demande.max() + ")" : "Choisis-en un";
      g.drawCenteredString(this.font, Component.literal(aide), this.width / 2, 40, 0xB8C8B8);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
