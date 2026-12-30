package fr.citizen.mancie.spell;

import fr.citizen.mancie.network.ChoixPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Choix fait par le joueur avant un sort : la liste s'ouvre au premier lancer, et le sort est relancé avec la réponse,
 * en repassant par toutes les vérifications (recharge, mana, sort connu).
 */
public final class Choix {
   private static final long VALIDE = 1200L;
   private static final Map<UUID, Attente> ATTENTES = new HashMap<>();
   private static final Map<UUID, List<String>> PRIS = new HashMap<>();

   private record Attente(String sort, List<String> options, int max, long quand) {
   }

   private Choix() {
   }

   public static void proposer(ServerPlayer p, String sort, String titre, List<String> options, int max) {
      if (!p.connection.hasChannel(ChoixPayload.TYPE)) {
         Magie.bar(p, Component.literal("Il faut le mod Citizen Mancie pour ce sort.").withColor(11154227));
         return;
      }

      if (options.isEmpty()) {
         Magie.bar(p, Component.literal("Rien à choisir pour le moment.").withColor(11154227));
         return;
      }

      ATTENTES.put(p.getUUID(), new Attente(sort, List.copyOf(options), max, p.serverLevel().getGameTime()));
      PacketDistributor.sendToPlayer(p, new ChoixPayload(sort, titre, options, max), new CustomPacketPayload[0]);
   }

   public static void reponse(ServerPlayer p, String sort, List<String> choix) {
      Attente a = ATTENTES.remove(p.getUUID());
      if (a == null || !a.sort().equals(sort) || p.serverLevel().getGameTime() - a.quand() > VALIDE || choix.isEmpty() || choix.size() > a.max()) {
         return;
      }

      for (String c : choix) {
         if (!a.options().contains(c)) {
            return;
         }
      }

      PRIS.put(p.getUUID(), List.copyOf(choix));
      try {
         SpellCaster.cast(p, sort);
      } finally {
         PRIS.remove(p.getUUID());
      }
   }

   /** Ce que le joueur vient de choisir pour ce lancer, ou null. */
   public static List<String> pris(ServerPlayer p) {
      return PRIS.get(p.getUUID());
   }
}
