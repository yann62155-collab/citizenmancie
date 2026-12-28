package fr.citizen.mancie.sorts.arcanes.porte_des_mancies;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.commun.Repere;
import fr.citizen.mancie.spell.ManaSystem;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.ModAttachments;
import fr.citizen.mancie.spell.Portes;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellCaster;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Grand rituel. Le lanceur choisit un monde, puis pendant une minute les six mancies dessinent chacune leur part d'un
 * cercle géant, et une arche s'ouvre au milieu vers le spawn de ce monde. Relancer le sort la referme.
 */
@Sort(
   actif = true,
   id = "porte_des_mancies",
   mancie = Mancie.ARCANES,
   ordre = 1,
   nom = "Porte des six mancies",
   description = "Rituel d'une minute : les six mancies ouvrent une porte vers le monde choisi. 120 mana en tout. Relancer le sort la referme.",
   recharge = 60,
   mana = 10,
   hereditaire = true
)
public final class PorteDesMancies extends Spell {
   static final int RITE = 0;
   static final int OUVERTE = 1;
   static final int BRISEE = 2;
   static final double RAYON = 9.0;
   /** Part du rituel prise par chaque mancie ; le reste sert à les unir. */
   static final double PAS = 0.14;
   /** Distance des six emblèmes au centre, et part du dessin d'une mancie au bout de laquelle son élément surgit. */
   static final double EMBLEME = 6.3;
   static final double EVEIL = 0.35;
   private static final int DUREE = 1200;
   private static final double MANA = 120.0;
   private static final int MANA_BAS = 15;
   private static final double LAISSE = RAYON + 6.0;
   /** Le grand cercle tolère un terrain un peu bosselé. */
   private static final double PLAT = 1.1;
   private static final double SOUFFLE = 4.0;
   private static final int RAPPEL = 40;
   private static final Mancie[] MANCIES = {
      Mancie.PYROMANCIE, Mancie.LUMINOMANCIE, Mancie.HEMATOMANCIE, Mancie.FURIE_NOCTURNE, Mancie.DRAGON_BLANC, Mancie.DRAGON_NOIR
   };
   private static final SoundEvent[] VOIX = {
      SoundEvents.BLAZE_SHOOT, SoundEvents.BEACON_ACTIVATE, SoundEvents.WARDEN_HEARTBEAT, SoundEvents.PHANTOM_AMBIENT, SoundEvents.GLASS_BREAK, SoundEvents.LIGHTNING_BOLT_THUNDER
   };
   private final Map<UUID, Rite> rites = new HashMap<>();

   private static final class Rite {
      final ServerLevel lvl;
      final Vec3 o;
      final boolean enZ;
      final String monde;
      final int maitreId;
      int age;

      Rite(ServerPlayer p, Vec3 o, boolean enZ, String monde) {
         this.lvl = p.serverLevel();
         this.o = o;
         this.enZ = enZ;
         this.monde = monde;
         this.maitreId = p.getId();
      }
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Rite r = this.rites.get(p.getUUID());
      if (r != null) {
         if (p.isShiftKeyDown()) {
            this.briser(p.getUUID(), "Tu interromps le rituel.");
         } else {
            this.dire(p, "Le rituel vers " + r.monde + " est à " + 100 * r.age / DUREE + " %. Accroupi + relancer : l'arrêter.");
         }
      } else if (Portes.fermer(p.server, p.getUUID())) {
         SpellCaster.recharger(p, this);
         p.sendSystemMessage(Component.literal(this.mancie().symbol() + " Ta porte se referme.").withColor(this.mancie().rgb()));
      } else {
         String monde = Portes.choisi(p);
         if (monde == null) {
            Portes.proposer(p);
         } else {
            this.commencer(p, monde);
         }
      }

      return false;
   }

   private void commencer(ServerPlayer p, String monde) {
      Vec3 devant = Repere.de(p).devant();
      Vec3 o = p.position().add(devant.scale(RAYON + 1.0));
      ServerLevel lvl = p.serverLevel();
      double y = sol(lvl, p, o.x, o.z);
      int plats = 0;
      for (int i = 0; i < 16; i++) {
         double q = Math.PI * i / 8.0;
         plats += Math.abs(sol(lvl, p, o.x + Math.cos(q) * RAYON * 0.8, o.z + Math.sin(q) * RAYON * 0.8) - y) <= PLAT ? 1 : 0;
      }

      if (Double.isNaN(y) || plats < 11) {
         this.dire(p, "Il faut un sol à peu près plat de " + (int)(2.0 * RAYON) + " blocs devant toi.");
         return;
      }

      // L'arche fait face au lanceur.
      boolean enZ = Math.abs(devant.z) < Math.abs(devant.x);
      Vec3 pied = new Vec3(Mth.floor(o.x) + 0.5, Mth.ceil(y - 1.0E-3), Mth.floor(o.z) + 0.5);
      if (!Portes.libre(lvl, pied, enZ)) {
         this.dire(p, "Il faut " + (2 * Portes.DEMI + 1) + " blocs de large et " + Portes.HAUTEUR + " de haut libres au milieu du cercle.");
         return;
      }

      for (Rite r : this.rites.values()) {
         if (r.lvl == lvl && r.o.distanceTo(pied) < 2.0 * RAYON) {
            this.dire(p, "Un autre rituel est trop proche.");
            return;
         }
      }

      if (Portes.proche(lvl, pied, 2.0 * RAYON)) {
         this.dire(p, "Une autre porte est trop proche.");
         return;
      }

      Rite r = new Rite(p, pied, enZ, monde);
      this.rites.put(p.getUUID(), r);
      ManaSystem.pay(p, this);
      this.diffuser(r, RITE);
      son(r, SoundEvents.BEACON_ACTIVATE, 3.0F, 0.5F);
      p.sendSystemMessage(
         Component.literal(
               this.mancie().symbol() + " Le rituel vers " + monde + " commence : reste à moins de " + (int)LAISSE + " blocs pendant une minute. Il boit " + (int)(MANA * 20.0 / DUREE)
                  + " mana par seconde."
            )
            .withColor(this.mancie().rgb())
      );
   }

   private static double sol(ServerLevel lvl, ServerPlayer p, double x, double z) {
      double y = p.getY();
      BlockHitResult hit = lvl.clip(new ClipContext(new Vec3(x, y + 2.6, z), new Vec3(x, y - 3.5, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      return hit.getType() == HitResult.Type.MISS || hit.isInside() ? Double.NaN : hit.getLocation().y;
   }

   // ------------------------------------------------------------ déroulement

   @Override
   protected void tick(ServerPlayer p) {
      Rite r = this.rites.get(p.getUUID());
      if (r == null) {
         return;
      }

      r.age++;
      if (!p.isAlive() || p.isSpectator() || p.level() != r.lvl || p.position().distanceTo(r.o) > LAISSE) {
         this.briser(p.getUUID(), "Le rituel s'effondre : tu t'es trop éloigné.");
      } else if (r.age >= DUREE) {
         this.ouvrir(p, r);
      } else if (!p.isCreative() && ManaSystem.drain(p, MANA / DUREE) <= 0.0) {
         this.briser(p.getUUID(), "Le rituel s'effondre : tu n'as plus de mana.");
      } else {
         this.officier(p, r);
      }
   }

   private void officier(ServerPlayer p, Rite r) {
      int part = (int)Math.round(PAS * DUREE);
      int i = (r.age - 1) / part;
      if ((r.age - 1) % part == 0 && i <= MANCIES.length) {
         boolean union = i == MANCIES.length;
         Component annonce = union
            ? Component.literal("✦ Les six mancies s'unissent…").withColor(this.mancie().rgb())
            : Component.literal(MANCIES[i].symbol() + " " + MANCIES[i].displayName() + " rejoint le cercle.").withColor(MANCIES[i].rgb());
         for (ServerPlayer q : r.lvl.players()) {
            if (q.position().distanceTo(r.o) <= 3.0 * RAYON) {
               bar(q, annonce);
            }
         }

         son(r, union ? SoundEvents.PORTAL_TRIGGER : VOIX[i], union ? 2.0F : 2.5F, union ? 0.6F : 0.7F);
      } else if (r.age % 20 == 0 && (r.age - 1) % part > 50) {
         String faible = !p.isCreative() && ManaSystem.available(p) <= MANA_BAS ? "  —  mana presque à sec !" : "";
         int plein = 20 * r.age / DUREE;
         this.dire(p, "Porte des six mancies  " + "▮".repeat(plein) + "▯".repeat(20 - plein) + faible);
      }

      if ((r.age - 1) % part == (int)Math.round(EVEIL * part) && i < MANCIES.length) {
         son(r, SoundEvents.TRIDENT_THUNDER.value(), 2.0F, 0.6F + 0.1F * i);
         son(r, VOIX[i], 3.0F, 0.5F);
         if (MANCIES[i] == Mancie.DRAGON_NOIR) {
            lightning(r.lvl, embleme(r, i));
         }
      }

      float f = (float)r.age / DUREE;
      if (r.age % Math.max(8, Math.round(40.0F - 32.0F * f)) == 0) {
         son(r, SoundEvents.WARDEN_HEARTBEAT, 1.0F + f, 0.5F + 0.7F * f);
      }

      if (r.age % RAPPEL == 0) {
         this.diffuser(r, RITE);
      }
   }

   private void ouvrir(ServerPlayer p, Rite r) {
      // Personne ne doit se retrouver pris dans l'obsidienne.
      for (LivingEntity e : Repere.autour(p, r.lvl, r.o, SOUFFLE)) {
         push(e, 1.6, r.o);
      }

      if (p.position().subtract(r.o).horizontalDistance() < SOUFFLE) {
         push(p, 1.6, r.o);
      }

      if (!Portes.libre(r.lvl, r.o, r.enZ)) {
         this.briser(p.getUUID(), "Le rituel échoue : quelque chose bloque le milieu du cercle.");
         return;
      }

      Portes.ouvrir(p, r.o, r.enZ, r.monde);
      this.rites.remove(p.getUUID());
      this.diffuser(r, OUVERTE);
      son(r, SoundEvents.END_PORTAL_SPAWN, 4.0F, 0.7F);
      son(r, SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 0.6F);
      son(r, SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
      for (int i = 0; i < MANCIES.length; i++) {
         lightning(r.lvl, embleme(r, i));
      }

      Vec3 o = r.o;
      p.sendSystemMessage(Component.literal("✦ La porte vers " + r.monde + " est ouverte. Relance le sort pour la refermer.").withColor(this.mancie().rgb()));
      CitizenMancie.LOGGER.info("[Citizen Mancie] {} a ouvert une porte vers {} en {} {} {} ({})", p.getGameProfile().getName(), r.monde, (int)o.x, (int)o.y, (int)o.z, r.lvl.dimension().location());
   }

   private void briser(UUID maitre, String raison) {
      Rite r = this.rites.remove(maitre);
      if (r != null) {
         this.diffuser(r, BRISEE);
         son(r, SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
         son(r, SoundEvents.BEACON_DEACTIVATE, 3.0F, 0.5F);
         ServerPlayer p = r.lvl.getServer().getPlayerList().getPlayer(maitre);
         if (p != null) {
            this.dire(p, raison);
         }
      }
   }

   // ------------------------------------------------------------ interruptions

   @Override
   protected void coup(Player auteur, LivingEntity victime) {
      if (auteur != victime && this.rites.containsKey(victime.getUUID())) {
         this.briser(victime.getUUID(), "Le rituel est brisé par un coup de " + auteur.getGameProfile().getName() + ".");
      }
   }

   @Override
   protected void oublier(UUID id) {
      this.briser(id, "Le rituel s'efface.");
   }

   // ------------------------------------------------------------ outils

   private void dire(ServerPlayer p, String texte) {
      bar(p, Component.literal(texte).withColor(this.mancie().rgb()));
   }

   private static Vec3 embleme(Rite r, int i) {
      double q = -Math.PI / 2.0 + Math.PI * (i + 0.5) / 3.0;
      return r.o.add(Math.cos(q) * EMBLEME, 0.0, Math.sin(q) * EMBLEME);
   }

   private static void son(Rite r, SoundEvent s, float volume, float hauteur) {
      r.lvl.playSound(null, r.o.x, r.o.y, r.o.z, s, SoundSource.PLAYERS, volume, hauteur);
   }

   private void diffuser(Rite r, int phase) {
      double axe = r.enZ ? 1.0 : 0.0;
      Portes.montrer(r.lvl, new SpellVisualPayload(r.o.x, r.o.y, r.o.z, phase, axe, 0.0, phase == RITE ? r.age : 0.0, DUREE, 0.0, r.maitreId, 1, this.id()));
   }
}
