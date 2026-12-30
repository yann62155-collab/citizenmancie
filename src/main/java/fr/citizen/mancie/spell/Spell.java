package fr.citizen.mancie.spell;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Un sort. Chacun a son dossier dans « sorts », avec sa classe et son animation. Seul {@link #lancer} est obligatoire ;
 * le reste sert aux sorts qui durent ou qui réagissent à quelque chose. Tout se passe sur le serveur.
 */
public abstract class Spell {
   private static final Pattern NUMBER = Pattern.compile("\\{(/?)([0-9.]+)}");
   private final Sort fiche;

   protected Spell() {
      this.fiche = this.getClass().getAnnotation(Sort.class);
      if (this.fiche == null) {
         throw new IllegalStateException("[Citizen Mancie] Il manque la fiche @Sort sur " + this.getClass().getName());
      }
   }

   // ------------------------------------------------------------ ce que fait le sort

   /** Effet du sort. Faux s'il n'a pas pu partir (aucune cible...) : il ne coûte alors rien. */
   protected abstract boolean lancer(ServerPlayer p);

   /** Distance à laquelle l'animation vise, en blocs ; 0 si le sort part du lanceur. */
   protected double portee() {
      return 0.0;
   }

   /** Animation jouée au lancer. */
   protected String visuel() {
      return this.id();
   }

   /** Point de départ de l'animation. */
   protected Vec3 depart(ServerPlayer p, Vec3 pieds) {
      return pieds;
   }

   /** Vrai si le sort donne son point d'expérience même sans toucher personne. */
   protected boolean toujoursUtile() {
      return false;
   }

   /** Effet de potion pendant lequel l'animation « aura_id » reste autour du joueur, ou null. */
   protected Holder<MobEffect> aura() {
      return null;
   }

   // ------------------------------------------------------------ sorts qui durent

   /** À chaque tick de chaque joueur. */
   protected void tick(ServerPlayer p) {
   }

   protected void connexion(ServerPlayer p) {
   }

   /** Le joueur part : tout ce que le sort lui a prêté doit être repris. */
   protected void deconnexion(ServerPlayer p) {
   }

   /** Annule ce qui était prévu pour ce joueur : départ, ou sorts vidés par le staff. */
   protected void oublier(UUID id) {
   }

   // ------------------------------------------------------------ réactions

   /** Vrai si le sort en cours annule la chute de ce joueur. */
   protected boolean amortit(ServerPlayer p) {
      return false;
   }

   /** Vrai si le sort empêche cette créature de mourir. Demandé avant {@link #renait}. */
   protected boolean protege(LivingEntity e, DamageSource source) {
      return false;
   }

   /** Vrai si le sort rend la vie à ce joueur, que rien d'autre n'a protégé. */
   protected boolean renait(ServerPlayer p, DamageSource source) {
      return false;
   }

   /** Un joueur vient de blesser quelqu'un. */
   protected void coup(Player auteur, LivingEntity victime) {
   }

   // ------------------------------------------------------------ sorts d'ailes

   /** Paire d'ailes ouverte par ce sort, ou null. */
   protected WingKind ailes() {
      return null;
   }

   protected void decollage(ServerPlayer p) {
   }

   /** force : de 0 à 1 selon la vitesse ; forte : faux si l'onde précédente est trop récente pour blesser encore. */
   protected void atterrissage(ServerPlayer p, double force, boolean forte) {
   }

   // ------------------------------------------------------------ fiche

   public final String id() {
      return this.fiche.id();
   }

   public final Mancie mancie() {
      return this.fiche.mancie();
   }

   public final int ordre() {
      return this.fiche.ordre();
   }

   public final String displayName() {
      return this.fiche.nom();
   }

   /** Texte avec les valeurs du niveau : {x} grandit avec la puissance du sort, {/x} diminue. Le reste ne change pas. */
   public final String description(int level) {
      double power = SpellLevels.power(level);
      return NUMBER.matcher(this.fiche.description()).replaceAll(m -> {
         double base = Double.parseDouble(m.group(2));
         return number(m.group(1).isEmpty() ? base * power : base / power);
      });
   }

   private static String number(double v) {
      long tenths = Math.round(v * 10.0);
      return tenths % 10L == 0L ? String.valueOf(tenths / 10L) : tenths / 10L + "," + tenths % 10L;
   }

   public final int cooldownTicks() {
      return (int)Math.round(this.fiche.recharge() * 20.0);
   }

   public final float healthCost() {
      return this.fiche.vie();
   }

   /** Mana payé au lancer : le double de la fiche, pour toutes les mancies. */
   public final int manaCost() {
      return 2 * this.fiche.mana();
   }

   public final boolean interdit() {
      return this.fiche.hereditaire();
   }

   public final boolean actif() {
      return this.fiche.actif();
   }

   @Override
   public final String toString() {
      return this.id();
   }

   // ------------------------------------------------------------ recherche

   public static Spell[] values() {
      return Sorts.parId().values().toArray(new Spell[0]);
   }

   public static Spell byId(String id) {
      return id == null ? null : Sorts.parId().get(MancieData.actuel(id));
   }

   public static List<Spell> ofMancie(Mancie m) {
      List<Spell> list = new ArrayList<>();

      for (Spell s : Sorts.parId().values()) {
         if (s.mancie() == m) {
            list.add(s);
         }
      }

      return list;
   }
}
