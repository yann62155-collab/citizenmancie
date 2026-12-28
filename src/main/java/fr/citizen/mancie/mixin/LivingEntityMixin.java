package fr.citizen.mancie.mixin;

import fr.citizen.mancie.spell.BloodWings;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sans élytre sur le torse, le jeu coupe le vol plané à chaque tick ; les ailes de sang l'en empêchent. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
   private void citizenmancie$bloodWings(CallbackInfo ci) {
      if (BloodWings.keepsGliding((LivingEntity)(Object)this)) {
         ci.cancel();
      }
   }
}
