package fr.citizen.mancie.spell;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Runes de Citizen Runes gravées sur l'équipement des morts (héros et horde) : toutes celles que la pièce accepte.
 * Citizen Runes n'applique les runes d'arme et les ripostes d'armure qu'aux joueurs : ici, les mêmes effets, avec les
 * mêmes valeurs, pour nos morts. La rune de Vie marche toute seule (Citizen Runes l'ajoute à toute armure portée).
 */
@EventBusSubscriber(modid = "citizenmancie")
public final class Runes {
   private static final String CLE = "CitizenRunes";
   private static final String[] ARMURE = {"flamme", "givre", "foudre", "vie"};
   private static final String[] ARME = {"flamme", "givre", "foudre", "nuit", "divine", "infernale"};

   private Runes() {
   }

   private static boolean present() {
      return ModList.get().isLoaded("citizenrunes");
   }

   public static ItemStack armure(ItemStack s) {
      return graver(s, ARMURE);
   }

   public static ItemStack arme(ItemStack s) {
      return graver(s, ARME);
   }

   private static ItemStack graver(ItemStack s, String[] runes) {
      if (!present() || s.isEmpty()) {
         return s;
      }

      CustomData existant = s.get(DataComponents.CUSTOM_DATA);
      CompoundTag racine = existant == null ? new CompoundTag() : existant.copyTag();
      CompoundTag r = racine.getCompound(CLE);
      for (String rune : runes) {
         r.putBoolean(rune, true);
      }

      racine.put(CLE, r);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(racine));
      s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      return s;
   }

   private static boolean a(ItemStack s, String rune) {
      CustomData d = s.get(DataComponents.CUSTOM_DATA);
      return d != null && d.copyTag().getCompound(CLE).getBoolean(rune);
   }

   @SubscribeEvent
   public static void onCoup(LivingIncomingDamageEvent event) {
      if (!present()) {
         return;
      }

      LivingEntity cible = event.getEntity();
      // Arme gravée d'un mort qui frappe (Citizen Runes ne le fait que pour les joueurs).
      if (event.getSource().getEntity() instanceof Mort mort && mort != cible && Serviteurs.estServiteur(mort)) {
         ItemStack arme = mort.getMainHandItem();
         if (a(arme, "flamme")) {
            event.setAmount(event.getAmount() + 1.0F);
            cible.igniteForSeconds(4.0F);
         }

         if (a(arme, "givre")) {
            cible.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
         }

         if (a(arme, "foudre")) {
            event.setAmount(event.getAmount() + 2.0F);
            cible.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
         }

         if (a(arme, "nuit") && mort.getRandom().nextFloat() < 0.25F && mort.level() instanceof ServerLevel lvl) {
            event.setAmount(event.getAmount() + 4.0F);
            cible.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            lvl.sendParticles(ParticleTypes.WITCH, cible.getX(), cible.getY() + cible.getBbHeight() / 2.0F, cible.getZ(), 25, 0.3, 0.5, 0.3, 0.05);
            lvl.playSound(null, cible.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.8F, 1.2F);
         }

         if (a(arme, "infernale")) {
            event.setAmount(event.getAmount() * 4.0F);
         }

         if (a(arme, "divine")) {
            mort.heal(cible.getMaxHealth() * 0.01F);
         }
      }

      // Armure gravée d'un mort frappé : riposte contre l'attaquant.
      if (cible instanceof Mort mort && Serviteurs.estServiteur(mort) && event.getSource().getEntity() instanceof LivingEntity attaquant && attaquant != mort) {
         boolean flamme = false;
         boolean givre = false;
         boolean foudre = false;
         for (ItemStack piece : mort.getArmorSlots()) {
            flamme |= a(piece, "flamme");
            givre |= a(piece, "givre");
            foudre |= a(piece, "foudre");
         }

         if (flamme) {
            attaquant.igniteForSeconds(3.0F);
         }

         if (givre) {
            attaquant.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
         }

         if (foudre) {
            attaquant.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
         }
      }
   }
}
