package fr.citizen.mancie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Garde les déplacements actifs pendant que la roulette est ouverte. */
final class WheelMovement {
   private WheelMovement() {
   }

   static void apply(LocalPlayer player, Input input) {
      Options o = Minecraft.getInstance().options;
      input.up = KeyState.isHeld(o.keyUp);
      input.down = KeyState.isHeld(o.keyDown);
      input.left = KeyState.isHeld(o.keyLeft);
      input.right = KeyState.isHeld(o.keyRight);
      input.jumping = KeyState.isHeld(o.keyJump);
      input.shiftKeyDown = KeyState.isHeld(o.keyShift);
      input.forwardImpulse = impulse(input.up, input.down);
      input.leftImpulse = impulse(input.left, input.right);
      if (player.isMovingSlowly()) {
         float factor = (float)player.getAttributeValue(Attributes.SNEAKING_SPEED);
         input.forwardImpulse *= factor;
         input.leftImpulse *= factor;
      }
   }

   private static float impulse(boolean positive, boolean negative) {
      return positive == negative ? 0.0F : (positive ? 1.0F : -1.0F);
   }
}
