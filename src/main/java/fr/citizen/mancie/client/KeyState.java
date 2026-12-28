package fr.citizen.mancie.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** État physique des touches : KeyMapping.isDown() renvoie toujours false quand un écran est ouvert. */
final class KeyState {
   private KeyState() {
   }

   /** Une touche définie par scancode ne peut pas être interrogée, seulement suivie par événements. */
   static boolean canPoll(KeyMapping mapping) {
      return !mapping.isUnbound() && mapping.getKey().getType() != Type.SCANCODE;
   }

   static boolean isHeld(KeyMapping mapping) {
      if (!canPoll(mapping)) {
         return false;
      }

      Key key = mapping.getKey();
      long window = Minecraft.getInstance().getWindow().getWindow();
      return key.getType() == Type.MOUSE
         ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
         : InputConstants.isKeyDown(window, key.getValue());
   }
}
