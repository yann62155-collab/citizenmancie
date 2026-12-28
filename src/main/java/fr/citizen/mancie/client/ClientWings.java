package fr.citizen.mancie.client;

import fr.citizen.mancie.network.WingActionPayload;
import fr.citizen.mancie.spell.BloodWings;
import fr.citizen.mancie.spell.WingAction;
import fr.citizen.mancie.spell.WingKind;
import fr.citizen.mancie.spell.WingsState;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Ailes visibles autour du joueur, et commandes de vol du joueur local. */
public final class ClientWings {
   private static final Map<Integer, Wing> WINGS = new HashMap<>();
   private static boolean jumpHeld = false;
   private static int flapCooldown = 0;
   /** Le vol stationnaire demande deux appuis rapprochés, tous les deux en l'air. */
   private static final int DOUBLE_JUMP_TICKS = 7;
   /** En dessous, un appui au sol reste un saut ordinaire. */
   private static final int TAP_TICKS = 5;
   private static final int NEVER = -100;
   private static int lastAirPress = NEVER;
   /** Durée de l'appui au sol en cours, ou -1. */
   private static int groundPress = -1;
   private static boolean launched = false;
   private static boolean creativeFlight = false;
   /** Vol stationnaire : vitesses visées en blocs par tick, et inertie. */
   private static final double HOVER_FORWARD = 0.26;
   private static final double HOVER_SPRINT = 0.40;
   private static final double HOVER_SIDE = 0.15;
   private static final double HOVER_ACCELERATION = 0.06;
   private static final double HOVER_BRAKING = 0.045;
   private static final double AIR_FRICTION = 0.91;
   private static final double VERTICAL_FRICTION = 0.98;

   /** Posture à donner au corps par les mods d'animation. */
   public enum Posture {
      NONE,
      CHARGE,
      HOVER,
      HOVER_FORWARD
   }

   private ClientWings() {
   }

   public static void handle(int entityId, WingKind kind, WingsState state) {
      if (state == WingsState.OFF) {
         Wing w = WINGS.get(entityId);
         if (w != null) {
            w.active = false;
            w.hover = false;
            w.charging = false;
         }
      } else {
         Wing w = WINGS.get(entityId);
         if (w == null || w.kind != kind) {
            w = new Wing(kind);
            WINGS.put(entityId, w);
         }

         w.active = true;
         w.apply(state);
      }
   }

   /** Vrai tant que les ailes de cette entité ne se referment pas. */
   public static boolean isOpen(int entityId) {
      Wing w = WINGS.get(entityId);
      return w != null && w.active;
   }

   public static Posture posture(Player p) {
      Wing w = WINGS.get(p.getId());
      if (w == null || !w.active) {
         return Posture.NONE;
      } else if (w.charging) {
         return Posture.CHARGE;
      } else if (!w.hover && !p.getAbilities().flying || p.onGround()) {
         return Posture.NONE;
      }

      double dx = p.getX() - p.xo;
      double dz = p.getZ() - p.zo;
      return dx * dx + dz * dz > 0.01 ? Posture.HOVER_FORWARD : Posture.HOVER;
   }

   static List<Map<Integer, Wing>> wings() {
      return List.of(WINGS);
   }

   static void reset() {
      WINGS.clear();
      jumpHeld = false;
      flapCooldown = 0;
      forget();
   }

   private static void forget() {
      lastAirPress = NEVER;
      groundPress = -1;
      launched = false;
      creativeFlight = false;
   }

   static void tick(ClientLevel level) {
      if (flapCooldown > 0) {
         flapCooldown--;
      }

      tick(level, WINGS);
   }

   private static void tick(ClientLevel level, Map<Integer, Wing> wings) {
      Iterator<Map.Entry<Integer, Wing>> it = wings.entrySet().iterator();
      while (it.hasNext()) {
         Map.Entry<Integer, Wing> entry = it.next();
         Wing w = entry.getValue();
         Player p = level.getEntity(entry.getKey()) instanceof Player found ? found : null;
         w.tick(p);
         if (!w.active && w.spread <= 0.0F && w.left.isEmpty() && w.right.isEmpty()) {
            it.remove();
         } else if (p != null && w.spread > 0.0F) {
            BloodWingsRenderer.drip(level, p, w);
            w.effects(level, p);
         } else {
            w.left.cut();
            w.right.cut();
         }
      }
   }

   /**
    * Au sol : un appui bref saute, un appui maintenu charge l'envol. En l'air : un appui plane puis bat des ailes,
    * deux appuis rapprochés passent en vol stationnaire, deux autres repartent en planant.
    */
   static void onInput(LocalPlayer p, Input input) {
      boolean held = input.jumping;
      boolean pressed = held && !jumpHeld;
      jumpHeld = held;
      Wing w = WINGS.get(p.getId());
      if (w == null || !w.active) {
         forget();
         return;
      }

      boolean flying = p.getAbilities().flying;
      if (flying || !p.onGround() && !BloodWings.canGlide(p) || p.isInWater() || p.isInLava() || p.isPassenger()) {
         // Vol créatif, eau, échelle, monture : commandes normales du jeu.
         endCharge(w);
         endHover(w);
         forget();
         creativeFlight = flying;
         return;
      }

      if (p.onGround()) {
         endHover(w);
         launched = false;
         creativeFlight = false;
         lastAirPress = NEVER;
         onGround(p, w, input, held, pressed);
         return;
      }

      endCharge(w);
      // Le saut appartient aux ailes : sinon le jeu lancerait son propre vol créatif.
      input.jumping = false;
      boolean twice = pressed && p.tickCount - lastAirPress <= DOUBLE_JUMP_TICKS;
      if (pressed) {
         lastAirPress = twice ? NEVER : p.tickCount;
      }

      if (w.hover) {
         if (twice) {
            endHover(w);
            glide(p);
         } else {
            hover(p, w, input, held);
         }
      } else if (twice) {
         startHover(p, w, input, held);
      } else if (p.isFallFlying()) {
         if (pressed) {
            flap(p, w);
         }

         p.setDeltaMovement(w.kind.cruise(p.getDeltaMovement(), p.getLookAngle()));
      } else if (launched) {
         // L'envol va jusqu'en haut, espace maintenu ou non, puis on y reste suspendu.
         if (p.getDeltaMovement().y <= 0.08) {
            startHover(p, w, input, held);
         }
      } else if (pressed || creativeFlight) {
         glide(p);
      }

      creativeFlight = false;
   }

   private static void onGround(LocalPlayer p, Wing w, Input input, boolean held, boolean pressed) {
      input.jumping = false;
      if (pressed) {
         groundPress = 0;
      }

      if (groundPress < 0) {
         return;
      }

      if (held) {
         groundPress++;
         if (groundPress > TAP_TICKS) {
            charge(p, w, input);
         }
      } else if (w.charging) {
         float power = chargePower(w);
         endCharge(w);
         takeoff(p, w, power);
      } else {
         groundPress = -1;
         input.jumping = true;
      }
   }

   private static float chargePower(Wing w) {
      return Math.clamp((float)(groundPress - TAP_TICKS) / w.kind.chargeTicks(), 0.0F, 1.0F);
   }

   private static void charge(LocalPlayer p, Wing w, Input input) {
      if (!p.isCreative() && ClientSpellData.mana() < w.kind.takeoffMana(1.0F)) {
         p.displayClientMessage(Component.literal("Pas assez de mana pour l'envol.").withColor(0x5A8CFF), true);
         return;
      }

      if (!w.charging) {
         w.apply(WingsState.CHARGE);
         send(WingAction.CHARGE, 0.0F);
      }

      // Bien ancré au sol pendant la charge.
      input.leftImpulse *= 0.3F;
      input.forwardImpulse *= 0.3F;
      float power = chargePower(w);
      int full = Math.round(power * 10.0F);
      if (power < 1.0F || groundPress % 10 == 0) {
         p.displayClientMessage(Component.literal("Envol  " + "▮".repeat(full) + "▯".repeat(10 - full)).withColor(power < 1.0F ? w.style.glow : w.style.edge), true);
      }

      if (groundPress == TAP_TICKS + w.kind.chargeTicks()) {
         p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.8F, 1.4F, false);
      }
   }

   private static void takeoff(LocalPlayer p, Wing w, float power) {
      double ahead = (0.12 + 0.13 * power) * w.kind.hoverSpeed();
      Vec3 v = p.getDeltaMovement();
      double yaw = Math.toRadians(p.getYRot());
      p.setDeltaMovement(v.x - Math.sin(yaw) * ahead, w.kind.takeoffSpeed(power), v.z + Math.cos(yaw) * ahead);
      p.resetFallDistance();
      p.hasImpulse = true;
      launched = true;
      w.apply(WingsState.TAKEOFF);
      p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, w.kind.dragon() ? 1.5F : 0.9F, w.kind.dragon() ? 0.55F : 0.75F, false);
      send(WingAction.TAKEOFF, power);
   }

   private static void endCharge(Wing w) {
      groundPress = -1;
      if (w.charging) {
         w.apply(WingsState.CHARGE_END);
         send(WingAction.CHARGE_END, 0.0F);
      }
   }

   private static void glide(LocalPlayer p) {
      launched = false;
      p.startFallFlying();
      send(WingAction.GLIDE, 0.0F);
   }

   private static void startHover(LocalPlayer p, Wing w, Input input, boolean held) {
      launched = false;
      if (p.isFallFlying()) {
         p.stopFallFlying();
      }

      if (p.isCreative()) {
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
      } else if (ClientSpellData.mana() >= w.kind.flapMana()) {
         w.apply(WingsState.HOVER);
         send(WingAction.HOVER, 0.0F);
         hover(p, w, input, held);
      } else {
         glide(p);
      }
   }

   private static void endHover(Wing w) {
      if (w.hover) {
         w.apply(WingsState.HOVER_END);
         send(WingAction.HOVER_END, 0.0F);
      }
   }

   /** Suspendu à ses ailes : chaque battement soulève le corps, qui retombe un peu ensuite ; il démarre et freine lourdement. */
   private static void hover(LocalPlayer p, Wing w, Input input, boolean held) {
      Vec3 v = p.getDeltaMovement();
      double side = Mth.clamp(input.leftImpulse, -1.0F, 1.0F);
      double front = Mth.clamp(input.forwardImpulse, -1.0F, 1.0F);
      boolean moving = side != 0.0 || front != 0.0;
      boolean sprint = Minecraft.getInstance().options.keySprint.isDown() || p.isSprinting();
      front *= front < 0.0 ? HOVER_SIDE : (sprint ? HOVER_SPRINT : HOVER_FORWARD);
      front *= w.kind.hoverSpeed();
      side = side * HOVER_SIDE * w.kind.hoverSpeed() + 0.012 * Math.sin(w.age * 0.06);
      double sin = Math.sin(Math.toRadians(p.getYRot()));
      double cos = Math.cos(Math.toRadians(p.getYRot()));
      double k = moving ? HOVER_ACCELERATION : HOVER_BRAKING;
      // On annule le frottement du jeu pour garder l'élan, et les coups reçus continuent de pousser.
      double x = Mth.lerp(k, v.x / AIR_FRICTION, side * cos - front * sin);
      double z = Mth.lerp(k, v.z / AIR_FRICTION, front * cos + side * sin);
      double lift = (held ? 0.17 : (input.shiftKeyDown ? -0.26 : 0.0)) * w.kind.hoverSpeed();
      double beat = (held ? 0.12 : 0.075) * Math.sin(w.phase);
      double y = Mth.lerp(0.3, v.y / VERTICAL_FRICTION + p.getGravity(), lift + beat);
      p.setDeltaMovement(x, y, z);
      p.resetFallDistance();
      input.leftImpulse = 0.0F;
      input.forwardImpulse = 0.0F;
      input.shiftKeyDown = false;
   }

   private static void send(WingAction action, float charge) {
      PacketDistributor.sendToServer(new WingActionPayload(action, charge));
   }

   private static void flap(LocalPlayer p, Wing w) {
      if (flapCooldown == 0 && (p.isCreative() || ClientSpellData.mana() >= w.kind.flapMana())) {
         flapCooldown = BloodWings.FLAP_DELAY;
         w.flapAge = 0;
         BloodWings.flap(p, w.kind);
         p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, w.kind.dragon() ? 1.1F : 0.45F, w.kind.dragon() ? 0.75F : 1.15F, false);
         send(WingAction.FLAP, 0.0F);
      }
   }

   static final class Wing {
      static final int FLAP_TICKS = 14;
      /** Un simple petit saut n'ouvre pas les ailes en grand. */
      private static final int AIR_TICKS = 5;
      /** Temps où les ailes restent grandes ouvertes après le cocon. */
      private static final int UNFOLD_TICKS = 13;
      final WingKind kind;
      final WingStyle style;
      boolean active = true;
      int age;
      int flapAge = FLAP_TICKS;
      float spread;
      float spreadO;
      float glide;
      float glideO;
      /** Piqué, virage, puis avancement et ampleur du battement de croisière. */
      float dive;
      float diveO;
      float bank;
      float bankO;
      float phase;
      float phaseO;
      float amp = 0.4F;
      float ampO = 0.4F;
      private float lastYaw = Float.NaN;
      private int airTicks;
      boolean hover;
      boolean charging;
      /** Vrai un seul tick, pour l'effet au sol de l'envol. */
      private boolean burst;
      /** Ticks depuis le lancement, tant que l'ouverture en cocon n'est pas finie ; sinon -1. */
      private int opening = -1;
      float cocoon;
      float cocoonO;
      /** Queue des dragons, null pour les ailes de sang. */
      final DragonTail tail;
      final WingTrail left;
      final WingTrail right;

      Wing(WingKind kind) {
         this.kind = kind;
         this.style = WingStyle.of(kind);
         this.tail = kind.dragon() ? new DragonTail() : null;
         this.left = new WingTrail(this.style.trailLife);
         this.right = new WingTrail(this.style.trailLife);
      }

      void apply(WingsState state) {
         switch (state) {
            case FLAP -> this.flapAge = 0;
            case HOVER -> this.hover = true;
            case HOVER_END -> this.hover = false;
            case CHARGE -> this.charging = true;
            case CHARGE_END -> this.charging = false;
            case TAKEOFF -> {
               this.charging = false;
               this.flapAge = 0;
               this.burst = true;
            }
            case OPENING -> this.opening = 0;
            case ON, OFF -> {
            }
         }
      }

      /** Poussière de sang aspirée pendant la charge, puis souffle au sol quand on décolle. */
      private void effects(ClientLevel level, Player p) {
         if (this.charging) {
            for (int i = 0; i < 2; i++) {
               double q = level.random.nextDouble() * Mth.TWO_PI;
               double r = 0.8 + level.random.nextDouble() * 0.9;
               // La poussière du jeu divise sa vitesse par dix, pas les flocons ni les étincelles.
               double v = this.kind.dragon() ? 0.2 : 2.0;
               level.addParticle(this.style.drop, p.getX() + Math.cos(q) * r, p.getY() + 0.1, p.getZ() + Math.sin(q) * r, -Math.cos(q) * v, v * 0.5, -Math.sin(q) * v);
            }
         }

         if (this.kind.dragon() && this.flapAge == FLAP_TICKS / 3 && this.glide > 0.4F) {
            // Souffle d'air chassé par chaque grand battement.
            for (int i = 0; i < 20; i++) {
               double q = Mth.TWO_PI * i / 20.0;
               level.addParticle(ParticleTypes.CLOUD, p.getX() + Math.cos(q), p.getY() + 0.3, p.getZ() + Math.sin(q), Math.cos(q) * 0.35, -0.12, Math.sin(q) * 0.35);
            }
         }

         if (this.burst) {
            this.burst = false;
            for (int i = 0; i < 28; i++) {
               double q = Mth.TWO_PI * i / 28.0;
               level.addParticle(ParticleTypes.CLOUD, p.getX() + Math.cos(q) * 0.5, p.getY() + 0.1, p.getZ() + Math.sin(q) * 0.5, Math.cos(q) * 0.28, 0.02, Math.sin(q) * 0.28);
               level.addParticle(this.style.drop, p.getX() + Math.cos(q) * 1.2, p.getY() + 0.15, p.getZ() + Math.sin(q) * 1.2, 0.0, 0.5, 0.0);
            }
         }
      }

      boolean opening() {
         return this.opening >= 0;
      }

      /** 0 au sol ou dans le cocon, 1 ailes déployées en vol. */
      float flying(float pt) {
         return Mth.lerp(pt, this.glideO, this.glide) * (1.0F - Mth.lerp(pt, this.cocoonO, this.cocoon));
      }

      /** Cocon, puis ouverture d'un coup au moment où le serveur déclenche l'onde. */
      private void open() {
         this.cocoonO = this.cocoon;
         boolean wrapped = this.active && this.opening >= 0 && this.opening < BloodWings.COCOON_TICKS;
         if (wrapped) {
            this.cocoon = this.spread <= 0.0F ? 1.0F : Math.min(1.0F, this.cocoon + 0.34F);
         } else {
            this.cocoon = Math.max(0.0F, this.cocoon - 0.34F);
         }

         if (this.opening == BloodWings.COCOON_TICKS) {
            this.flapAge = 0;
         }

         if (this.opening >= 0 && ++this.opening > BloodWings.COCOON_TICKS + UNFOLD_TICKS) {
            this.opening = -1;
         }
      }

      WingTrail trail(int side) {
         return side > 0 ? this.right : this.left;
      }

      private void tick(Player p) {
         this.age++;
         this.spreadO = this.spread;
         this.glideO = this.glide;
         this.diveO = this.dive;
         this.bankO = this.bank;
         this.phaseO = this.phase;
         this.ampO = this.amp;
         this.open();
         boolean lying = p != null && p.isFallFlying();
         boolean suspended = p != null && p.getAbilities().flying;
         this.airTicks = p != null && !p.onGround() && !p.isInWater() && !p.isPassenger() && !p.onClimbable() ? this.airTicks + 1 : 0;
         // Les autres joueurs ne savent pas qu'on vole sur place : le corps debout en l'air suffit à le deviner.
         boolean hover = !lying && (suspended || this.hover || this.airTicks > AIR_TICKS);
         boolean gliding = lying || hover || this.charging || this.opening > BloodWings.COCOON_TICKS;
         float pitch = lying ? p.getXRot() : 0.0F;
         float yaw = p != null ? p.getYRot() : 0.0F;
         float turn = Float.isNaN(this.lastYaw) ? 0.0F : Mth.wrapDegrees(yaw - this.lastYaw);
         this.lastYaw = yaw;
         float climb = Mth.clamp(-pitch / 40.0F, 0.0F, 1.0F);
         this.spread = Mth.clamp(this.spread + (this.active ? (this.kind.dragon() ? 0.2F : 0.1F) : -0.12F), 0.0F, 1.0F);
         this.glide += ((gliding ? 1.0F : 0.0F) - this.glide) * 0.22F;
         this.dive += (Mth.clamp((pitch - 12.0F) / 33.0F, 0.0F, 1.0F) - this.dive) * 0.2F;
         this.bank += (Mth.clamp(turn / 9.0F, -1.0F, 1.0F) - this.bank) * 0.18F;
         boolean beating = hover;
         this.amp += ((beating ? 0.72F : 0.42F + 0.3F * climb) * (1.0F - this.dive) - this.amp) * 0.15F;
         if (this.charging) {
            // Ailes dressées en haut du battement, tendues, prêtes à s'abattre.
            this.amp += (0.95F - this.amp) * 0.15F;
            this.phase += ((float)Math.ceil(this.phase / Mth.TWO_PI - 0.02F) * Mth.TWO_PI + 0.04F * Mth.sin(this.age * 2.1F) - this.phase) * 0.2F;
         } else {
            this.phase += beating ? 0.36F : 0.24F + 0.1F * climb;
         }

         this.left.fade(this.age);
         this.right.fade(this.age);
         if (this.flapAge < FLAP_TICKS) {
            this.flapAge++;
         }
      }
   }
}
