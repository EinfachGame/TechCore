package de.einfachgame.techcore;

import de.einfachgame.techcore.registry.ModBlockEntities;
import de.einfachgame.techcore.registry.ModBlocks;
import de.einfachgame.techcore.registry.ModElectronics;
import de.einfachgame.techcore.registry.ModLogistics;
import de.einfachgame.techcore.registry.ModFactory;
import de.einfachgame.techcore.registry.ModControl;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.registry.ModCables;
import de.einfachgame.techcore.registry.ModCars;
import de.einfachgame.techcore.registry.ModConstruct;
import de.einfachgame.techcore.registry.ModDeco;
import de.einfachgame.techcore.registry.ModEconomy;
import de.einfachgame.techcore.registry.ModIndustry;
import de.einfachgame.techcore.registry.ModSteam;
import de.einfachgame.techcore.registry.ModComputers;
import de.einfachgame.techcore.registry.ModPhones;
import de.einfachgame.techcore.registry.ModPipes;
import de.einfachgame.techcore.registry.ModGuide;
import de.einfachgame.techcore.registry.ModItemGroups;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.registry.ModMechanics;
import de.einfachgame.techcore.registry.ModMovers;
import de.einfachgame.techcore.registry.ModRails;
import de.einfachgame.techcore.registry.ModScreenHandlers;
import de.einfachgame.techcore.registry.ModTransport;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TechCore implements ModInitializer {

    public static final String MOD_ID = "techcore";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.init();
        ModBlockEntities.init();
        ModScreenHandlers.init();
        ModItemGroups.init();
        ModExtras.init();
        ModTransport.init();
        ModMechanics.init();
        ModRails.init();
        ModMovers.init();
        ModLifts.init();
        ModMachines.init();
        ModGuide.init();
        ModCables.init();
        ModPipes.init();
        ModPhones.init();
        ModComputers.init();
        ModCars.init();
        ModSteam.init();
        ModIndustry.init();
        ModDeco.init();
        ModConstruct.init();
        ModEconomy.init();
        ModElectronics.init();
        ModLogistics.init();
        ModFactory.init();
        ModControl.init();
        de.einfachgame.techcore.registry.ModRopeways.init();
        de.einfachgame.techcore.registry.ModWinter.init();
        de.einfachgame.techcore.registry.ModTrains.init();
        de.einfachgame.techcore.registry.ModSecurity.init();
        de.einfachgame.techcore.registry.ModOil.init();
        de.einfachgame.techcore.registry.ModReactor.init();
        LOGGER.info("TechCore wurde geladen.");
    }
}
