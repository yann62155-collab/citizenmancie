package fr.citizen.competences;

import com.mojang.logging.LogUtils;
import fr.citizen.competences.network.Net;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(CitizenCompetences.MODID)
public class CitizenCompetences {
    public static final String MODID = "citizencompetences";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CitizenCompetences(IEventBus modBus) {
        ModItems.ITEMS.register(modBus);
        modBus.addListener(Net::register);
        LOGGER.info("[Citizen Compétences] Vie, Force, Mana, Endurance, Vitesse et Chance chargées.");
    }
}
