package org.jiuyue.gtsncore.fabric;

import org.jiuyue.gtsncore.GTSNCore;
import net.fabricmc.api.ModInitializer;

public class GTSNCoreFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GTSNCore.init();
    }
}