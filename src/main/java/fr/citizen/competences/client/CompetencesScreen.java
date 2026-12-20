package fr.citizen.competences.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.citizen.competences.CitizenCompetences;
import fr.citizen.competences.network.ActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Panneau des compétences (touche O, /competences ou le parchemin /citizen) :
 * onglets Compétences (points + améliorations), Missions et Progression.
 */
public class CompetencesScreen extends Screen {
    private static final ResourceLocation BG =
            ResourceLocation.fromNamespaceAndPath(CitizenCompetences.MODID, "textures/gui/parchemin.png");

    // Palette Citizen : encre brune, rouge sombre, or ancien
    private static final int INK = 0xFF3B2A1A;
    private static final int INK_LIGHT = 0xFF6B5A44;
    private static final int RED = 0xFF7A1A12;
    private static final int GOLD = 0xFFB08D3C;
    private static final int GREEN = 0xFF3F6B2A;
    private static final int ROLL = 22;
    private static final int ROW_H = 24;
    private static final String[] TABS = {"Compétences", "Missions", "Progression"};

    private static int tab = 0; // gardé d'une ouverture à l'autre
    private int scroll = 0, maxScroll = 0;
    private int px, py, pw, ph, rollH, innerX, innerY, innerR, innerB;
    private final List<Btn> buttons = new ArrayList<>();

    private record Btn(int x, int y, int w, int h, String action, boolean enabled, String tooltip) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    public CompetencesScreen() {
        super(Component.literal("Compétences"));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 10, 340);
        ph = Math.min(height - 10, 290);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        rollH = Math.max(12, ROLL * ph / 256);
        innerX = px + 24 * pw / 256 + 4;
        innerR = px + pw - 24 * pw / 256 - 4;
        innerY = py + rollH + 6;
        innerB = py + ph - rollH - 4;
    }

    void reload() {
        // Les données sont relues à chaque image.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int bodyTop = py + rollH;
        int bodyBottom = py + ph - rollH;
        g.blit(BG, px, py, pw, rollH, 0f, 0f, 256, ROLL, 256, 256);
        g.blit(BG, px, bodyTop, pw, bodyBottom - bodyTop, 0f, (float) ROLL, 256, 256 - 2 * ROLL, 256, 256);
        g.blit(BG, px, bodyBottom, pw, rollH, 0f, (float) (256 - ROLL), 256, ROLL, 256, 256);

        buttons.clear();
        int cx = px + pw / 2;
        JsonObject st = ClientData.state();
        if (st == null) {
            String t = "Chargement…";
            g.drawString(font, t, cx - font.width(t) / 2, py + ph / 2, INK_LIGHT, false);
            return;
        }

        // En-tête : points toujours visibles
        int points = st.get("points").getAsInt();
        Component title = Component.literal("Compétences").withStyle(ChatFormatting.BOLD);
        g.drawString(font, title, innerX, innerY, RED, false);
        String pts = points + (points > 1 ? " points" : " point");
        g.drawString(font, Component.literal(pts).withStyle(ChatFormatting.BOLD), innerR - font.width(pts) - 6, innerY,
                points > 0 ? GREEN : INK_LIGHT, false);

        // Onglets
        int ty = innerY + 13, tx = innerX;
        int tabW = (innerR - innerX - 4) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            boolean on = i == tab;
            boolean hov = mouseX >= tx && mouseX < tx + tabW - 2 && mouseY >= ty && mouseY < ty + 14;
            g.fill(tx, ty, tx + tabW - 2, ty + 14, on ? 0xC07A1A12 : hov ? 0x503B2A1A : 0x283B2A1A);
            g.fill(tx, ty + 13, tx + tabW - 2, ty + 14, on ? GOLD : 0x60B08D3C);
            String t = TABS[i];
            g.drawString(font, t, tx + (tabW - 2 - font.width(t)) / 2, ty + 3, on ? 0xFFF0DDB0 : INK, false);
            buttons.add(new Btn(tx, ty, tabW - 2, 14, "tab:" + i, true, null));
            tx += tabW;
        }

        int top = ty + 20;
        int bottom = innerB - 12;
        g.enableScissor(innerX - 2, top - 2, innerR + 2, bottom);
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
            g.fill(innerR + 1, barY, innerR + 3, barY + barH, GOLD);
        }

        String foot = "Touche O • Molette pour défiler • Échap pour ranger";
        g.drawString(font, Component.literal(foot).withStyle(ChatFormatting.ITALIC), cx - font.width(foot) / 2, innerB - 8, INK_LIGHT, false);

        if (hover != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (String part : hover.split("\n")) lines.addAll(font.split(Component.literal(part), 200));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    /** Onglet Compétences : améliorations + chance + points gagnés par catégorie. */
    private int renderStats(GuiGraphics g, JsonObject st, int points, int y0, int mouseX, int mouseY,
                            int clipTop, int clipBottom, String[] hoverOut) {
        int y = y0;
        int btnW = 86;
        boolean mouseIn = mouseY >= clipTop && mouseY < clipBottom;
        for (JsonElement el : st.getAsJsonArray("stats")) {
            JsonObject s = el.getAsJsonObject();
            String nom = s.get("nom").getAsString();
            int lvl = s.get("niveau").getAsInt();
            int max = s.get("max").getAsInt();
            int cout = s.get("cout").getAsInt();
            g.drawString(font, Component.literal(nom).withStyle(ChatFormatting.BOLD), innerX, y, RED, false);
            String niv = "Niv. " + lvl + "/" + max;
            g.drawString(font, niv, innerX + 62, y, INK, false);
            g.drawString(font, fit(s.get("effet").getAsString(), innerR - innerX - btnW - 6), innerX, y + 10, INK_LIGHT, false);
            int gx = innerX + 62 + font.width(niv) + 6, gw = innerR - btnW - 8 - gx;
            if (gw > 10 && max > 0) {
                g.fill(gx, y + 3, gx + gw, y + 6, 0x40B08D3C);
                g.fill(gx, y + 3, gx + gw * lvl / max, y + 6, GOLD);
            }
            boolean maxed = cout < 0;
            boolean ok = !maxed && points >= cout;
            String label = maxed ? "Maximum" : "Améliorer · " + cout;
            String tip = s.get("description").getAsString()
                    + (maxed ? "" : "\nNiveau suivant : " + s.get("suivant").getAsString());
            Btn b = new Btn(innerR - btnW, y, btnW, 18, "ameliorer:" + s.get("id").getAsString(), ok, tip);
            drawButton(g, b, label, mouseX, mouseY, mouseIn);
            if (mouseIn && (b.contains(mouseX, mouseY) || (mouseX >= innerX && mouseX < b.x() && mouseY >= y && mouseY < y + 20)))
                hoverOut[0] = tip;
            y += ROW_H;
        }

        JsonObject ch = st.getAsJsonObject("chance");
        if (ch != null && ch.get("actif").getAsBoolean()) {
            g.fill(innerX, y - 3, innerR, y - 2, 0x60B08D3C);
            int cout = ch.get("cout").getAsInt();
            g.drawString(font, Component.literal("✦ " + ch.get("nom").getAsString()).withStyle(ChatFormatting.BOLD), innerX, y + 1, RED, false);
            g.drawString(font, fit("Au hasard : " + ch.get("parmi").getAsString(), innerR - innerX - btnW - 6), innerX, y + 11, INK_LIGHT, false);
            Btn b = new Btn(innerR - btnW, y + 1, btnW, 18, "chance", points >= cout,
                    "Améliore d'un niveau une compétence tirée au hasard parmi : " + ch.get("parmi").getAsString());
            drawButton(g, b, "Tenter · " + cout, mouseX, mouseY, mouseIn);
            if (mouseIn && b.contains(mouseX, mouseY)) hoverOut[0] = b.tooltip();
            y += ROW_H + 2;
        }

        // Parchemins de l'Académie : 100 = 1 point
        if (st.has("parchemins")) {
            g.fill(innerX, y - 3, innerR, y - 2, 0x60B08D3C);
            int have = 0;
            if (minecraft.player != null) {
                var inv = minecraft.player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    var stack = inv.getItem(i);
                    if (!stack.isEmpty() && stack.is(fr.citizen.competences.ModItems.PARCHEMIN.get())) have += stack.getCount();
                }
            }
            int v = st.get("parchemins").getAsInt(), q = Math.max(1, st.get("parPoint").getAsInt());
            g.drawString(font, Component.literal("Parchemins").withStyle(ChatFormatting.BOLD), innerX, y + 1, RED, false);
            String cpt = v + " / " + q;
            g.drawString(font, cpt, innerX + 62, y + 1, INK, false);
            int gx = innerX + 62 + font.width(cpt) + 6, gw = innerR - btnW - 8 - gx;
            if (gw > 10) {
                g.fill(gx, y + 4, gx + gw, y + 7, 0x40B08D3C);
                g.fill(gx, y + 4, gx + gw * Math.min(v, q) / q, y + 7, GOLD);
            }
            g.drawString(font, fit(have > 0 ? have + " sur toi · " + q + " parchemins = 1 point" : "Remis par les professeurs de l'Académie",
                    innerR - innerX - btnW - 6), innerX, y + 11, INK_LIGHT, false);
            Btn b = new Btn(innerR - btnW, y + 1, btnW, 18, "deposer", have > 0,
                    "Dépose tous les parchemins de ton inventaire. Tous les " + q + " parchemins, tu gagnes 1 point de compétence.");
            drawButton(g, b, have > 0 ? "Déposer · " + have : "Déposer", mouseX, mouseY, mouseIn);
            if (mouseIn && b.contains(mouseX, mouseY)) hoverOut[0] = b.tooltip();
            y += ROW_H + 2;
        }

        g.fill(innerX, y - 2, innerR, y - 1, GOLD);
        y += 3;
        g.drawString(font, "Points gagnés (total " + st.get("total").getAsInt() + ")", innerX, y, INK, false);
        y += 11;
        for (JsonElement el : st.getAsJsonArray("categories")) {
            JsonObject c = el.getAsJsonObject();
            int color = 0xFF000000 | darken(c.get("couleur").getAsInt());
            g.fill(innerX, y + 2, innerX + 4, y + 6, color);
            g.drawString(font, c.get("nom").getAsString(), innerX + 8, y, INK_LIGHT, false);
            String v = String.valueOf(c.get("points").getAsInt());
            g.drawString(font, v, innerR - 6 - font.width(v), y, INK, false);
            y += 10;
        }
        return y - y0;
    }

    /** Onglet Missions : missions définies par le staff sur le site. */
    private int renderMissions(GuiGraphics g, JsonObject st, int y0) {
        int y = y0;
        JsonArray arr = st.has("missions") ? st.getAsJsonArray("missions") : new JsonArray();
        if (arr.isEmpty()) {
            g.drawString(font, "Aucune mission pour l'instant.", innerX, y, INK_LIGHT, false);
            return 12;
        }
        for (JsonElement el : arr) {
            JsonObject m = el.getAsJsonObject();
            int faites = m.get("faites").getAsInt();
            String rec = "+" + m.get("points").getAsInt() + " pts";
            g.drawString(font, Component.literal(fit(m.get("nom").getAsString(), innerR - innerX - font.width(rec) - 16))
                    .withStyle(ChatFormatting.BOLD), innerX, y, RED, false);
            g.drawString(font, rec, innerR - 6 - font.width(rec), y, GREEN, false);
            y += 10;
            String desc = m.get("description").getAsString();
            if (!desc.isEmpty()) {
                for (FormattedCharSequence line : font.split(Component.literal(desc), innerR - innerX - 6)) {
                    g.drawString(font, line, innerX, y, INK_LIGHT, false);
                    y += 9;
                }
            }
            boolean auto = m.has("auto") && m.get("auto").getAsBoolean();
            boolean repetable = auto && m.get("repetable").getAsBoolean();
            if (auto) {
                g.drawString(font, fit("Objectif : " + m.get("objectif").getAsString(), innerR - innerX - 6), innerX, y, INK, false);
                y += 10;
                if (faites == 0 || repetable) {
                    int v = m.get("valeur").getAsInt(), q = Math.max(1, m.get("quantite").getAsInt());
                    int bw = innerR - innerX - 50;
                    g.fill(innerX, y + 1, innerX + bw, y + 5, 0x40B08D3C);
                    g.fill(innerX, y + 1, innerX + (int) ((long) bw * Math.min(v, q) / q), y + 5, GOLD);
                    g.drawString(font, v + " / " + q, innerX + bw + 6, y - 1, INK, false);
                    y += 9;
                }
            }
            String etat = faites > 0
                    ? "✔ Accomplie" + (faites > 1 ? " " + faites + " fois" : "") + (repetable ? " · recommençable" : "")
                    : auto ? "En cours · validée automatiquement" : "À accomplir · validée par le staff";
            g.drawString(font, Component.literal(etat).withStyle(ChatFormatting.ITALIC), innerX, y, faites > 0 ? GREEN : INK, false);
            y += 10;
            g.fill(innerX, y + 1, innerR, y + 2, 0x60B08D3C);
            y += 6;
        }
        return y - y0;
    }

    /** Onglet Progression : avancement vers le prochain palier de chaque règle. */
    private int renderProgression(GuiGraphics g, JsonObject st, int y0) {
        int y = y0;
        JsonArray arr = st.has("progression") ? st.getAsJsonArray("progression") : new JsonArray();
        if (arr.isEmpty()) {
            g.drawString(font, "Rien à suivre pour l'instant.", innerX, y, INK_LIGHT, false);
            return 12;
        }
        String last = null;
        for (JsonElement el : arr) {
            JsonObject p = el.getAsJsonObject();
            String cat = p.get("categorie").getAsString();
            if (!cat.equals(last)) {
                if (last != null) y += 3;
                int color = 0xFF000000 | darken(p.get("couleur").getAsInt());
                g.drawString(font, Component.literal(cat).withStyle(ChatFormatting.BOLD), innerX, y, color, false);
                y += 11;
                last = cat;
            }
            g.drawString(font, fit(p.get("nom").getAsString(), innerR - innerX - 6), innerX + 4, y, INK, false);
            y += 10;
            int v = p.get("valeur").getAsInt(), obj = Math.max(1, p.get("objectif").getAsInt());
            int bw = innerR - innerX - 10;
            g.fill(innerX + 4, y, innerX + 4 + bw, y + 4, 0x40B08D3C);
            g.fill(innerX + 4, y, innerX + 4 + (int) ((long) bw * Math.min(v, obj) / obj), y + 4, GOLD);
            y += 6;
            g.drawString(font, fit(p.get("texte").getAsString(), innerR - innerX - 6), innerX + 4, y, INK_LIGHT, false);
            y += 12;
        }
        return y - y0;
    }

    /** Assombrit une couleur claire pour rester lisible sur le parchemin. */
    private static int darken(int rgb) {
        int r = (rgb >> 16) & 0xFF, gr = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        return ((r * 7 / 10) << 16) | ((gr * 7 / 10) << 8) | (b * 7 / 10);
    }

    private void drawButton(GuiGraphics g, Btn b, String label, int mx, int my, boolean clickable) {
        boolean hov = clickable && b.enabled() && b.contains(mx, my);
        int bg = !b.enabled() ? 0x30594A35 : hov ? 0xFF7A1A12 : 0xC03B2A1A;
        g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
        int border = b.enabled() ? GOLD : 0x80594A35;
        g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, border);
        g.fill(b.x(), b.y() + b.h() - 1, b.x() + b.w(), b.y() + b.h(), border);
        g.fill(b.x(), b.y(), b.x() + 1, b.y() + b.h(), border);
        g.fill(b.x() + b.w() - 1, b.y(), b.x() + b.w(), b.y() + b.h(), border);
        int color = b.enabled() ? (hov ? 0xFFFFE8A8 : 0xFFE8D2A0) : INK_LIGHT;
        String t = fit(label, b.w() - 6);
        g.drawString(font, t, b.x() + (b.w() - font.width(t)) / 2, b.y() + 5, color, false);
        if (clickable) buttons.add(b);
    }

    private String fit(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String t = text;
        while (!t.isEmpty() && font.width(t + "…") > maxWidth) t = t.substring(0, t.length() - 1);
        return t + "…";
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
