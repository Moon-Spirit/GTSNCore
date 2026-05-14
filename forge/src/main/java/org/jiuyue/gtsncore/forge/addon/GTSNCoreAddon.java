package org.jiuyue.gtsncore.forge.addon;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.data.GTSNCoreCreativeTabs;
import org.jiuyue.gtsncore.forge.data.GTSNCoreMachines;

@GTAddon
public class GTSNCoreAddon implements IGTAddon {

    public static final Logger LOGGER = LogManager.getLogger();

    @Override
    public GTRegistrate getRegistrate() {
        return GTSNCoreMachines.REGISTRATE;
    }

    @Override
    public void initializeAddon() {
        LOGGER.info("GTSNCore Addon initializing...");
        GTSNCoreCreativeTabs.init();
        GTSNCoreMachines.REGISTRATE.creativeModeTab(GTSNCoreCreativeTabs.GTSN_CORE_TAB);
        GTSNCoreMachines.init();
        LOGGER.info("GTSNCore Addon initialized successfully");
    }

    @Override
    public String addonModId() {
        return GTSNCore.MOD_ID;
    }

    @Override
    public boolean requiresHighTier() {
        return false;
    }
}
