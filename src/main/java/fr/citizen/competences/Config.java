package fr.citizen.competences;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Fichier config/citizen/competences.json. Modifié par le site (port 30024) et appliqué à chaud :
 * aucun redémarrage n'est nécessaire.
 */
public final class Config {
    private Config() {}

    /** Les cinq améliorations du mod (l'ordre est celui du menu). */
    public static final List<String> STATS = List.of("vie", "force", "mana", "endurance", "vitesse");
    /** Types de règles de gain. */
    public static final List<String> TYPES = List.of("casser", "planter", "tuer", "crafter", "fondre", "pecher", "elever");
    /** Version des catégories d'exemple (les anciennes sont remplacées automatiquement). */
    static final int VERSION_EXEMPLES = 2;
    private static final java.util.Set<String> ANCIENS_EXEMPLES = java.util.Set.of("botanique", "agriculture", "minage", "chasse", "peche");

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data data = defaults();

    public static Data get() {
        return data;
    }

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("citizen").resolve("competences.json");
    }

    /** @return null si OK, sinon le message d'erreur. */
    public static synchronized String load() {
        Path p = path();
        try {
            if (!Files.exists(p)) {
                Files.createDirectories(p.getParent());
                write(p, defaults());
            }
            Data d;
            try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                d = GSON.fromJson(r, Data.class);
            }
            if (d == null) throw new IllegalStateException("fichier vide");
            boolean migre = false;
            if (d.versionExemples < VERSION_EXEMPLES) {
                // Remplace les anciennes catégories d'exemple par les nouvelles (les catégories créées par l'admin restent).
                if (d.categories == null) d.categories = new ArrayList<>();
                d.categories.removeIf(c -> c != null && ANCIENS_EXEMPLES.contains(c.id));
                d.categories.addAll(0, defaults().categories);
                d.versionExemples = VERSION_EXEMPLES;
                migre = true;
            }
            d.sanitize();
            data = d;
            Rules.rebuild(d);
            if (migre) write(p, d);
            return null;
        } catch (Exception ex) {
            CitizenCompetences.LOGGER.error("[Citizen Compétences] Erreur de lecture de {} : {}", p, ex.toString());
            Rules.rebuild(data);
            return ex.getMessage() == null ? ex.toString() : ex.getMessage();
        }
    }

    /** Remplace la configuration (depuis le site) et l'enregistre. */
    public static synchronized void replace(Data d) throws Exception {
        d.sanitize();
        Path p = path();
        Files.createDirectories(p.getParent());
        write(p, d);
        data = d;
        Rules.rebuild(d);
    }

    public static synchronized void save() {
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            write(p, data);
        } catch (Exception ex) {
            CitizenCompetences.LOGGER.error("[Citizen Compétences] Impossible d'enregistrer la configuration", ex);
        }
    }

    private static void write(Path p, Data d) throws Exception {
        Path tmp = p.resolveSibling(p.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            GSON.toJson(d, w);
        }
        Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    static String newId(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    // ------------------------------------------------------------------ modèle JSON

    public static class Data {
        /** Port du site d'administration (ouvrir ce port chez l'hébergeur). */
        public int port = 30024;
        /** Mot de passe du site (modifiable depuis le site). */
        public String motDePasse = "2007";
        /** Démarre aussi le site en solo (sinon uniquement sur le serveur dédié). */
        public boolean siteEnSolo = false;
        /** Message dans la barre d'action quand un joueur gagne des points. */
        public boolean messagesDeGain = true;
        /** Un bloc posé par un joueur puis cassé ne rapporte rien (anti-triche). */
        public boolean ignorerBlocsPoses = true;
        /** Les joueurs en créatif ne gagnent rien. */
        public boolean ignorerCreatif = true;
        /** Seules les cultures arrivées à maturité rapportent des points. */
        public boolean culturesMures = true;
        /** Points donnés à un nouveau joueur. */
        public int pointsDeDepart = 0;
        /** Version des catégories d'exemple déjà installées (ne pas modifier). */
        public int versionExemples = 0;

        public List<Categorie> categories = new ArrayList<>();
        public Map<String, Stat> ameliorations = new LinkedHashMap<>();
        public Chance chance = new Chance();
        public List<Mission> missions = new ArrayList<>();

        void sanitize() {
            if (port <= 0 || port > 65535) port = 30024;
            if (motDePasse == null || motDePasse.isBlank()) motDePasse = "2007";
            if (pointsDeDepart < 0) pointsDeDepart = 0;
            if (categories == null) categories = new ArrayList<>();
            categories.removeIf(c -> c == null);
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (Categorie c : categories) {
                c.sanitize();
                if (c.id.equals("missions") || !seen.add(c.id)) { c.id = newId(c.id + "_"); seen.add(c.id); }
            }
            if (ameliorations == null) ameliorations = new LinkedHashMap<>();
            Map<String, Stat> def = defaults().ameliorations;
            Map<String, Stat> ordered = new LinkedHashMap<>();
            for (String id : STATS) {
                Stat s = ameliorations.get(id);
                if (s == null) s = def.get(id);
                s.sanitize(def.get(id));
                ordered.put(id, s);
            }
            ameliorations = ordered;
            if (chance == null) chance = new Chance();
            chance.sanitize();
            if (missions == null) missions = new ArrayList<>();
            missions.removeIf(m -> m == null);
            java.util.Set<String> seenM = new java.util.HashSet<>();
            for (Mission m : missions) {
                m.sanitize();
                if (!seenM.add(m.id)) { m.id = newId(m.id + "_"); seenM.add(m.id); }
            }
        }

        public Categorie categorie(String id) {
            for (Categorie c : categories) if (c.id.equals(id)) return c;
            return null;
        }

        public Mission mission(String idOrName) {
            if (idOrName == null) return null;
            for (Mission m : missions) if (m.id.equalsIgnoreCase(idOrName)) return m;
            for (Mission m : missions) if (m.nom.equalsIgnoreCase(idOrName)) return m;
            return null;
        }
    }

    public static class Categorie {
        public String id = "";
        public String nom = "Nouvelle catégorie";
        public String couleur = "#C9A227";
        public boolean actif = true;
        /** Points maximum gagnés par jour dans cette catégorie (0 = illimité). */
        public int plafondJournalier = 0;
        public List<Regle> regles = new ArrayList<>();

        void sanitize() {
            if (nom == null || nom.isBlank()) nom = "Catégorie";
            if (id == null || id.isBlank()) id = slug(nom);
            if (couleur == null || !couleur.matches("#[0-9a-fA-F]{6}")) couleur = "#C9A227";
            if (plafondJournalier < 0) plafondJournalier = 0;
            if (regles == null) regles = new ArrayList<>();
            regles.removeIf(r -> r == null);
            for (Regle r : regles) r.sanitize();
        }

        public int rgb() {
            try {
                return Integer.parseInt(couleur.substring(1), 16);
            } catch (Exception e) {
                return 0xC9A227;
            }
        }
    }

    public static class Regle {
        public String id = "";
        /** Nom affiché (ex. « Récolte de blé »). */
        public String nom = "";
        /** casser, planter, tuer, crafter, fondre, pecher, elever */
        public String type = "casser";
        /** Identifiants ("minecraft:poppy"), tags ("#minecraft:small_flowers") ou "*" pour tout. */
        public List<String> cibles = new ArrayList<>();
        /** Nombre d'actions nécessaires… */
        public int quantite = 1;
        /** …pour gagner ce nombre de points (ou points gagnés à chaque palier). */
        public int points = 1;
        /**
         * Paliers (ex. 100, 500, 1000) : si la liste n'est pas vide, le joueur gagne « points » à chaque palier
         * atteint au total, au lieu de « toutes les quantite actions ».
         */
        public List<Integer> paliers = new ArrayList<>();

        public boolean enPaliers() {
            return !paliers.isEmpty();
        }

        void sanitize() {
            if (id == null || id.isBlank()) id = newId("r");
            if (nom == null) nom = "";
            if (paliers == null) paliers = new ArrayList<>();
            paliers = new ArrayList<>(new java.util.TreeSet<>(paliers.stream().filter(x -> x != null && x > 0).toList()));
            if (type == null || !TYPES.contains(type.toLowerCase(Locale.ROOT))) type = "casser";
            type = type.toLowerCase(Locale.ROOT);
            if (cibles == null) cibles = new ArrayList<>();
            List<String> clean = new ArrayList<>();
            for (String c : cibles) {
                if (c == null) continue;
                String t = c.trim().toLowerCase(Locale.ROOT);
                if (t.isEmpty()) continue;
                if (!t.equals("*") && !t.contains(":")) t = (t.startsWith("#") ? "#minecraft:" + t.substring(1) : "minecraft:" + t);
                if (!clean.contains(t)) clean.add(t);
            }
            cibles = clean;
            if (quantite < 1) quantite = 1;
            if (points < 0) points = 0;
        }
    }

    public static class Stat {
        public String nom = "";
        public String description = "";
        public boolean actif = true;
        /** Coût du premier niveau. */
        public int coutBase = 5;
        /** Coût ajouté à chaque niveau déjà acquis. */
        public int coutParNiveau = 1;
        public int niveauMax = 10;
        /**
         * Bonus par niveau. vie : points de vie (2 = 1 cœur) ; force : dégâts ; mana : % de recharge des sorts
         * en moins ; endurance : % de faim en moins ; vitesse : % de vitesse en plus.
         */
        public double bonusParNiveau = 1;

        void sanitize(Stat def) {
            if (nom == null || nom.isBlank()) nom = def.nom;
            if (description == null) description = def.description;
            if (coutBase < 0) coutBase = 0;
            if (coutParNiveau < 0) coutParNiveau = 0;
            if (niveauMax < 0) niveauMax = 0;
            if (niveauMax > 100) niveauMax = 100;
            if (Double.isNaN(bonusParNiveau) || bonusParNiveau < 0) bonusParNiveau = def.bonusParNiveau;
        }

        public int cout(int niveauActuel) {
            return coutBase + coutParNiveau * Math.max(0, niveauActuel);
        }

        Stat(String nom, String description, int coutBase, int coutParNiveau, int niveauMax, double bonus) {
            this.nom = nom; this.description = description; this.coutBase = coutBase;
            this.coutParNiveau = coutParNiveau; this.niveauMax = niveauMax; this.bonusParNiveau = bonus;
        }

        @SuppressWarnings("unused") Stat() {}
    }

    public static class Chance {
        public boolean actif = true;
        public String nom = "Chance";
        public int cout = 3;
        /** Améliorations pouvant sortir au tirage. */
        public List<String> parmi = new ArrayList<>(List.of("force", "endurance", "vitesse"));

        void sanitize() {
            if (nom == null || nom.isBlank()) nom = "Chance";
            if (cout < 0) cout = 0;
            if (parmi == null) parmi = new ArrayList<>();
            parmi.removeIf(s -> s == null || !STATS.contains(s));
            if (parmi.isEmpty()) parmi.addAll(List.of("force", "endurance", "vitesse"));
        }
    }

    public static class Mission {
        public String id = "";
        public String nom = "Mission";
        public String description = "";
        public int points = 5;
        /** Objectif compté automatiquement par le mod (sinon la mission est validée par le staff). */
        public boolean auto = false;
        /** casser, planter, tuer, crafter, fondre, pecher, elever */
        public String type = "tuer";
        /** Identifiants, tags (#…) ou « * ». */
        public List<String> cibles = new ArrayList<>();
        /** Nombre à atteindre (ex. 30 piglins). */
        public int quantite = 1;
        /** Peut être accomplie plusieurs fois (sinon une seule fois par joueur). */
        public boolean repetable = false;

        void sanitize() {
            if (nom == null || nom.isBlank()) nom = "Mission";
            if (id == null || id.isBlank()) id = slug(nom);
            if (description == null) description = "";
            if (points < 0) points = 0;
            // Mêmes règles de nettoyage que pour une règle de gain.
            Regle tmp = new Regle();
            tmp.id = "tmp";
            tmp.type = type;
            tmp.cibles = cibles;
            tmp.quantite = quantite;
            tmp.sanitize();
            type = tmp.type;
            cibles = tmp.cibles;
            quantite = tmp.quantite;
        }

        public boolean automatique() {
            return auto && !cibles.isEmpty();
        }
    }

    static String slug(String s) {
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return n.isEmpty() ? newId("c") : n;
    }

    private static Regle regle(String type, int quantite, int points, String... cibles) {
        Regle r = new Regle();
        r.type = type; r.quantite = quantite; r.points = points;
        r.cibles = new ArrayList<>(List.of(cibles));
        return r;
    }

    private static Regle palier(String nom, String type, int points, List<Integer> paliers, String... cibles) {
        Regle r = regle(type, 1, points, cibles);
        r.nom = nom;
        r.paliers = new ArrayList<>(paliers);
        return r;
    }

    private static Categorie cat(String id, String nom, String couleur, int plafond, Regle... regles) {
        Categorie c = new Categorie();
        c.id = id; c.nom = nom; c.couleur = couleur; c.plafondJournalier = plafond;
        c.regles = new ArrayList<>(List.of(regles));
        return c;
    }

    /** Exemples de départ : l'admin les modifie ou les supprime depuis le site. */
    static Data defaults() {
        Data d = new Data();
        d.versionExemples = VERSION_EXEMPLES;
        List<Integer> p100 = List.of(100, 500, 1000);
        d.categories.add(cat("botanique", "Botanique", "#6FBF3F", 0,
                palier("Récolte de blé", "casser", 1, p100, "minecraft:wheat"),
                palier("Récolte de carottes", "casser", 1, p100, "minecraft:carrots"),
                palier("Récolte de pommes de terre", "casser", 1, p100, "minecraft:potatoes")));
        d.categories.add(cat("agriculture", "Agriculture", "#D9B44A", 0,
                palier("Planter du blé", "planter", 1, p100, "minecraft:wheat"),
                palier("Planter des carottes", "planter", 1, p100, "minecraft:carrots"),
                palier("Planter des pommes de terre", "planter", 1, p100, "minecraft:potatoes")));
        d.categories.add(cat("minage", "Minage", "#8C8C99", 0,
                palier("Fer", "casser", 1, List.of(1000, 2000, 3000), "minecraft:iron_ore", "minecraft:deepslate_iron_ore"),
                palier("Or", "casser", 1, List.of(500, 1000, 2000), "minecraft:gold_ore", "minecraft:deepslate_gold_ore"),
                palier("Diamant", "casser", 1, p100, "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore"),
                palier("Netherite (débris antiques)", "casser", 1, p100, "minecraft:ancient_debris")));
        Regle tuer = regle("tuer", 500, 1, "*");
        tuer.nom = "Créatures tuées";
        d.categories.add(cat("chasse", "Chasse / Pêche", "#A23B2A", 0, tuer));
        for (Categorie c : d.categories) c.sanitize();

        d.ameliorations.put("vie", new Stat("Vie", "Cœurs supplémentaires.", 5, 1, 10, 2));
        d.ameliorations.put("force", new Stat("Force", "Dégâts au corps à corps.", 5, 1, 10, 0.5));
        d.ameliorations.put("mana", new Stat("Mana", "Les sorts de mancie se rechargent plus vite.", 5, 1, 10, 5));
        d.ameliorations.put("endurance", new Stat("Endurance", "Tu as faim moins vite.", 5, 1, 10, 5));
        d.ameliorations.put("vitesse", new Stat("Vitesse", "Tu te déplaces plus vite.", 5, 1, 10, 2));

        Mission m = new Mission();
        m.id = "exemple"; m.nom = "Mission d'exemple"; m.description = "Une quête accomplie pour le royaume."; m.points = 5;
        d.missions.add(m);
        return d;
    }
}
