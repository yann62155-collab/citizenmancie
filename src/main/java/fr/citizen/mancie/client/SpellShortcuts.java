package fr.citizen.mancie.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.InputConstants.Type;
import fr.citizen.mancie.CitizenMancie;
import fr.citizen.mancie.network.CastSpellPayload;
import fr.citizen.mancie.spell.Spell;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Dix raccourcis de sorts, toutes mancies confondues. Le choix des sorts est gardé côté client. */
public final class SpellShortcuts {
   public static final int COUNT = 10;
   public static final KeyMapping[] KEYS = new KeyMapping[COUNT];
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("citizenmancie-raccourcis.json");
   private static final String[] SLOTS = new String[COUNT];

   static {
      for (int i = 0; i < COUNT; i++) {
         // Alt + 1 à 9, puis Alt + 0 pour le dixième : marche aussi sans pavé numérique.
         int key = i == 9 ? GLFW.GLFW_KEY_0 : GLFW.GLFW_KEY_1 + i;
         KEYS[i] = new KeyMapping(
            "key.citizenmancie.raccourci." + (i + 1),
            net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
            net.neoforged.neoforge.client.settings.KeyModifier.ALT,
            Type.KEYSYM,
            key,
            "key.categories.citizenmancie"
         );
      }

      load();
   }

   private SpellShortcuts() {
   }

   static void tick(Minecraft mc) {
      for (int i = 0; i < COUNT; i++) {
         boolean pressed = false;

         while (KEYS[i].consumeClick()) {
            pressed = true;
         }

         if (pressed && mc.screen == null) {
            cast(mc, i);
         }
      }
   }

   private static void cast(Minecraft mc, int slot) {
      Spell s = Spell.byId(SLOTS[slot]);
      if (s == null) {
         mc.player.displayClientMessage(
            Component.literal("Raccourci " + (slot + 1) + " vide : ouvre la roulette, vise un sort et appuie sur " + keyName(slot) + ".").withColor(0xC9A44C), true
         );
      } else if (!ClientSpellData.spells().contains(s.id())) {
         mc.player.displayClientMessage(Component.literal("Tu ne maîtrises pas " + s.displayName() + ".").withColor(0xAA3333), true);
      } else {
         PacketDistributor.sendToServer(new CastSpellPayload(s.id()));
      }
   }

   static String keyName(int slot) {
      return KEYS[slot].getTranslatedKeyMessage().getString();
   }

   /** Numéro du raccourci visé par une touche du clavier (raccourci lui-même, ou chiffres 1 à 0), sinon -1. */
   static int slotForKey(int keyCode, int scanCode) {
      for (int i = 0; i < COUNT; i++) {
         if (KEYS[i].matches(keyCode, scanCode)) {
            return i;
         }
      }

      if (keyCode == GLFW.GLFW_KEY_0) {
         return 9;
      }

      return keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9 ? keyCode - GLFW.GLFW_KEY_1 : -1;
   }

   static int slotForMouse(int button) {
      for (int i = 0; i < COUNT; i++) {
         if (KEYS[i].matchesMouse(button)) {
            return i;
         }
      }

      return -1;
   }

   static int slotOf(Spell s) {
      return Arrays.asList(SLOTS).indexOf(s.id());
   }

   /** Place le sort sur ce raccourci ; s'il y est déjà, le retire. Un sort n'occupe qu'un raccourci. */
   static void toggle(int slot, Spell s) {
      int current = slotOf(s);
      if (current >= 0) {
         SLOTS[current] = null;
      }

      if (current != slot) {
         SLOTS[slot] = s.id();
      }

      save();
   }

   private static void load() {
      if (Files.isRegularFile(FILE)) {
         try {
            String[] saved = GSON.fromJson(Files.readString(FILE), String[].class);
            if (saved != null) {
               System.arraycopy(saved, 0, SLOTS, 0, Math.min(saved.length, COUNT));
            }
         } catch (IOException | JsonParseException e) {
            CitizenMancie.LOGGER.warn("[Citizen Mancie] Raccourcis illisibles : {}", e.toString());
         }
      }
   }

   private static void save() {
      try {
         Files.writeString(FILE, GSON.toJson(SLOTS));
      } catch (IOException e) {
         CitizenMancie.LOGGER.warn("[Citizen Mancie] Raccourcis non sauvegardés : {}", e.toString());
      }
   }
}
