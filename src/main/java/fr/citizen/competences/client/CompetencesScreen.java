package fr.citizen.competences.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.citizen.competences.CitizenCompetences;
import fr.citizen.competences.ModItems;
import fr.citizen.competences.network.ActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Panneau des compétences (touche O, /competences ou le parchemin /citizen), au style royal des menus Citizen :
 * velours bleu nuit, bordures dorées, police Cinzel. Onglets Compétences, Missions et Progression.
 */
public class CompetencesScreen extends Screen {
    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(CitizenCompetences.MODID, path);
    }

    private static final ResourceLocation CADRE = rl("cadre");
    private static final ResourceLocation CADRE_LIGNE = rl("cadre_ligne");
    private static final ResourceLocation PLAQUE = rl("plaque");
    private static final ResourceLocation BTN_NORMAL = rl("bouton_normal");
    private static final ResourceLocation BTN_SURVOL = rl("bouton_survol");
    private static final ResourceLocation BTN_INACTIF = rl("bouton_inactif");
    private static final ResourceLocation BLASON = rl("textures/gui/blason.png");
    private static final ResourceLocation CINZEL = rl("cinzel");
    private static final ResourceLocation CINZEL_TITRE = rl("cinzel_titre");

    // Palette des menus Citizen
    private static final int OR = 0xFFD6AF5A;
    private static final int OR_CLAIR = 0xFFF0D696;
    private static final int TEXTE = 0xFFE2DED2;
    private static final int GRIS = 0xFF9696A5;
    private static final int VERT = 0xFF82C878;
    private static final int FILET = 0xFF5A4B2D;
    private static final int PISTE = 0xFF1C1E30;
    private static final int ROW_H = 26;
    private static final String[] TABS = {"Compétences", "Missions", "Progression"};

    private static int tab = 0; // gardé d'une ouverture à l'autre
    private int scroll = 0, maxScroll = 0;
    private int px, py, pw, ph, innerX, innerR, innerB;
    private final List<Btn> buttons = new ArrayList<>();

    private record Btn(int x, int y, int w, int h, String action, boolean enabled, String tooltip) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    public CompetencesScreen() {
        super(Component.literal("Compétences"));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 12, 380);
        ph = Math.min(height - 12, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        innerX = px + 16;
        innerR = px + pw - 16;
        innerB = py + ph - 8;
    }

    void reload() {
        // Les données sont relues à chaque image.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ texte Cinzel

    private static MutableComponent t(String s) {
        return Component.literal(s).withStyle(Style.EMPTY.withFont(CINZEL));
    }

    private int w(String s) {
        return font.width(t(s));
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, t(s), x, y, color, true);
    }

    private void textRight(GuiGraphics g, String s, int right, int y, int color) {
        text(g, s, right - w(s), y, color);
    }

    private String fit(String s, int maxWidth) {
        if (w(s) <= maxWidth) return s;
        String r = s;
        while (!r.isEmpty() && w(r + "…") > maxWidth) r = r.substring(0, r.length() - 1);
        return r + "…";
    }

    private List<FormattedCharSequence> wrap(String s, int width) {
        return font.split(t(s), width);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.fill(0, 0, width, height, 0x66050814); // voile bleu nuit sur le monde
        g.blitSprite(CADRE, px, py, pw, ph);
        buttons.clear();

        int cx = px + pw / 2;
        JsonObject st = ClientData.state();
        if (st == null) {
            String s = "Chargement…";
            text(g, s, cx - w(s) / 2, py + ph / 2, GRIS);
            return;
        }

        // En-tête : blason, titre, plaque des points
        g.blit(BLASON, px + 14, py + 9, 24, 24, 0f, 0f, 64, 64, 64, 64);
        g.drawString(font, Component.literal("Compétences").withStyle(Style.EMPTY.withFont(CINZEL_TITRE)), px + 44, py + 14, OR_CLAIR, true);
        int points = st.get("points").getAsInt();
        int plW = 100, plX = innerR - plW + 4;
        g.blitSprite(PLAQUE, plX, py + 9, plW, 24);
        String nb = String.valueOf(points);
        String lib = points > 1 ? "points" : "point";
        int tw = w(nb) + 4 + w(lib);
        text(g, nb, plX + (plW - tw) / 2, py + 17, points > 0 ? VERT : GRIS);
        text(g, lib, plX + (plW - tw) / 2 + w(nb) + 4, py + 17, GRIS);

        // Filet doré avec losange
        int fy = py + 38;
        g.fill(innerX, fy, cx - 6, fy + 1, FILET);
        g.fill(cx + 6, fy, innerR, fy + 1, FILET);
        for (int i = 0; i < 4; i++) g.fill(cx - 3 + i, fy - i + 1, cx + 4 - i, fy + i + 1, OR); // losange

        // Onglets
        int ty = py + 45, tabW = (innerR - innerX - 8) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = innerX + i * (tabW + 4);
            boolean on = i == tab;
            boolean hov = mouseX >= tx && mouseX < tx + tabW && mouseY >= ty && mouseY < ty + 15;
            g.blitSprite(on ? BTN_SURVOL : BTN_NORMAL, tx, ty, tabW, 15);
            String name = TABS[i].toUpperCase();
            text(g, name, tx + (tabW - w(name)) / 2, ty + 4, on ? 0xFFFFF0C8 : hov ? OR_CLAIR : OR);
            buttons.add(new Btn(tx, ty, tabW, 15, "tab:" + i, true, null));
        }

        int top = ty + 22;
        int bottom = innerB - 12;
        g.enableScissor(innerX - 6, top - 3, innerR + 6, bottom);
        String hover;
        int contentH;
        if (tab == 1) {
            contentH = renderMissions(g, st, top - scroll);
            hover = null;
        } else if (tab == 2) {
            contentH = renderProgression(g, st, top - scroll);
            hover = null;
        } else {
            String[] h = new String[1];
            contentH = renderStats(g, st, points, top - scroll, mouseX, mouseY, top, bottom, h);
            hover = h[0];
        }
        g.disableScissor();
        maxScroll = Math.max(0, contentH - (bottom - top));
        if (scroll > maxScroll) scroll = maxScroll;
        if (maxScroll > 0) {
            int barH = Math.max(12, (bottom - top) * (bottom - top) / Math.max(1, contentH));
            int barY = top + (bottom - top - barH) * scroll / maxScroll;
            g.fill(innerR + 3, top, innerR + 5, bottom, PISTE);
            g.fill(innerR + 3, barY, innerR + 5, barY + barH, OR);
        }

        String foot = "Touche O  •  Molette pour défiler  •  Échap pour ranger";
        text(g, foot, cx - w(foot) / 2, innerB - 8, GRIS);

        if (hover != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (String part : hover.split("\n")) lines.addAll(font.split(Component.literal(part), 200));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    private void gauge(GuiGraphics g, int x, int y, int w, int value, int max, int color) {
        if (w < 6) return;
        g.fill(x, y, x + w, y + 5, FILET);
        g.fill(x + 1, y + 1, x + w - 1, y + 4, PISTE);
        int fill = max <= 0 ? 0 : (int) ((long) (w - 2) * Math.min(value, max) / max);
        if (fill > 0) g.fill(x + 1, y + 1, x + 1 + fill, y + 4, color);
    }

    private void separator(GuiGraphics g, int y) {
        g.fill(innerX, y, innerR, y + 1, 0x805A4B2D);
    }

    /** Onglet Compétences : améliorations, chance, parchemins et points gagnés par catégorie. */
    private int renderStats(GuiGraphics g, JsonObject st, int points, int y0, int mouseX, int mouseY,
                            int clipTop, int clipBottom, String[] hoverOut) {
        int y = y0;
        int btnW = 96;
        boolean mouseIn = mouseY >= clipTop && mouseY < clipBottom;
        int nivX = innerX + 78;
        for (JsonElement el : st.getAsJsonArray("stats")) {
            JsonObject s = el.getAsJsonObject();
            int lvl = s.get("niveau").getAsInt();
            int max = s.get("max").getAsInt();
            int cout = s.get("cout").getAsInt();
            text(g, s.get("nom").getAsString().toUpperCase(), innerX, y + 1, OR_CLAIR);
            String niv = "Niv. " + lvl + "/" + max;
            text(g, niv, nivX, y + 1, TEXTE);
            int gx = nivX + w(niv) + 8;
            gauge(g, gx, y + 3, innerR - btnW - 10 - gx, lvl, max, OR);
            text(g, fit(s.get("effet").getAsString(), innerR - innerX - btnW - 8), innerX, y + 12, GRIS);
            boolean maxed = cout < 0;
            boolean ok = !maxed && points >= cout;
            String tip = s.get("description").getAsString()
                    + (maxed ? "" : "\nNiveau suivant : " + s.get("suivant").getAsString());
            Btn b = new Btn(innerR - btnW, y + 1, btnW, 18, "ameliorer:" + s.get("id").getAsString(), ok, tip);
            drawButton(g, b, maxed ? "Maximum" : "Améliorer · " + cout, mouseX, mouseY, mouseIn);
            if (mouseIn && (b.contains(mouseX, mouseY) || (mouseX >= innerX && mouseX < b.x() && mouseY >= y && mouseY < y + 22)))
                hoverOut[0] = tip;
            y += ROW_H;
        }

        JsonObject ch = st.getAsJsonObject("chance");
        if (ch != null && ch.get("actif").getAsBoolean()) {
            separator(g, y - 3);
            int cout = ch.get("cout").getAsInt();
            for (int i = 0; i < 3; i++) g.fill(innerX + 2 - i, y + 4 - i + 1, innerX + 3 + i, y + 4 + i + 1, OR);
            for (int i = 0; i < 3; i++) g.fill(innerX + 2 - i, y + 8 - i, innerX + 3 + i, y + 8 - i + 1, OR);
            text(g, ch.get("nom").getAsString().toUpperCase(), innerX + 9, y + 2, OR_CLAIR);
            text(g, fit("Au hasard : " + ch.get("parmi").getAsString(), innerR - innerX - btnW - 8), innerX, y + 13, GRIS);
            Btn b = new Btn(innerR - btnW, y + 2, btnW, 18, "chance", points >= cout,
                    "Améliore d'un niveau une compétence tirée au hasard parmi : " + ch.get("parmi").getAsString());
            drawButton(g, b, "Tenter · " + cout, mouseX, mouseY, mouseIn);
            if (mouseIn && b.contains(mouseX, mouseY)) hoverOut[0] = b.tooltip();
            y += ROW_H + 2;
        }

        // Parchemins de l'Académie : 100 = 1 point, mis en avant dans un petit cadre doré
        if (st.has("parchemins")) {
            int have = 0;
            if (minecraft.player != null) {
                var inv = minecraft.player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    var stack = inv.getItem(i);
                    if (!stack.isEmpty() && stack.is(ModItems.PARCHEMIN.get())) have += stack.getCount();
                }
            }
            int v = st.get("parchemins").getAsInt(), q = Math.max(1, st.get("parPoint").getAsInt());
            g.blitSprite(CADRE_LIGNE, innerX - 5, y - 2, innerR - innerX + 10, 28);
            g.renderItem(new ItemStack(ModItems.PARCHEMIN.get()), innerX + 1, y + 4);
            int tx = innerX + 22;
            text(g, "PARCHEMINS", tx, y + 3, OR_CLAIR);
            String cpt = v + " / " + q;
            int cX = tx + w("PARCHEMINS") + 8;
            text(g, cpt, cX, y + 3, TEXTE);
            int gx = cX + w(cpt) + 8;
            gauge(g, gx, y + 5, innerR - btnW - 10 - gx, v, q, 0xFFC4964A);
            text(g, fit(have > 0 ? have + " sur toi · " + q + " parchemins = 1 point" : "Remis par les professeurs de l'Académie",
                    innerR - tx - btnW - 8), tx, y + 14, GRIS);
            Btn b = new Btn(innerR - btnW, y + 3, btnW, 18, "deposer", have > 0,
                    "Dépose tous les parchemins de ton inventaire. Tous les " + q + " parchemins, tu gagnes 1 point de compétence.");
            drawButton(g, b, have > 0 ? "Déposer · " + have : "Déposer", mouseX, mouseY, mouseIn);
            if (mouseIn && b.contains(mouseX, mouseY)) hoverOut[0] = b.tooltip();
            y += ROW_H + 8;
        }

        text(g, "POINTS GAGNÉS", innerX, y, OR);
        text(g, "total " + st.get("total").getAsInt(), innerX + w("POINTS GAGNÉS") + 8, y, GRIS);
        y += 13;
        JsonArray cats = st.getAsJsonArray("categories");
        int colW = (innerR - innerX) / 2;
        int i = 0;
        for (JsonElement el : cats) {
            JsonObject c = el.getAsJsonObject();
            int x = innerX + (i % 2) * colW;
            int yy = y + (i / 2) * 11;
            g.fill(x, yy + 2, x + 5, yy + 7, 0xFF000000 | c.get("couleur").getAsInt());
            text(g, fit(c.get("nom").getAsString(), colW - 40), x + 9, yy, TEXTE);
            textRight(g, String.valueOf(c.get("points").getAsInt()), x + colW - 10, yy, OR_CLAIR);
            i++;
        }
        y += ((i + 1) / 2) * 11;
        return y - y0;
    }

    /** Onglet Missions : missions définies par le staff sur le site. */
    private int renderMissions(GuiGraphics g, JsonObject st, int y0) {
        int y = y0;
        JsonArray arr = st.has("missions") ? st.getAsJsonArray("missions") : new JsonArray();
        if (arr.isEmpty()) {
            text(g, "Aucune mission pour l'instant.", innerX, y, GRIS);
            return 12;
        }
        int width = innerR - innerX - 6;
        for (JsonElement el : arr) {
            JsonObject m = el.getAsJsonObject();
            int faites = m.get("faites").getAsInt();
            String rec = "+" + m.get("points").getAsInt() + " pts";
            text(g, fit(m.get("nom").getAsString().toUpperCase(), width - w(rec) - 10), innerX, y, OR_CLAIR);
            textRight(g, rec, innerR - 6, y, VERT);
            y += 11;
            String desc = m.get("description").getAsString();
            if (!desc.isEmpty()) {
                for (FormattedCharSequence line : wrap(desc, width)) {
                    g.drawString(font, line, innerX, y, GRIS, true);
                    y += 10;
                }
            }
            boolean auto = m.has("auto") && m.get("auto").getAsBoolean();
            boolean repetable = auto && m.get("repetable").getAsBoolean();
            if (auto) {
                text(g, fit("Objectif : " + m.get("objectif").getAsString(), width), innerX, y, TEXTE);
                y += 11;
                if (faites == 0 || repetable) {
                    int v = m.get("valeur").getAsInt(), q = Math.max(1, m.get("quantite").getAsInt());
                    String c = v + " / " + q;
                    gauge(g, innerX, y + 2, width - w(c) - 8, v, q, OR);
                    textRight(g, c, innerR - 6, y, TEXTE);
                    y += 11;
                }
            }
            String etat = faites > 0
                    ? "✔ Accomplie" + (faites > 1 ? " " + faites + " fois" : "") + (repetable ? " · recommençable" : "")
                    : auto ? "En cours · validée automatiquement" : "À accomplir · validée par le staff";
            text(g, etat, innerX, y, faites > 0 ? VERT : GRIS);
            y += 11;
            separator(g, y + 1);
            y += 7;
        }
        return y - y0;
    }

    /** Onglet Progression : avancement vers le prochain palier de chaque règle. */
    private int renderProgression(GuiGraphics g, JsonObject st, int y0) {
        int y = y0;
        JsonArray arr = st.has("progression") ? st.getAsJsonArray("progression") : new JsonArray();
        if (arr.isEmpty()) {
            text(g, "Rien à suivre pour l'instant.", innerX, y, GRIS);
            return 12;
        }
        String last = null;
        int width = innerR - innerX - 10;
        for (JsonElement el : arr) {
            JsonObject p = el.getAsJsonObject();
            String cat = p.get("categorie").getAsString();
            if (!cat.equals(last)) {
                if (last != null) y += 4;
                g.fill(innerX, y + 2, innerX + 5, y + 7, 0xFF000000 | p.get("couleur").getAsInt());
                text(g, cat.toUpperCase(), innerX + 9, y, OR_CLAIR);
                y += 12;
                last = cat;
            }
            text(g, fit(p.get("nom").getAsString(), width), innerX + 4, y, TEXTE);
            y += 11;
            int v = p.get("valeur").getAsInt(), obj = Math.max(1, p.get("objectif").getAsInt());
            gauge(g, innerX + 4, y, width, v, obj, OR);
            y += 7;
            text(g, fit(p.get("texte").getAsString(), width), innerX + 4, y, GRIS);
            y += 13;
        }
        return y - y0;
    }

    private void drawButton(GuiGraphics g, Btn b, String label, int mx, int my, boolean clickable) {
        boolean hov = clickable && b.enabled() && b.contains(mx, my);
        g.blitSprite(!b.enabled() ? BTN_INACTIF : hov ? BTN_SURVOL : BTN_NORMAL, b.x(), b.y(), b.w(), b.h());
        String s = fit(label.toUpperCase(), b.w() - 8);
        int color = !b.enabled() ? GRIS : hov ? 0xFFFFF0C8 : OR_CLAIR;
        text(g, s, b.x() + (b.w() - w(s)) / 2, b.y() + (b.h() - 8) / 2, color);
        if (clickable) buttons.add(b);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Btn b : buttons) {
                if (!b.contains(mouseX, mouseY)) continue;
                if (b.action().startsWith("tab:")) {
                    int t = Integer.parseInt(b.action().substring(4));
                    if (t != tab) {
                        tab = t;
                        scroll = 0;
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
                    }
                    return true;
                }
                if (b.enabled()) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
                    PacketDistributor.sendToServer(new ActionPayload(b.action()));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (scrollY * 14)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientEvents.OUVRIR.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
