package org.jiuyue.gtsncore.forge.item;

import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.item.MetaMachineItem;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LargeSteamCircuitAssemblerItem extends MetaMachineItem {

    public LargeSteamCircuitAssemblerItem(IMachineBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.clear();
        tooltip.add(Component.translatable(getDescriptionId(stack)));
        tooltip.add(Component.translatable("gtsncore.machine.large_steam_circuit_assembler.tooltip"));
        tooltip.add(Component.translatable("gtsncore.machine.large_steam_circuit_assembler.tooltip_2"));
        tooltip.add(org.jiuyue.gtsncore.forge.machine.LargeSteamCircuitAssemblerMachine.getAnimatedRainbowComponent("由GregTech Star Navigation添加"));
    }
}
