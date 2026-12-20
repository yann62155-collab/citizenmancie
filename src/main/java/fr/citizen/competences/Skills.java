package fr.citizen.competences;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.citizen.competences.network.Net;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Améliorations, gains de points et application des bonus. Thread du serveur uniquement. */
public final class Skills {
    private Skills() {}

    /** Réduction de faim (0..0,75) par joueur en ligne, lue chaque tick. */
    private static final Map<UUID, Double> FAIM = new HashMap<>();

    public static final int OR = 0xD4AF37;
    public static final int ROUGE = 0xB0141E;
    public static final int GRIS = 0x9A8F7A;

    // ------------------------------------------------------------------ valeurs

    public static int niveauEffectif(Store.Joueur j, String stat) {
        Config.Stat s = Config.get().ameliorations.get(stat);
        if (s == null || !s.actif) return 0;
        return Math.min(j.niveau(stat), s.niveauMax);
    }

    public static double bonus(Store.Joueur j, String stat) {
        Config.Stat s = Config.get().ameliorations.get(stat);
        if (s == null) return 0;
        return bonusPourNiveau(stat, s, niveauEffectif(j, stat));
    }

    static double bonusPourNiveau(String stat, Config.Stat s, int niveau) {
        double v = s.bonusParNiveau * niveau;
        return switch (stat) {
            case "mana", "endurance" -> Math.min(75, v);
            case "vitesse" -> Math.min(50, v);
            default -> v;
        };
    }

    static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) return String.valueOf((long) Math.rint(v));
        return String.format(Locale.FRANCE, "%.1f", v);
    }

    public static String effet(String stat, double v) {
        if (v <= 0) return "Aucun bonus";
        return switch (stat) {
            case "vie" -> "+" + fmt(v / 2) + (v / 2 > 1 ? " cœurs" : " cœur");
            case "force" -> "+" + fmt(v) + " dégâts";
            case "mana" -> "-" + fmt(v) + " % de recharge des sorts";
            case "endurance" -> "-" + fmt(v) + " % de faim";
            case "vitesse" -> "+" + fmt(v) + " % de vitesse";
            default -> fmt(v);
        };
    }

    // ------------------------------------------------------------------ application en jeu

    /** Applique tous les bonus du joueur (connexion, réapparition, changement de réglages…). */
    public static void apply(ServerPlayer p) {
        Store.Joueur j = Store.get(p);
        float before = p.getMaxHealth();
        setModifier(p, Attributes.MAX_HEALTH, "vie", bonus(j, "vie"), AttributeModifier.Operation.ADD_VALUE);
        setModifier(p, Attributes.ATTACK_DAMAGE, "force", bonus(j, "force"), AttributeModifier.Operation.ADD_VALUE);
        setModifier(p, Attributes.MOVEMENT_SPEED, "vitesse", bonus(j, "vitesse") / 100.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        float after = p.getMaxHealth();
        if (after > before && p.isAlive()) p.heal(after - before);
        if (p.getHealth() > after) p.setHealth(after);

        double faim = bonus(j, "endurance") / 100.0;
        if (faim > 0) FAIM.put(p.getUUID(), faim); else FAIM.remove(p.getUUID());

        // Lu par Citizen Mancie (sans dépendance) : réduction de la recharge des sorts.
        CompoundTag t = new CompoundTag();
        t.putInt("mana", niveauEffectif(j, "mana"));
        t.putDouble("reductionRecharge", bonus(j, "mana"));
        t.putDouble("reductionFaim", bonus(j, "endurance"));
        p.getPersistentData().put(CitizenCompetences.MODID, t);
    }

    private static void setModifier(ServerPlayer p, Holder<Attribute> attr, String id, double amount,
                                    AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(CitizenCompetences.MODID, id);
        inst.removeModifier(rl);
        if (amount != 0) inst.addPermanentModifier(new AttributeModifier(rl, amount, op));
    }

    public static double reductionFaim(UUID id) {
        return FAIM.getOrDefault(id, 0.0);
    }

    public static void forget(UUID id) {
        FAIM.remove(id);
    }

    /** Après une modification depuis le site : bonus et menus de tous les joueurs mis à jour. */
    public static void refreshAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            apply(p);
            Net.sync(p);
        }
    }

    public static void refresh(MinecraftServer server, String uuid) {
        try {
            ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(uuid));
            if (p != null) {
                apply(p);
                Net.sync(p);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    // ------------------------------------------------------------------ améliorer

    /** @return message pour le joueur. */
    public static Component ameliorer(ServerPlayer p, String stat) {
        Config.Data cfg = Config.get();
        Config.Stat s = cfg.ameliorations.get(stat);
        if (s == null || !s.actif) return Component.literal("Cette compétence n'existe pas.").withColor(ROUGE);
        Store.Joueur j = Store.get(p);
        int lvl = j.niveau(stat);
        if (lvl >= s.niveauMax) return Component.literal(s.nom + " est déjà au niveau maximum.").withColor(GRIS);
        int cout = s.cout(lvl);
        if (j.points < cout)
            return Component.literal("Il te faut " + cout + " points pour améliorer " + s.nom + " (tu en as " + j.points + ").").withColor(ROUGE);
        j.points -= cout;
        j.niveaux.put(stat, lvl + 1);
        j.log("Améliore " + s.nom + " au niveau " + (lvl + 1) + " (-" + cout + " pts)");
        Store.markDirty();
        apply(p);
        Net.sync(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.2f);
        return Component.literal("✦ " + s.nom + " niveau " + (lvl + 1) + " : " + effet(stat, bonus(j, stat))).withColor(OR);
    }

    /** Tirage au hasard parmi les compétences de la Chance qui ne sont pas au maximum. */
    public static Component chance(ServerPlayer p) {
        Config.Data cfg = Config.get();
        Config.Chance c = cfg.chance;
        if (!c.actif) return Component.literal("La chance n'est pas disponible.").withColor(ROUGE);
        Store.Joueur j = Store.get(p);
        List<String> possibles = new ArrayList<>();
        for (String id : c.parmi) {
            Config.Stat s = cfg.ameliorations.get(id);
            if (s != null && s.actif && j.niveau(id) < s.niveauMax) possibles.add(id);
        }
        if (possibles.isEmpty()) return Component.literal("Toutes les compétences de la chance sont au maximum.").withColor(GRIS);
        if (j.points < c.cout)
            return Component.literal("Il te faut " + c.cout + " points pour tenter ta chance (tu en as " + j.points + ").").withColor(ROUGE);
        String id = possibles.get(ThreadLocalRandom.current().nextInt(possibles.size()));
        Config.Stat s = cfg.ameliorations.get(id);
        int lvl = j.niveau(id) + 1;
        j.points -= c.cout;
        j.niveaux.put(id, lvl);
        j.log(c.nom + " : " + s.nom + " niveau " + lvl + " (-" + c.cout + " pts)");
        Store.markDirty();
        apply(p);
        Net.sync(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.6f);
        return Component.literal("✦ La chance te sourit : " + s.nom + " niveau " + lvl + " (" + effet(id, bonus(j, id)) + ")").withColor(OR);
    }

    // ------------------------------------------------------------------ gagner / donner des points

    /** Gain par une action en jeu (règle d'une catégorie). */
    public static void gagner(ServerPlayer p, Rules.Compiled rule, int count) {
        if (count <= 0) return;
        Config.Data cfg = Config.get();
        if (cfg.ignorerCreatif && (p.isCreative() || p.isSpectator())) return;
        Store.Joueur j = Store.get(p);
        if (rule.mission() != null) {
            avancerMission(p, j, rule.mission(), count);
            return;
        }
        String key = rule.categorie().id + "/" + rule.regle().id;
        Config.Regle regle = rule.regle();
        int avant = j.progression.getOrDefault(key, 0);
        int prog = avant + count;
        int gains;
        String detail = "";
        if (regle.enPaliers()) {
            // Total cumulé : un gain à chaque palier franchi (100, 500, 1000…).
            int franchis = 0, dernier = 0;
            for (int pal : regle.paliers) if (avant < pal && prog >= pal) { franchis++; dernier = pal; }
            gains = franchis * regle.points;
            j.progression.put(key, prog);
            if (franchis > 0) detail = " (" + (regle.nom.isEmpty() ? "palier" : regle.nom) + " : " + dernier + ")";
        } else {
            int q = regle.quantite;
            gains = (prog / q) * regle.points;
            j.progression.put(key, prog % q);
            if (gains > 0 && !regle.nom.isEmpty()) detail = " (" + regle.nom + ")";
        }
        Store.markDirty();
        if (gains <= 0) return;

        Config.Categorie cat = rule.categorie();
        if (cat.plafondJournalier > 0) {
            int deja = j.gainsAujourdHui(cat.id);
            gains = Math.min(gains, cat.plafondJournalier - deja);
            if (gains <= 0) return;
        } else {
            j.gainsAujourdHui(cat.id);
        }
        j.gainsDuJour.merge(cat.id, gains, Integer::sum);
        j.points += gains;
        j.totalGagne += gains;
        j.parCategorie.merge(cat.id, gains, Integer::sum);
        Net.sync(p);
        if (cfg.messagesDeGain) {
            p.displayClientMessage(Component.literal("+" + gains + (gains > 1 ? " points" : " point") + " · " + cat.nom + detail)
                    .withColor(cat.rgb()), true);
        }
    }

    /** Mission automatique : compte l'objectif et donne les points dès qu'il est atteint. */
    private static void avancerMission(ServerPlayer p, Store.Joueur j, Config.Mission m, int count) {
        if (!m.repetable && j.missionsFaites.getOrDefault(m.id, 0) > 0) return;
        String key = "mission/" + m.id;
        int prog = j.progression.getOrDefault(key, 0) + count;
        int fois = 0;
        if (prog >= m.quantite) {
            fois = m.repetable ? prog / m.quantite : 1;
            prog = m.repetable ? prog % m.quantite : m.quantite;
        }
        j.progression.put(key, prog);
        Store.markDirty();
        String uuid = p.getUUID().toString();
        for (int i = 0; i < fois; i++) mission(p.server, uuid, m);
        if (fois == 0) {
            Net.sync(p);
            if (Config.get().messagesDeGain && (prog == m.quantite - 1 || prog % Math.max(1, m.quantite / 5) == 0))
                p.displayClientMessage(Component.literal("Mission « " + m.nom + " » : " + prog + " / " + m.quantite).withColor(OR), true);
        }
    }

    /** « Tuer 30 × piglin » */
    public static String objectif(Config.Mission m) {
        Config.Regle r = new Config.Regle();
        r.type = m.type;
        r.cibles = m.cibles;
        String n = nomRegle(r);
        int i = n.indexOf(" : ");
        return i < 0 ? n : n.substring(0, i) + " " + m.quantite + " × " + n.substring(i + 3);
    }

    /** Dépose tous les parchemins de l'Académie de l'inventaire : 100 parchemins = 1 point de compétence. */
    public static Component deposer(ServerPlayer p) {
        var inv = p.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(ModItems.PARCHEMIN.get())) {
                n += s.getCount();
                inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        if (n == 0) return Component.literal("Tu n'as aucun parchemin de l'Académie sur toi.").withColor(GRIS);
        p.containerMenu.broadcastChanges();
        Store.Joueur j = Store.get(p);
        int total = j.parchemins + n;
        int gagnes = total / ModItems.PAR_POINT;
        j.parchemins = total % ModItems.PAR_POINT;
        j.parcheminsTotal += n;
        if (gagnes > 0) {
            j.points += gagnes;
            j.totalGagne += gagnes;
            j.parCategorie.merge("academie", gagnes, Integer::sum);
        }
        j.log("Dépose " + n + " parchemin(s)" + (gagnes > 0 ? " : +" + gagnes + " pt" : ""));
        Store.markDirty();
        Net.sync(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1f);
        if (gagnes > 0) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.3f);
            return Component.literal("✦ " + n + " parchemin(s) déposé(s) : +" + gagnes + (gagnes > 1 ? " points" : " point")
                    + " de compétence (" + j.parchemins + " / " + ModItems.PAR_POINT + " vers le suivant).").withColor(OR);
        }
        return Component.literal(n + " parchemin(s) déposé(s) : " + j.parchemins + " / " + ModItems.PAR_POINT + " vers le prochain point.").withColor(OR);
    }

    /** Points donnés ou retirés par le staff (site ou commande). Joueur hors ligne accepté. */
    public static boolean donner(MinecraftServer server, String uuid, int delta, String raison) {
        Store.Joueur j = Store.find(uuid);
        if (j == null) return false;
        int avant = j.points;
        j.points = Math.max(0, j.points + delta);
        int reel = j.points - avant;
        if (reel > 0) j.totalGagne += reel;
        String r = raison == null || raison.isBlank() ? "" : " — " + raison;
        j.log((reel >= 0 ? "Reçoit +" : "Perd ") + reel + " pts du staff" + r);
        notifier(server, uuid, j, reel >= 0
                ? "✦ Le royaume t'accorde " + reel + " point(s) de compétence" + r
                : "Le royaume te retire " + (-reel) + " point(s) de compétence" + r);
        Store.markDirty();
        refresh(server, uuid);
        return true;
    }

    public static boolean mission(MinecraftServer server, String uuid, Config.Mission m) {
        Store.Joueur j = Store.find(uuid);
        if (j == null || m == null) return false;
        j.points += m.points;
        j.totalGagne += m.points;
        j.parCategorie.merge("missions", m.points, Integer::sum);
        j.missionsFaites.merge(m.id, 1, Integer::sum);
        j.log("Mission « " + m.nom + " » : +" + m.points + " pts");
        notifier(server, uuid, j, "✦ Mission accomplie : " + m.nom + " (+" + m.points + " points de compétence)");
        Store.markDirty();
        refresh(server, uuid);
        return true;
    }

    /** Remet les compétences à zéro ; rembourser = rend les points dépensés. */
    public static boolean reset(MinecraftServer server, String uuid, boolean rembourser) {
        Store.Joueur j = Store.find(uuid);
        if (j == null) return false;
        int rendu = 0;
        if (rembourser) {
            for (Map.Entry<String, Integer> e : j.niveaux.entrySet()) {
                Config.Stat s = Config.get().ameliorations.get(e.getKey());
                if (s == null) continue;
                for (int l = 0; l < e.getValue(); l++) rendu += s.cout(l);
            }
            j.points += rendu;
        }
        j.niveaux.clear();
        j.log("Compétences remises à zéro" + (rembourser ? " (+" + rendu + " pts rendus)" : ""));
        notifier(server, uuid, j, "Tes compétences ont été remises à zéro par le staff"
                + (rembourser ? " : " + rendu + " point(s) t'ont été rendus." : "."));
        Store.markDirty();
        refresh(server, uuid);
        return true;
    }

    public static boolean setNiveau(MinecraftServer server, String uuid, String stat, int niveau) {
        Store.Joueur j = Store.find(uuid);
        if (j == null || !Config.STATS.contains(stat)) return false;
        j.niveaux.put(stat, Math.max(0, niveau));
        j.log("Niveau " + stat + " fixé à " + niveau + " par le staff");
        Store.markDirty();
        refresh(server, uuid);
        return true;
    }

    private static void notifier(MinecraftServer server, String uuid, Store.Joueur j, String msg) {
        ServerPlayer p = null;
        try {
            p = server.getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (IllegalArgumentException ignored) {
        }
        if (p != null) {
            p.sendSystemMessage(Component.literal(msg).withColor(OR));
            p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1f);
        } else {
            j.enAttente.add(msg);
            while (j.enAttente.size() > 10) j.enAttente.remove(0);
        }
    }

    // ------------------------------------------------------------------ menu (envoyé au client)

    static String nomRegle(Config.Regle r) {
        String verbe = switch (r.type) {
            case "planter" -> "Planter";
            case "tuer" -> "Tuer";
            case "crafter" -> "Fabriquer";
            case "fondre" -> "Cuire";
            case "pecher" -> "Pêcher";
            case "elever" -> "Élever";
            default -> "Récolter";
        };
        String cible = r.cibles.get(0).equals("*") ? "tout" : r.cibles.get(0).replaceFirst("^#?[a-z0-9_.-]+:", "").replace('_', ' ');
        return verbe + " : " + cible + (r.cibles.size() > 1 ? "…" : "");
    }

    public static JsonObject menu(ServerPlayer p) {
        Config.Data cfg = Config.get();
        Store.Joueur j = Store.get(p);
        JsonObject o = new JsonObject();
        o.addProperty("points", j.points);
        o.addProperty("total", j.totalGagne);
        o.addProperty("parchemins", j.parchemins);
        o.addProperty("parPoint", ModItems.PAR_POINT);
        JsonArray stats = new JsonArray();
        for (Map.Entry<String, Config.Stat> e : cfg.ameliorations.entrySet()) {
            Config.Stat s = e.getValue();
            if (!s.actif) continue;
            String id = e.getKey();
            int lvl = Math.min(j.niveau(id), s.niveauMax);
            JsonObject so = new JsonObject();
            so.addProperty("id", id);
            so.addProperty("nom", s.nom);
            so.addProperty("description", s.description);
            so.addProperty("niveau", lvl);
            so.addProperty("max", s.niveauMax);
            so.addProperty("cout", lvl >= s.niveauMax ? -1 : s.cout(lvl));
            so.addProperty("effet", effet(id, bonusPourNiveau(id, s, lvl)));
            so.addProperty("suivant", lvl >= s.niveauMax ? "" : effet(id, bonusPourNiveau(id, s, lvl + 1)));
            stats.add(so);
        }
        o.add("stats", stats);
        JsonObject ch = new JsonObject();
        ch.addProperty("actif", cfg.chance.actif);
        ch.addProperty("nom", cfg.chance.nom);
        ch.addProperty("cout", cfg.chance.cout);
        List<String> noms = new ArrayList<>();
        for (String id : cfg.chance.parmi) {
            Config.Stat s = cfg.ameliorations.get(id);
            if (s != null && s.actif) noms.add(s.nom);
        }
        ch.addProperty("parmi", String.join(", ", noms));
        o.add("chance", ch);
        JsonArray cats = new JsonArray();
        for (Config.Categorie c : cfg.categories) {
            if (!c.actif) continue;
            JsonObject co = new JsonObject();
            co.addProperty("nom", c.nom);
            co.addProperty("couleur", c.rgb());
            co.addProperty("points", j.parCategorie.getOrDefault(c.id, 0));
            cats.add(co);
        }
        int academie = j.parCategorie.getOrDefault("academie", 0);
        if (academie > 0 || j.parcheminsTotal > 0) {
            JsonObject co = new JsonObject();
            co.addProperty("nom", "Académie (parchemins)");
            co.addProperty("couleur", 0x8C5A2B);
            co.addProperty("points", academie);
            cats.add(co);
        }
        int missions = j.parCategorie.getOrDefault("missions", 0);
        if (missions > 0 || !cfg.missions.isEmpty()) {
            JsonObject co = new JsonObject();
            co.addProperty("nom", "Missions");
            co.addProperty("couleur", OR);
            co.addProperty("points", missions);
            cats.add(co);
        }
        o.add("categories", cats);

        JsonArray listeMissions = new JsonArray();
        for (Config.Mission m : cfg.missions) {
            JsonObject mo = new JsonObject();
            mo.addProperty("nom", m.nom);
            mo.addProperty("description", m.description);
            mo.addProperty("points", m.points);
            mo.addProperty("faites", j.missionsFaites.getOrDefault(m.id, 0));
            mo.addProperty("auto", m.automatique());
            if (m.automatique()) {
                mo.addProperty("objectif", objectif(m));
                mo.addProperty("valeur", j.progression.getOrDefault("mission/" + m.id, 0));
                mo.addProperty("quantite", m.quantite);
                mo.addProperty("repetable", m.repetable);
            }
            listeMissions.add(mo);
        }
        o.add("missions", listeMissions);

        // Progression de chaque règle (ex. « Récolte de blé : 340 / 500 »)
        JsonArray prog = new JsonArray();
        for (Config.Categorie c : cfg.categories) {
            if (!c.actif) continue;
            for (Config.Regle r : c.regles) {
                if (r.points <= 0 || r.cibles.isEmpty()) continue;
                int v = j.progression.getOrDefault(c.id + "/" + r.id, 0);
                JsonObject po = new JsonObject();
                po.addProperty("categorie", c.nom);
                po.addProperty("couleur", c.rgb());
                po.addProperty("nom", r.nom.isEmpty() ? nomRegle(r) : r.nom);
                if (r.enPaliers()) {
                    int next = -1, fait = 0;
                    for (int pal : r.paliers) { if (v >= pal) fait++; else if (next < 0) next = pal; }
                    po.addProperty("valeur", v);
                    po.addProperty("objectif", next < 0 ? r.paliers.get(r.paliers.size() - 1) : next);
                    po.addProperty("texte", next < 0
                            ? "Terminé (" + v + ") · " + fait + "/" + r.paliers.size() + " paliers"
                            : v + " / " + next + " · palier " + (fait + 1) + "/" + r.paliers.size() + " · +" + r.points + " pt");
                } else {
                    po.addProperty("valeur", v);
                    po.addProperty("objectif", r.quantite);
                    po.addProperty("texte", v + " / " + r.quantite + " · +" + r.points + " pt à chaque fois");
                }
                prog.add(po);
            }
        }
        o.add("progression", prog);
        return o;
    }
}
