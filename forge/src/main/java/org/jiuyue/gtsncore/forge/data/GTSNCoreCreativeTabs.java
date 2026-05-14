package org.jiuyue.gtsncore.forge.data;

import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.common.data.GTCreativeModeTabs;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import com.tterrag.registrate.util.entry.RegistryEntry;

import org.jiuyue.gtsncore.GTSNCore;

public class GTSNCoreCreativeTabs {

    public static final GTRegistrate REGISTRATE = GTSNCoreMachines.REGISTRATE;

    public static RegistryEntry<CreativeModeTab> GTSN_CORE_TAB;

    public static void init() {
        GTSN_CORE_TAB = REGISTRATE.defaultCreativeTab("gtsn_core",
                builder -> builder.displayItems(new GTCreativeModeTabs.RegistrateDisplayItemsGenerator("gtsn_core", REGISTRATE))
                        .icon(() -> new ItemStack(Blocks.COMMAND_BLOCK))
                        .title(REGISTRATE.addLang("itemGroup", ResourceLocation.fromNamespaceAndPath(GTSNCore.MOD_ID, "gtsn_core"), "GTSN Core"))
                        .build())
                .register();
    }
}
