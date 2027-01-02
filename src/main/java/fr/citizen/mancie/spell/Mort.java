package fr.citizen.mancie.spell;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * PNJ invoqué par le nécromancien : un corps de joueur. Son apparence vient d'un personnage de Citizen Personnage
 * (« tete,corps,jambes,actif »), sinon du skin du joueur dont il porte l'identifiant, sinon d'un skin par défaut.
 */
public class Mort extends PathfinderMob {
   private static final EntityDataAccessor<String> APPARENCE = SynchedEntityData.defineId(Mort.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Optional<UUID>> MODELE = SynchedEntityData.defineId(Mort.class, EntityDataSerializers.OPTIONAL_UUID);

   public Mort(EntityType<? extends Mort> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
   }

   @Override
   protected void registerGoals() {
      this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
      this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, 1.15, true));
      this.goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 8.0F));
      this.goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
   }

   public static AttributeSupplier.Builder attributs() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, 24.0)
         .add(Attributes.ATTACK_DAMAGE, 3.5)
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   @Override
   protected void defineSynchedData(SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(APPARENCE, "");
      b.define(MODELE, Optional.empty());
   }

   public String apparence() {
      return this.entityData.get(APPARENCE);
   }

   public void apparence(String a) {
      this.entityData.set(APPARENCE, a == null ? "" : a);
   }

   public Optional<UUID> modele() {
      return this.entityData.get(MODELE);
   }

   public void modele(UUID id) {
      this.entityData.set(MODELE, Optional.ofNullable(id));
   }

   public net.minecraft.world.entity.ai.goal.GoalSelector buts() {
      return this.goalSelector;
   }

   public net.minecraft.world.entity.ai.goal.GoalSelector cibles() {
      return this.targetSelector;
   }

   @Override
   public boolean removeWhenFarAway(double distance) {
      return false;
   }
}
