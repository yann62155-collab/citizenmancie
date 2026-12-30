package fr.citizen.mancie.sorts.necromancie.appel_des_heros;

import static fr.citizen.mancie.spell.Magie.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.Choix;
import fr.citizen.mancie.spell.ManaSystem;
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
   description = "Rituel sous l'orage : les échos de deux joueurs de ton choix se lèvent pour 90 s, avec leur visage, leurs sorts et un équipement de légende.",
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
         List<String> options = new ArrayList<>();
         connus(p).forEach((nom, id) -> {
            String rp = nomRp(p.server, id);
            options.add(rp != null ? nom + " — " + rp : nom);
         });
         Choix.proposer(p, this.id(), "☠ Appel des héros déchus ☠", options, 2);
         return false;
      }

      ServerLevel lvl = level(p);
      Repere r = Repere.de(p);
      Vec3 o = p.position();
      List<Serviteurs.Heros> heros = new ArrayList<>();
      Map<String, UUID> connus = connus(p);
      for (String choix : pris) {
         String nom = choix.split(" — ")[0];
         heros.add(heros(p.server, nom, connus.get(nom)));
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
               p.sendSystemMessage(Component.literal("☠ L'écho de " + (h.nomRp() != null ? h.nomRp() : h.nom()) + " se lève" + (h.primordial() ? ", avec la puissance des primordiaux." : ".")).withColor(this.mancie().rgb()));
            }
         });
      }

      acte(p, lvl, LEVER, () -> boom(lvl, o, SoundEvents.WITHER_SPAWN, 0.6F));
      boom(lvl, o, SoundEvents.WARDEN_EMERGE, 0.5F);
      boom(lvl, o, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.3F);
      return true;
   }

   private static Serviteurs.Heros heros(MinecraftServer server, String nom, UUID id) {
      ServerPlayer modele = server.getPlayerList().getPlayerByName(nom);
      if (modele == null) {
         return new Serviteurs.Heros(nom, nomRp(server, id), id, null, List.of(), false);
      }

      MancieData d = modele.getData(ModAttachments.DATA);
      UUID uid = modele.getUUID();
      return new Serviteurs.Heros(modele.getGameProfile().getName(), nomRp(server, uid), uid, modele.getGameProfile(), d.spells(), ManaSystem.primordial(modele, d));
   }

   /** « Prénom Nom » du personnage Citizen Personnage du joueur, ou null. */
   private static String nomRp(MinecraftServer server, UUID id) {
      if (id == null) {
         return null;
      }

      try {
         Object r = Class.forName("fr.citizen.personnage.api.PersonnageAPI").getMethod("nom", MinecraftServer.class, UUID.class).invoke(null, server, id);
         if (r instanceof String[] n && n.length == 2) {
            String s = ((n[0] == null ? "" : n[0]) + " " + (n[1] == null ? "" : n[1])).trim();
            return s.isEmpty() ? null : s;
         }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         // Citizen Personnage absent : on garde le pseudo.
      }

      return null;
   }

   /** Joueurs connectés, puis ceux déjà venus sur le serveur, avec leur identifiant. */
   private static Map<String, UUID> connus(ServerPlayer p) {
      Map<String, UUID> l = new LinkedHashMap<>();
      for (ServerPlayer q : p.server.getPlayerList().getPlayers()) {
         if (q != p) {
            l.put(q.getGameProfile().getName(), q.getUUID());
         }
      }

      try {
         Path cache = p.server.getServerDirectory().resolve("usercache.json");
         if (Files.isRegularFile(cache)) {
            for (JsonElement e : JsonParser.parseString(Files.readString(cache)).getAsJsonArray()) {
               if (e instanceof JsonObject o && o.has("name") && o.has("uuid") && l.size() < 120) {
                  String n = o.get("name").getAsString();
                  if (!n.equalsIgnoreCase(p.getGameProfile().getName())) {
                     l.putIfAbsent(n, UUID.fromString(o.get("uuid").getAsString()));
                  }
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
