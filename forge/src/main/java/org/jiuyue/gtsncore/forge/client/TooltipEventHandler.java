package org.jiuyue.gtsncore.forge.client;

import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.data.GTSNCoreMachines;

import java.util.Iterator;

@Mod.EventBusSubscriber(modid = GTSNCore.MOD_ID, value = Dist.CLIENT)
public class TooltipEventHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() == GTSNCoreMachines.LARGE_STEAM_CIRCUIT_ASSEMBLER.getItem()) {
            Iterator<Component> iterator = event.getToolTip().iterator();
            while (iterator.hasNext()) {
                Component component = iterator.next();
                String text = component.getString();
                if (text.equals("GTSN Core") || text.equals("GTSNCore")) {
                    iterator.remove();
                }
            }
        }
    }
}
