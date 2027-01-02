package fr.citizen.mancie.sorts.necromancie.appel_des_heros;

import static fr.citizen.mancie.spell.Magie.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Choix;
import fr.citizen.mancie.spell.FactionBridge;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.MancieData;
import fr.citizen.mancie.spell.ModAttachments;
import fr.citizen.mancie.spell.Serviteurs;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Sort héréditaire. Le nécromancien choisit deux joueurs ; un pentagramme géant s'ouvre sous l'orage, et leurs échos
 * sortent de terre avec leur visage, une armure et une lame de légende, et les sorts de ceux qu'ils imitent.
 */
@Sort(
   id = "appel_des_heros",
   mancie = Mancie.NECROMANCIE,
   ordre = 4,
   nom = "Appel des héros déchus",
   description = "Rituel sous l'orage : les échos de deux personnages de ton choix se lèvent pour 90 s, avec leur apparence, leur force, leur vie, leurs sorts et un équipement de légende.",
   recharge = 300,
   mana = 70,
   hereditaire = true
)
public final class AppelDesHeros extends Spell {
   public static final double RAYON = 26.0;
   public static final int LEVER = 72;
   public static final int FIN = 110;
   public static final int DUREE = 1800;
   public static final double AVANT = 3.0;
   public static final double COTE = 4.5;
   /** Éclairs de l'orage, en ticks après le lancer. */
   public static final int[] ECLAIRS = {12, 20, 29, 37, 44, 50, 56, 61, 66, 70};

   @Override
   protected boolean lancer(ServerPlayer p) {
      List<String> pris = Choix.pris(p);
      if (pris == null) {
         Choix.proposer(p, this.id(), "☠ Appel des héros déchus ☠", new ArrayList<>(cibles(p).keySet()), 2);
         return false;
      }

      ServerLevel lvl = level(p);
      Repere r = Repere.de(p);
      Vec3 o = p.position();
      List<Serviteurs.Heros> heros = new ArrayList<>();
      Map<String, Cible> cibles = cibles(p);
      for (String choix : pris) {
         Cible c = cibles.get(choix);
         if (c != null) {
            heros.add(heros(p.server, c));
         }
      }

      if (heros.isEmpty()) {
         return false;
      }

      lvl.setWeatherParameters(0, DUREE + 600, true, true);
      for (int e : ECLAIRS) {
         acte(p, lvl, e, () -> {
            double q = lvl.random.nextDouble() * Math.PI * 2.0;
            double d = RAYON * (0.4 + 0.6 * lvl.random.nextDouble());
            lightning(lvl, o.add(Math.cos(q) * d, 0.0, Math.sin(q) * d));
         });
      }

      for (int i = 0; i < heros.size(); i++) {
         Serviteurs.Heros h = heros.get(i);
         Vec3 spot = r.point(i == 0 ? COTE : -COTE, AVANT);
         acte(p, lvl, LEVER - 4, () -> lightning(lvl, spot));
         acte(p, lvl, LEVER, () -> {
            Vec3 at = Serviteurs.place(lvl, spot);
            if (at == null) {
               at = o;
            }

            if (Serviteurs.invoquerHeros(p, at, DUREE, h) != null) {
               lvl.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1.0, at.z, 40, 0.5, 1.0, 0.5, 0.08);
               lvl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.3, at.z, 30, 1.0, 0.2, 1.0, 0.05);
               p.sendSystemMessage(Component.literal("☠ L'écho de " + h.nom() + " se lève" + (h.primordiale() != null ? ", avec la puissance des primordiaux." : ".")).withColor(this.mancie().rgb()));
            }
         });
      }

      acte(p, lvl, LEVER, () -> boom(lvl, o, SoundEvents.WITHER_SPAWN, 0.6F));
      boom(lvl, o, SoundEvents.WARDEN_EMERGE, 0.5F);
      boom(lvl, o, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.3F);
      return true;
   }

   /** Un personnage qu'on peut appeler : le compte du joueur et la place du personnage dans sa fiche (-1 sans fiche). */
   private record Cible(UUID compte, String pseudo, int index) {
   }

   /** Personnages de tous les joueurs (Citizen Personnage), l'invocateur compris ; le pseudo pour ceux qui n'en ont pas. */
   private static Map<String, Cible> cibles(ServerPlayer p) {
      Map<String, Cible> l = new LinkedHashMap<>();
      for (Map.Entry<String, UUID> e : connus(p).entrySet()) {
         String pseudo = e.getKey();
         UUID compte = e.getValue();
         List<?> persos = personnages(p.server, compte);
         if (persos.isEmpty()) {
            l.putIfAbsent(pseudo, new Cible(compte, pseudo, -1));
         } else {
            for (int i = 0; i < persos.size(); i++) {
               String nom = nomDe(persos.get(i));
               l.putIfAbsent((nom != null ? nom : pseudo + " #" + (i + 1)) + " (" + pseudo + ")", new Cible(compte, pseudo, i));
            }
         }

         if (l.size() >= 120) {
            break;
         }
      }

      return l;
   }

   private static Serviteurs.Heros heros(MinecraftServer server, Cible c) {
      ServerPlayer sp = server.getPlayerList().getPlayer(c.compte());
      List<?> persos = personnages(server, c.compte());
      Object perso = c.index() >= 0 && c.index() < persos.size() ? persos.get(c.index()) : null;
      int actif = actif(server, c.compte());
      boolean joue = perso == null || c.index() == actif;
      UUID cle = joue ? c.compte() : idPerso(server, c.compte(), c.index());
      String nom = perso != null && nomDe(perso) != null ? nomDe(perso) : c.pseudo();
      // Seulement des skins de Citizen Personnage : un personnage qui garde son skin Minecraft prend des pièces du
      // catalogue (toujours les mêmes pour lui). Un skin importé n'est connu des joueurs que pour le personnage joué.
      String secours = Serviteurs.piecesAleatoires(net.minecraft.util.RandomSource.create((cle != null ? cle : c.compte()).getMostSignificantBits() ^ c.index()));
      int t = perso == null ? -1 : entier(perso, "tete");
      int co = perso == null ? -1 : entier(perso, "corps");
      int ja = perso == null ? -1 : entier(perso, "jambes");
      String apparence;
      if (t >= 0 && co >= 0 && ja >= 0) {
         apparence = t + "," + co + "," + ja + ",0";
      } else if (t == -2 && joue && !secours.isEmpty()) {
         apparence = "-2,-2,-2,1," + secours;
      } else {
         apparence = secours.isEmpty() ? "" : secours + ",0";
      }
      Mancie prim = cle == null ? null : FactionBridge.primordiale(cle);
      List<String> sorts = new ArrayList<>();
      double vie = 0.0;
      double force = 0.0;
      double armure = 0.0;
      double solidite = 0.0;
      if (joue && sp != null) {
         sorts.addAll(sp.getData(ModAttachments.DATA).spells());
         vie = sp.getMaxHealth();
         force = sansObjets(sp.getAttribute(Attributes.ATTACK_DAMAGE));
         armure = sansObjets(sp.getAttribute(Attributes.ARMOR));
         solidite = sansObjets(sp.getAttribute(Attributes.ARMOR_TOUGHNESS));
      }

      if (prim != null) {
         for (Spell s : Spell.ofMancie(prim)) {
            if (!sorts.contains(s.id())) {
               sorts.add(s.id());
            }
         }
      }

      return new Serviteurs.Heros(nom, c.compte(), apparence, sorts, prim, vie, force, armure, solidite);
   }

   /** Valeur d'un attribut sans ce que donnent l'arme et l'armure portées (le héros a les siennes). */
   private static double sansObjets(AttributeInstance a) {
      if (a == null) {
         return 0.0;
      }

      double v = a.getBaseValue();
      for (AttributeModifier m : a.getModifiers()) {
         if (m.operation() == AttributeModifier.Operation.ADD_VALUE && !"minecraft".equals(m.id().getNamespace())) {
            v += m.amount();
         }
      }

      return v;
   }

   // ------------------------------------------------------------ Citizen Personnage (optionnel)

   private static Object fiche(MinecraftServer server, UUID compte) {
      try {
         Object data = Class.forName("fr.citizen.personnage.data.PersonnageData").getMethod("get", MinecraftServer.class).invoke(null, server);
         return data.getClass().getMethod("fiche", UUID.class).invoke(data, compte);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         return null;
      }
   }

   private static List<?> personnages(MinecraftServer server, UUID compte) {
      Object f = fiche(server, compte);
      try {
         return f == null ? List.of() : (List<?>)f.getClass().getMethod("liste").invoke(f);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return List.of();
      }
   }

   private static int actif(MinecraftServer server, UUID compte) {
      Object f = fiche(server, compte);
      try {
         return f == null ? 0 : (Integer)f.getClass().getMethod("actif").invoke(f);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return 0;
      }
   }

   private static UUID idPerso(MinecraftServer server, UUID compte, int index) {
      Object f = fiche(server, compte);
      try {
         return f == null ? null : (UUID)f.getClass().getMethod("id", int.class).invoke(f, index);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   private static String nomDe(Object perso) {
      try {
         String s = (perso.getClass().getMethod("prenom").invoke(perso) + " " + perso.getClass().getMethod("nom").invoke(perso)).trim();
         return s.isEmpty() ? null : s;
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   private static int entier(Object perso, String champ) {
      try {
         return (Integer)perso.getClass().getMethod(champ).invoke(perso);
      } catch (ReflectiveOperationException | RuntimeException e) {
         return -1;
      }
   }

   /** Joueurs connectés (l'invocateur compris), puis ceux déjà venus sur le serveur. */
   private static Map<String, UUID> connus(ServerPlayer p) {
      Map<String, UUID> l = new LinkedHashMap<>();
      l.put(p.getGameProfile().getName(), p.getUUID());
      for (ServerPlayer q : p.server.getPlayerList().getPlayers()) {
         l.putIfAbsent(q.getGameProfile().getName(), q.getUUID());
      }

      try {
         Path cache = p.server.getServerDirectory().resolve("usercache.json");
         if (Files.isRegularFile(cache)) {
            for (JsonElement e : JsonParser.parseString(Files.readString(cache)).getAsJsonArray()) {
               if (e instanceof JsonObject o && o.has("name") && o.has("uuid") && l.size() < 80) {
                  l.putIfAbsent(o.get("name").getAsString(), UUID.fromString(o.get("uuid").getAsString()));
               }
            }
         }
      } catch (Exception e) {
         // Liste des anciens joueurs illisible : on garde ceux qui sont là.
      }

      return l;
   }

   @Override
   protected boolean toujoursUtile() {
      return true;
   }
}
