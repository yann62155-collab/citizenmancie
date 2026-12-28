package fr.citizen.mancie.sorts.hematomancie.eclipse_de_sang;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Magie;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Rituel fixé là où il est lancé ; il s'arrête si le lanceur meurt ou change de monde. */
@Sort(
   actif = true,
   id = "eclipse_de_sang",
   mancie = Mancie.HEMATOMANCIE,
   ordre = 5,
   nom = "Lune de sang",
   description = "Coûte 5 cœurs. À 16 blocs : 6 pluies de lances à {6} dégâts qui te soignent, puis explosion à {40}.",
   recharge = 120,
   mana = 50,
   vie = 10,
   hereditaire = true
)
public final class EclipseDeSang extends Spell {
   public static final double RAYON = 16.0;
   /** Hauteur de la lune au-dessus du sceau. */
   public static final double HAUTEUR = 14.0;
   /** Moments où chaque pluie de lances touche le sol ; assez espacés pour que chacune blesse. */
   private static final int[] PLUIES = {62, 74, 86, 98, 110, 122};
   /** Durée de vol d'une lance. */
   public static final int VOL = 7;
   /** La lune se contracte et attire tout, puis s'écrase. */
   public static final int CHUTE = 138;
   public static final int IMPACT = 160;
   public static final int FIN = 245;

   public static int[] pluies() {
      return PLUIES.clone();
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Vec3 o = p.position();
      ServerLevel lvl = level(p);
      victimes(p, lvl, o).forEach(Magie::touch);
      acte(p, lvl, 0, () -> boom(lvl, o, SoundEvents.WITHER_SPAWN, 0.5F));
      acte(p, lvl, 24, () -> boom(lvl, o, SoundEvents.WARDEN_HEARTBEAT, 0.5F));
      acte(p, lvl, 44, () -> boom(lvl, o, SoundEvents.WARDEN_HEARTBEAT, 0.6F));
      for (int t : PLUIES) {
         acte(p, lvl, t - VOL, () -> boom(lvl, o, SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.7F));
         acte(p, lvl, t, () -> {
            List<LivingEntity> v = victimes(p, lvl, o);
            int blesses = 0;
            for (LivingEntity e : v) {
               if (damage(p, e, 6.0F)) {
                  blesses++;
               }
            }

            // Un coeur par victime, six au plus.
            p.heal(2.0F * Math.min(6, blesses) * power());
            boom(lvl, o, SoundEvents.TRIDENT_HIT_GROUND, 0.6F);
         });
      }

      acte(p, lvl, CHUTE, () -> boom(lvl, o, SoundEvents.WARDEN_SONIC_CHARGE, 0.6F));
      for (int t = CHUTE + 4; t < IMPACT - 2; t += 2) {
         acte(p, lvl, t, () -> victimes(p, lvl, o).forEach(e -> attirer(e, o)));
      }

      acte(p, lvl, IMPACT, () -> {
         for (LivingEntity e : victimes(p, lvl, o)) {
            damage(p, e, 40.0F);
            push(e, 2.2, o);
         }

         boom(lvl, o, SoundEvents.GENERIC_EXPLODE.value(), 0.5F);
         boom(lvl, o, SoundEvents.WARDEN_SONIC_BOOM, 0.6F);
         boom(lvl, o, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F);
      });
      return true;
   }

   private static List<LivingEntity> victimes(ServerPlayer p, ServerLevel lvl, Vec3 o) {
      double r = RAYON;
      return lvl.getEntitiesOfClass(
         LivingEntity.class, new AABB(o, o).inflate(r), e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(o) <= r * r
      );
   }

   /** Traîne vers le centre, moins fort pour ce qui résiste au recul. */
   private static void attirer(LivingEntity e, Vec3 o) {
      Vec3 vers = o.subtract(e.position());
      double d = vers.horizontalDistance();
      double f = 1.0 - Math.min(1.0, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
      if (d > 1.5 && f > 0.0) {
         double v = 0.32 * f / d;
         e.setDeltaMovement(e.getDeltaMovement().multiply(0.5, 0.8, 0.5).add(vers.x * v, 0.05 * f, vers.z * v));
         e.hurtMarked = true;
      }
   }
}
