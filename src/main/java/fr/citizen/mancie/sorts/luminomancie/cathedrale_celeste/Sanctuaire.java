package fr.citizen.mancie.sorts.luminomancie.cathedrale_celeste;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellTiming;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Un sanctuaire fixe. Les joueurs présents quand les murs se ferment sont ses hôtes : soignés,
 * ils ne peuvent pas y mourir. Monstres et autres joueurs sont repoussés, comme l'hôte qui frappe un autre hôte.
 */
final class Sanctuaire {
   private static final String ID = "cathedrale_celeste";
   /** Demi-largeur et demi-longueur de la nef ; les murs protègent dès leur fermeture. */
   static final double NEF_LARGEUR = 6.0;
   static final double NEF_LONGUEUR = 13.0;
   static final int FERMETURE = 60;
   static final int FIN = FERMETURE + 400;
   private static final double HAUTEUR = 14.0;
   private static final int RAPPEL = 20;
   private static final int RECENT = 200;
   private static final Map<UUID, Sanctuaire> ACTIVES = new HashMap<>();
   private final ServerLevel monde;
   private final Vec3 centre;
   private final Vec3 devant;
   private final Vec3 gauche;
   private final float soin;
   private final Set<UUID> hotes = new HashSet<>();
   private final Map<Integer, Integer> heurts = new HashMap<>();
   private int age;

   private Sanctuaire(ServerPlayer p, float soin) {
      this.monde = p.serverLevel();
      this.centre = p.position();
      this.gauche = SpellTiming.droite(p.getLookAngle()).scale(-1.0);
      this.devant = new Vec3(0.0, 1.0, 0.0).cross(SpellTiming.droite(p.getLookAngle())).normalize();
      this.soin = soin;
      this.hotes.add(p.getUUID());
   }

   static boolean lancer(ServerPlayer p, float puissance) {
      Sanctuaire c = new Sanctuaire(p, 2.0F * puissance);
      ACTIVES.put(p.getUUID(), c);
      boom(c.monde, c.centre, SoundEvents.BEACON_ACTIVATE, 0.6F);
      for (int i = 0; i < 6; i++) {
         float note = 0.6F + 0.15F * i;
         acte(p, c.monde, 6 + i * 8, () -> boom(c.monde, c.centre, SoundEvents.BELL_BLOCK, note));
      }

      acte(p, c.monde, FERMETURE, () -> boom(c.monde, c.centre, SoundEvents.BELL_RESONATE, 0.8F));
      return true;
   }

   static void tick(ServerPlayer p) {
      Sanctuaire c = ACTIVES.get(p.getUUID());
      if (c != null) {
         c.age++;
         if (!p.isAlive() || p.level() != c.monde) {
            clear(p);
         } else if (c.age >= FIN) {
            ACTIVES.remove(p.getUUID());
            boom(c.monde, c.centre, SoundEvents.BEACON_DEACTIVATE, 0.8F);
         } else {
            c.agir(p);
         }
      }
   }

   private void agir(ServerPlayer p) {
      if (this.age == FERMETURE) {
         for (Player o : this.monde.players()) {
            if (this.dedans(o.position(), 0.0) && !querelle(p, o)) {
               this.hotes.add(o.getUUID());
            }
         }
      }

      if (this.age >= FERMETURE) {
         boolean guerir = this.age % 20 == 0;
         double r = NEF_LONGUEUR + 8.0;
         for (LivingEntity e : this.monde.getEntitiesOfClass(LivingEntity.class, new AABB(this.centre, this.centre).inflate(r, HAUTEUR, r), LivingEntity::isAlive)) {
            if (this.ennemi(e)) {
               if (this.age % 2 == 0 && this.dedans(e.position(), 1.0)) {
                  this.repousser(p, e);
               }
            } else if (guerir && this.dedans(e.position(), 0.0)) {
               e.heal(this.soin);
            }
         }
      }

      if (this.age % RAPPEL == 0) {
         Vec3 regard = this.devant;
         montrer(p, Spell.byId(ID), "suite_" + ID, this.centre.add(0.0, 0.15, 0.0), regard, new Vec3(this.age, 0.0, 0.0));
      }
   }

   /** Vrai s'ils se sont battus il y a moins de dix secondes. */
   private static boolean querelle(ServerPlayer p, Player o) {
      return o != p
         && (p.getLastHurtByMob() == o && p.tickCount - p.getLastHurtByMobTimestamp() < RECENT
            || p.getLastHurtMob() == o && p.tickCount - p.getLastHurtMobTimestamp() < RECENT);
   }

   private boolean ennemi(LivingEntity e) {
      if (e instanceof Player o) {
         return !this.hotes.contains(o.getUUID()) && !o.isSpectator() && !o.isCreative();
      }

      return e instanceof Enemy || e instanceof Mob m && m.getTarget() != null && this.hotes.contains(m.getTarget().getUUID());
   }

   private double x(Vec3 v) {
      return v.subtract(this.centre).dot(this.gauche);
   }

   private double z(Vec3 v) {
      return v.subtract(this.centre).dot(this.devant);
   }

   private boolean dedans(Vec3 v, double marge) {
      double y = v.y - this.centre.y;
      return Math.abs(this.x(v)) < NEF_LARGEUR + marge && Math.abs(this.z(v)) < NEF_LONGUEUR + marge && y > -4.0 && y < HAUTEUR;
   }

   private void repousser(ServerPlayer p, LivingEntity e) {
      double x = this.x(e.position());
      double z = this.z(e.position());
      double sx = x < 0.0 ? -1.0 : 1.0;
      double sz = z < 0.0 ? -1.0 : 1.0;
      boolean cote = NEF_LARGEUR - Math.abs(x) < NEF_LONGUEUR - Math.abs(z);
      Vec3 d = cote ? this.gauche.scale(sx) : this.devant.scale(sz);
      e.setDeltaMovement(d.x * 0.65, 0.26, d.z * 0.65);
      e.hurtMarked = true;
      if (this.age - this.heurts.getOrDefault(e.getId(), -20) >= 12) {
         this.heurts.put(e.getId(), this.age);
         Vec3 choc = this.centre
            .add(this.gauche.scale(cote ? sx * NEF_LARGEUR : x))
            .add(this.devant.scale(cote ? z : sz * NEF_LONGUEUR))
            .add(0.0, e.getY() - this.centre.y + 1.2, 0.0);
         montrer(p, Spell.byId(ID), "heurt_" + ID, this.centre, d, choc);
         this.monde.playSound(null, choc.x, choc.y, choc.z, SoundEvents.AMETHYST_BLOCK_HIT, p.getSoundSource(), 1.4F, 0.7F);
      }
   }

   /** Vrai si un sanctuaire retient cette vie. Le vide et /kill passent outre. */
   static boolean retient(LivingEntity e, DamageSource source) {
      if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         for (Sanctuaire c : ACTIVES.values()) {
            if (c.age >= FERMETURE && c.monde == e.level() && !c.ennemi(e) && c.dedans(e.position(), 0.0)) {
               e.setHealth(Math.min(4.0F, e.getMaxHealth()));
               return true;
            }
         }
      }

      return false;
   }

   /** Un hôte qui en blesse un autre perd l'asile. */
   static void agression(Player auteur, LivingEntity victime) {
      if (auteur != victime) {
         for (Map.Entry<UUID, Sanctuaire> c : ACTIVES.entrySet()) {
            if (!c.getKey().equals(auteur.getUUID()) && c.getValue().hotes.contains(victime.getUUID())) {
               c.getValue().hotes.remove(auteur.getUUID());
            }
         }
      }
   }

   static void clear(ServerPlayer p) {
      Sanctuaire c = ACTIVES.remove(p.getUUID());
      if (c != null) {
         montrer(p, Spell.byId(ID), "fin_" + ID, c.centre, c.devant, c.centre);
      }
   }
}
