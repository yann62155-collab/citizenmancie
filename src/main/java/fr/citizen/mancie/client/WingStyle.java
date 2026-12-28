package fr.citizen.mancie.client;

import fr.citizen.mancie.spell.WingKind;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;

/** Couleurs et taille d'une paire d'ailes ; les ailes de dragon sont dressées au-dessus du dos tant que le corps reste debout. */
enum WingStyle {
   BLOOD(0x700510, 0xC80E20, 0xD01C28, 0xFF3050, 0xFF4055, 0xFF2844, 1.0F, 1.0F, 1.0F, 100, false, new DustParticleOptions(new Vector3f(0.62F, 0.02F, 0.06F), 0.9F)),
   WHITE_DRAGON(0x1450C8, 0x9CE0FF, 0xE8F8FF, 0x3A8CFF, 0xF0FBFF, 0x90D8FF, 1.15F, 1.9F, 2.0F, 160, false, ParticleTypes.SNOWFLAKE),
   BLACK_DRAGON(0x0C0407, 0x2E070C, 0x1A080B, 0xFF1028, 0xB81A14, 0xFF6A38, 1.15F, 1.9F, 2.0F, 160, true, ParticleTypes.ELECTRIC_SPARK);

   /** Voile près des os, voile au bord, os, lueur des os, liseré, traînée. */
   final int skin;
   final int skinEdge;
   final int bone;
   final int glow;
   final int edge;
   final int trail;
   /** Taille repliées au sol, puis déployées en vol. */
   final float groundScale;
   final float airScale;
   /** Largeur du sillage, et sa durée en ticks à pleine vitesse. */
   final float trailWidth;
   final int trailLife;
   final boolean lightning;
   final ParticleOptions drop;

   boolean dragon() {
      return this != BLOOD;
   }

   static WingStyle of(WingKind kind) {
      return switch (kind) {
         case BLOOD -> BLOOD;
         case WHITE_DRAGON -> WHITE_DRAGON;
         case BLACK_DRAGON -> BLACK_DRAGON;
      };
   }

   WingStyle(int skin, int skinEdge, int bone, int glow, int edge, int trail, float groundScale, float airScale, float trailWidth, int trailLife, boolean lightning, ParticleOptions drop) {
      this.skin = skin;
      this.skinEdge = skinEdge;
      this.bone = bone;
      this.glow = glow;
      this.edge = edge;
      this.trail = trail;
      this.groundScale = groundScale;
      this.airScale = airScale;
      this.trailWidth = trailWidth;
      this.trailLife = trailLife;
      this.lightning = lightning;
      this.drop = drop;
   }
}
