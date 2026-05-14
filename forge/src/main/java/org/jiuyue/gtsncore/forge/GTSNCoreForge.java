package org.jiuyue.gtsncore.forge;

import dev.architectury.platform.forge.EventBuses;
import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.data.GTSNCoreMachines;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GTSNCore.MOD_ID)
public class GTSNCoreForge {
    @SuppressWarnings("removal")
    public GTSNCoreForge() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        EventBuses.registerModEventBus(GTSNCore.MOD_ID, bus);
        GTSNCore.init();
        GTSNCoreMachines.REGISTRATE.registerRegistrate();
    }
}