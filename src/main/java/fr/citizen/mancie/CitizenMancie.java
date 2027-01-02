package fr.citizen.mancie;

import com.mojang.logging.LogUtils;
import fr.citizen.mancie.network.ModNetwork;
import fr.citizen.mancie.spell.ModAttachments;
import fr.citizen.mancie.spell.Sorts;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod("citizenmancie")
public class CitizenMancie {
   public static final String MODID = "citizenmancie";
   public static final Logger LOGGER = LogUtils.getLogger();

   public CitizenMancie(IEventBus modBus) {
      ModAttachments.ATTACHMENTS.register(modBus);
      fr.citizen.mancie.spell.ModEntites.register(modBus);
      fr.citizen.mancie.spell.AuraMains.register(modBus);
      modBus.addListener(ModNetwork::register);
      Sorts.charger();
   }
}
