package fr.citizen.mancie.spell;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntites {
   public static final DeferredRegister<EntityType<?>> ENTITES = DeferredRegister.create(Registries.ENTITY_TYPE, "citizenmancie");
   public static final DeferredHolder<EntityType<?>, EntityType<Mort>> MORT = ENTITES.register(
      "mort", () -> EntityType.Builder.<Mort>of(Mort::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("citizenmancie:mort")
   );

   private ModEntites() {
   }

   public static void register(IEventBus modBus) {
      ENTITES.register(modBus);
      modBus.addListener(ModEntites::attributs);
   }

   private static void attributs(EntityAttributeCreationEvent event) {
      event.put(MORT.get(), Mort.attributs().build());
   }
}
