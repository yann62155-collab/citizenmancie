package fr.citizen.competences;

import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Compétences de tous les joueurs (en ligne ou non), dans &lt;monde&gt;/citizencompetences/joueurs.json.
 * Uniquement utilisé sur le thread du serveur.
 */
public final class Store {
    private Store() {}

    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static Map<String, Joueur> joueurs = new LinkedHashMap<>();
    private static Path file;
    private static boolean dirty;

    public static class Joueur {
        public String nom = "";
        public int points = 0;
        public int totalGagne = 0;
        /** Parchemins de l'Académie déposés vers le prochain point (0 à 99). */
        public int parchemins = 0;
        /** Parchemins déposés depuis toujours. */
        public int parcheminsTotal = 0;
        public Map<String, Integer> niveaux = new LinkedHashMap<>();
        /** Avancement de chaque règle (actions faites vers le prochain gain). */
        public Map<String, Integer> progression = new LinkedHashMap<>();
        /** Points gagnés au total par catégorie. */
        public Map<String, Integer> parCategorie = new LinkedHashMap<>();
        /** Nombre de fois que chaque mission a été validée pour ce joueur. */
        public Map<String, Integer> missionsFaites = new LinkedHashMap<>();
        public String jour = "";
        public Map<String, Integer> gainsDuJour = new LinkedHashMap<>();
        /** Dernières actions (missions, dons, améliorations). */
        public List<String> historique = new ArrayList<>();
        /** Messages à afficher à la prochaine connexion. */
        public List<String> enAttente = new ArrayList<>();
        public long derniereConnexion = 0;

        void sanitize() {
            if (nom == null) nom = "";
            if (niveaux == null) niveaux = new LinkedHashMap<>();
            if (progression == null) progression = new LinkedHashMap<>();
            if (parCategorie == null) parCategorie = new LinkedHashMap<>();
            if (missionsFaites == null) missionsFaites = new LinkedHashMap<>();
            if (jour == null) jour = "";
            if (gainsDuJour == null) gainsDuJour = new LinkedHashMap<>();
            if (historique == null) historique = new ArrayList<>();
            if (enAttente == null) enAttente = new ArrayList<>();
            if (points < 0) points = 0;
        }

        public int niveau(String stat) {
            return Math.max(0, niveaux.getOrDefault(stat, 0));
        }

        public int niveauxDepenses() {
            int total = 0;
            for (int n : niveaux.values()) total += Math.max(0, n);
            return total;
        }

        public void log(String ligne) {
            historique.add(0, LocalDateTime.now().format(HORODATAGE) + " — " + ligne);
            while (historique.size() > 40) historique.remove(historique.size() - 1);
        }

        /** Remet le compteur du jour à zéro si la date a changé. */
        public int gainsAujourdHui(String categorie) {
            String today = LocalDate.now().toString();
            if (!today.equals(jour)) {
                jour = today;
                gainsDuJour.clear();
            }
            return gainsDuJour.getOrDefault(categorie, 0);
        }
    }

    public static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("citizencompetences").resolve("joueurs.json");
        joueurs = new LinkedHashMap<>();
        dirty = false;
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Type t = new TypeToken<LinkedHashMap<String, Joueur>>() {}.getType();
            Map<String, Joueur> m = Config.GSON.fromJson(r, t);
            if (m != null) {
                m.values().removeIf(j -> j == null);
                m.values().forEach(Joueur::sanitize);
                joueurs = m;
            }
            CitizenCompetences.LOGGER.info("[Citizen Compétences] {} joueur(s) chargé(s)", joueurs.size());
        } catch (Exception ex) {
            CitizenCompetences.LOGGER.error("[Citizen Compétences] Lecture de {} impossible", file, ex);
            try {
                Files.copy(file, file.resolveSibling("joueurs.json.erreur"), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
            }
        }
    }

    public static void save(boolean force) {
        if (file == null || (!dirty && !force)) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("joueurs.json.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                Config.GSON.toJson(joueurs, w);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (Exception ex) {
            CitizenCompetences.LOGGER.error("[Citizen Compétences] Sauvegarde impossible", ex);
        }
    }

    public static void markDirty() {
        dirty = true;
    }

    public static Map<String, Joueur> all() {
        return joueurs;
    }

    public static Joueur find(String uuid) {
        return joueurs.get(uuid);
    }

    public static Joueur get(ServerPlayer p) {
        return get(p.getUUID(), p.getGameProfile().getName());
    }

    public static Joueur get(UUID id, String name) {
        Joueur j = joueurs.get(id.toString());
        if (j == null) {
            j = new Joueur();
            j.nom = name == null ? "" : name;
            j.points = Config.get().pointsDeDepart;
            joueurs.put(id.toString(), j);
            dirty = true;
        } else if (name != null && !name.isEmpty() && !name.equals(j.nom)) {
            j.nom = name;
            dirty = true;
        }
        return j;
    }

    public static String uuidByName(String name) {
        for (Map.Entry<String, Joueur> e : joueurs.entrySet())
            if (e.getValue().nom.equalsIgnoreCase(name)) return e.getKey();
        return null;
    }
}
