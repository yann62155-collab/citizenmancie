package fr.citizen.mancie.spell;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Les paires d'ailes : même façon de voler, mais les dragons, primordiaux, vont plus vite, plus haut et se fatiguent moins. */
public enum WingKind {
   BLOOD(1.0, 2.0, 1.0, 5.0, 0.70, 1.3434, 25, 0.45, 0.55, 0.18, 1.5, 0.0, 0.0, 1.0),
   WHITE_DRAGON(0.5, 1.0, 0.5, 3.0, 1.0, 1.9988, 15, 0.70, 0.85, 0.40, 2.2, 0.04, 2.1, 1.7),
   BLACK_DRAGON(0.5, 1.0, 0.5, 3.0, 1.0, 1.9988, 15, 0.70, 0.85, 0.40, 2.2, 0.04, 2.1, 1.7);

   /** La poussée continue s'éteint dès qu'on lève la tête (environ 20 degrés) : grimper demande de battre des ailes. */
   private static final double NO_THRUST_UP = 0.35;
   /** Mana par seconde en vol, puis suspendu ; mana d'un battement, puis d'un envol à fond. */
   final double drain;
   final double hoverDrain;
   private final double flapMana;
   private final double takeoffMana;
   private final double takeoffMin;
   private final double takeoffMax;
   private final int chargeTicks;
   private final double lift;
   private final double maxLift;
   private final double push;
   private final double maxPushed;
   private final double thrust;
   private final double cruise;
   private final double hoverSpeed;

   WingKind(
      double drain, double hoverDrain, double flapMana, double takeoffMana, double takeoffMin, double takeoffMax, int chargeTicks,
      double lift, double maxLift, double push, double maxPushed, double thrust, double cruise, double hoverSpeed
   ) {
      this.drain = drain;
      this.hoverDrain = hoverDrain;
      this.flapMana = flapMana;
      this.takeoffMana = takeoffMana;
      this.takeoffMin = takeoffMin;
      this.takeoffMax = takeoffMax;
      this.chargeTicks = chargeTicks;
      this.lift = lift;
      this.maxLift = maxLift;
      this.push = push;
      this.maxPushed = maxPushed;
      this.thrust = thrust;
      this.cruise = cruise;
      this.hoverSpeed = hoverSpeed;
   }

   /** Ailes ouvertes par ce sort, ou null. */
   public static WingKind of(Spell s) {
      return s.ailes();
   }

   /** Le sort qui ouvre ces ailes, ou null s'il a été retiré du mod. */
   public Spell spell() {
      for (Spell s : Sorts.parId().values()) {
         if (s.ailes() == this) {
            return s;
         }
      }

      return null;
   }

   public boolean dragon() {
      return this != BLOOD;
   }

   public double flapMana() {
      return this.flapMana;
   }

   /** Mana d'un envol, selon la charge de 0 à 1. */
   public double takeoffMana(float charge) {
      return this.takeoffMana * charge;
   }

   /** À fond : 10 blocs pour les ailes de sang, 20 pour les dragons. */
   public double takeoffSpeed(float charge) {
      return Mth.lerp(charge, this.takeoffMin, this.takeoffMax);
   }

   public int chargeTicks() {
      return this.chargeTicks;
   }

   public double hoverSpeed() {
      return this.hoverSpeed;
   }

   /** Vitesse après un battement en plein vol plané. */
   public Vec3 flap(Vec3 v, Vec3 look) {
      double y = v.y < 0.0 ? v.y * 0.4 : v.y;
      double lifted = Math.max(v.y, Math.min(this.maxLift, y + this.lift));
      double k = v.horizontalDistance() < this.maxPushed ? this.push : 0.0;
      return new Vec3(v.x + look.x * k, lifted, v.z + look.z * k);
   }

   /** Les dragons gardent leur élan tout seuls : poussée continue vers le regard, jusqu'à leur vitesse de croisière. */
   public Vec3 cruise(Vec3 v, Vec3 look) {
      double k = this.thrust * Mth.clamp(1.0 - look.y / NO_THRUST_UP, 0.0, 1.0);
      return v.length() < this.cruise ? v.add(look.x * k, 0.0, look.z * k) : v;
   }
}
