package fr.citizen.competences.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import fr.citizen.competences.CitizenCompetences;
import fr.citizen.competences.Config;
import fr.citizen.competences.Skills;
import fr.citizen.competences.Store;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Site d'administration des compétences : http://&lt;serveur&gt;:30024
 * Chaque action est exécutée sur le thread du serveur et appliquée immédiatement en jeu.
 */
public final class WebPanel {
    private WebPanel() {}

    private static HttpServer http;
    private static ExecutorService pool;
    private static MinecraftServer server;
    private static int runningPort = -1;
    private static final Map<String, Long> SESSIONS = new ConcurrentHashMap<>();
    private static final long SESSION_MS = 12L * 3600 * 1000;
    private static final SecureRandom RNG = new SecureRandom();
    private static String registresCache;

    public static String url() {
        return "http://mc312.boxtoplay.com:" + Config.get().port;
    }

    public static synchronized void start(MinecraftServer mc) {
        server = mc;
        int port = Config.get().port;
        try {
            http = HttpServer.create(new InetSocketAddress(port), 0);
            pool = Executors.newFixedThreadPool(4, r -> {
                Thread t = new Thread(r, "citizencompetences-web");
                t.setDaemon(true);
                return t;
            });
            http.setExecutor(pool);
            http.createContext("/", WebPanel::handle);
            http.start();
            runningPort = port;
            CitizenCompetences.LOGGER.info("[Citizen Compétences] Site d'administration sur le port {}", port);
        } catch (IOException e) {
            CitizenCompetences.LOGGER.error("[Citizen Compétences] Impossible d'ouvrir le site sur le port {} : {}", port, e.toString());
            http = null;
        }
    }

    public static synchronized void stop() {
        if (http != null) http.stop(0);
        if (pool != null) pool.shutdownNow();
        http = null;
        pool = null;
        runningPort = -1;
        SESSIONS.clear();
        registresCache = null;
    }

    public static synchronized void restartIfPortChanged(MinecraftServer mc) {
        if (http != null && Config.get().port != runningPort) {
            stop();
            start(mc);
        }
    }

    // ------------------------------------------------------------------ routage

    private static void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            if (path.equals("/") || path.equals("/index.html")) {
                send(ex, 200, "text/html; charset=utf-8", page());
                return;
            }
            if (!path.startsWith("/api/")) {
                send(ex, 404, "text/plain; charset=utf-8", "Introuvable".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String route = path.substring(5);
            if (route.equals("login") && method.equals("POST")) {
                login(ex);
                return;
            }
            if (!authorized(ex)) {
                json(ex, 401, err("Connexion requise"));
                return;
            }
            JsonObject body = method.equals("POST") ? body(ex) : new JsonObject();
            JsonElement result = switch (route) {
                case "etat" -> onServer(WebPanel::etat);
                case "registres" -> onServer(WebPanel::registres);
                case "config" -> onServer(() -> saveConfig(body));
                case "points" -> onServer(() -> points(body));
                case "mission" -> onServer(() -> mission(body));
                case "reset" -> onServer(() -> reset(body));
                case "niveau" -> onServer(() -> niveau(body));
                case "motdepasse" -> onServer(() -> motDePasse(body));
                case "logout" -> {
                    String t = token(ex);
                    if (t != null) SESSIONS.remove(t);
                    yield ok();
                }
                default -> err("Action inconnue");
            };
            json(ex, result.isJsonObject() && result.getAsJsonObject().has("erreur") ? 400 : 200, result);
        } catch (Exception e) {
            CitizenCompetences.LOGGER.warn("[Citizen Compétences] Erreur du site : {}", e.toString());
            json(ex, 500, err("Erreur du serveur : " + e.getMessage()));
        } finally {
            ex.close();
        }
    }

    private static JsonElement onServer(Callable<JsonElement> task) throws Exception {
        if (server == null) return err("Serveur indisponible");
        return server.submit(() -> {
            try {
                return task.call();
            } catch (Exception e) {
                return err(e.getMessage() == null ? e.toString() : e.getMessage());
            }
        }).get(15, TimeUnit.SECONDS);
    }

    // ------------------------------------------------------------------ authentification

    private static void login(HttpExchange ex) throws IOException {
        JsonObject b = body(ex);
        String pass = b.has("motDePasse") ? b.get("motDePasse").getAsString() : "";
        if (!same(pass, Config.get().motDePasse)) {
            try { Thread.sleep(800); } catch (InterruptedException ignored) { }
            json(ex, 403, err("Mot de passe incorrect"));
            return;
        }
        byte[] raw = new byte[24];
        RNG.nextBytes(raw);
        StringBuilder sb = new StringBuilder();
        for (byte x : raw) sb.append(String.format("%02x", x));
        String token = sb.toString();
        SESSIONS.put(token, System.currentTimeMillis() + SESSION_MS);
        ex.getResponseHeaders().add("Set-Cookie", "cc_session=" + token + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=43200");
        json(ex, 200, ok());
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String token(HttpExchange ex) {
        String cookie = ex.getRequestHeaders().getFirst("Cookie");
        if (cookie == null) return null;
        for (String part : cookie.split(";")) {
            String p = part.trim();
            if (p.startsWith("cc_session=")) return p.substring("cc_session=".length());
        }
        return null;
    }

    private static boolean authorized(HttpExchange ex) {
        String t = token(ex);
        if (t == null) return false;
        Long until = SESSIONS.get(t);
        if (until == null || until < System.currentTimeMillis()) {
            SESSIONS.remove(t);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ actions

    private static JsonElement etat() {
        JsonObject o = new JsonObject();
        JsonObject cfg = Config.GSON.toJsonTree(Config.get()).getAsJsonObject();
        cfg.remove("motDePasse");
        o.add("config", cfg);
        Set<String> online = new HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            online.add(p.getUUID().toString());
            Store.get(p);
        }
        JsonArray joueurs = new JsonArray();
        for (Map.Entry<String, Store.Joueur> e : Store.all().entrySet()) {
            JsonObject j = Config.GSON.toJsonTree(e.getValue()).getAsJsonObject();
            j.remove("progression");
            j.remove("gainsDuJour");
            j.remove("jour");
            j.remove("enAttente");
            j.addProperty("uuid", e.getKey());
            j.addProperty("enLigne", online.contains(e.getKey()));
            joueurs.add(j);
        }
        o.add("joueurs", joueurs);
        o.addProperty("url", url());
        return o;
    }

    private static JsonElement registres() {
        if (registresCache == null) {
            JsonObject o = new JsonObject();
            o.add("blocs", ids(BuiltInRegistries.BLOCK));
            o.add("objets", ids(BuiltInRegistries.ITEM));
            o.add("entites", ids(BuiltInRegistries.ENTITY_TYPE));
            o.add("tagsBlocs", tags(BuiltInRegistries.BLOCK));
            o.add("tagsObjets", tags(BuiltInRegistries.ITEM));
            o.add("tagsEntites", tags(BuiltInRegistries.ENTITY_TYPE));
            registresCache = o.toString();
        }
        return JsonParser.parseString(registresCache);
    }

    private static JsonArray ids(Registry<?> reg) {
        JsonArray a = new JsonArray();
        reg.keySet().stream().map(Object::toString).sorted().forEach(a::add);
        return a;
    }

    private static JsonArray tags(Registry<?> reg) {
        JsonArray a = new JsonArray();
        reg.getTagNames().map(t -> "#" + t.location()).sorted().forEach(a::add);
        return a;
    }

    private static JsonElement saveConfig(JsonObject body) throws Exception {
        Config.Data d = Config.GSON.fromJson(body, Config.Data.class);
        if (d == null) return err("Configuration vide");
        d.motDePasse = Config.get().motDePasse; // changé seulement par /api/motdepasse
        Config.replace(d);
        Skills.refreshAll(server);
        restartIfPortChanged(server);
        return ok();
    }

    private static String uuidOf(JsonObject b) {
        String u = b.has("uuid") ? b.get("uuid").getAsString() : "";
        if (Store.find(u) != null) return u;
        if (b.has("nom")) return Store.uuidByName(b.get("nom").getAsString());
        return null;
    }

    private static JsonElement points(JsonObject b) {
        String u = uuidOf(b);
        if (u == null) return err("Joueur inconnu (il doit s'être connecté au moins une fois)");
        int delta = b.get("delta").getAsInt();
        String raison = b.has("raison") ? b.get("raison").getAsString() : "";
        Skills.donner(server, u, delta, raison);
        return ok();
    }

    private static JsonElement mission(JsonObject b) {
        Config.Mission m = Config.get().mission(b.get("mission").getAsString());
        if (m == null) return err("Mission inconnue (enregistrez d'abord les réglages)");
        int n = 0;
        if (b.has("uuids")) {
            for (JsonElement e : b.getAsJsonArray("uuids")) if (Skills.mission(server, e.getAsString(), m)) n++;
        } else {
            String u = uuidOf(b);
            if (u != null && Skills.mission(server, u, m)) n++;
        }
        JsonObject o = ok();
        o.addProperty("joueurs", n);
        return o;
    }

    private static JsonElement reset(JsonObject b) {
        String u = uuidOf(b);
        if (u == null) return err("Joueur inconnu");
        Skills.reset(server, u, !b.has("rembourser") || b.get("rembourser").getAsBoolean());
        return ok();
    }

    private static JsonElement niveau(JsonObject b) {
        String u = uuidOf(b);
        if (u == null) return err("Joueur inconnu");
        if (!Skills.setNiveau(server, u, b.get("stat").getAsString(), b.get("niveau").getAsInt())) return err("Compétence inconnue");
        return ok();
    }

    private static JsonElement motDePasse(JsonObject b) {
        String ancien = b.has("ancien") ? b.get("ancien").getAsString() : "";
        String nouveau = b.has("nouveau") ? b.get("nouveau").getAsString() : "";
        if (!same(ancien, Config.get().motDePasse)) return err("Ancien mot de passe incorrect");
        if (nouveau.length() < 4) return err("Le nouveau mot de passe doit faire au moins 4 caractères");
        Config.get().motDePasse = nouveau;
        Config.save();
        SESSIONS.clear();
        return ok();
    }

    // ------------------------------------------------------------------ outils HTTP

    private static byte[] pageCache;

    private static byte[] page() throws IOException {
        if (pageCache == null) {
            try (InputStream in = WebPanel.class.getResourceAsStream("/web/competences.html")) {
                if (in == null) return "Page introuvable dans le mod.".getBytes(StandardCharsets.UTF_8);
                pageCache = in.readAllBytes();
            }
        }
        return pageCache;
    }

    private static JsonObject body(HttpExchange ex) throws IOException {
        byte[] raw = ex.getRequestBody().readNBytes(4 * 1024 * 1024);
        if (raw.length == 0) return new JsonObject();
        JsonElement e = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8));
        return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static JsonObject ok() {
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        return o;
    }

    private static JsonObject err(String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("erreur", msg);
        return o;
    }

    private static void json(HttpExchange ex, int code, JsonElement e) throws IOException {
        send(ex, code, "application/json; charset=utf-8", e.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange ex, int code, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    @SuppressWarnings("unused")
    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
