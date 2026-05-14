package org.jiuyue.gtsncore.forge.block;

import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LargeSteamCircuitAssemblerBlock extends MetaMachineBlock {

    public LargeSteamCircuitAssemblerBlock(Properties properties, MachineDefinition definition) {
        super(properties, definition);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.clear();
        tooltip.add(Component.translatable(getDescriptionId()));
        tooltip.add(Component.translatable("gtsncore.machine.large_steam_circuit_assembler.tooltip"));
        tooltip.add(Component.translatable("gtsncore.machine.large_steam_circuit_assembler.tooltip_2"));
        tooltip.add(org.jiuyue.gtsncore.forge.machine.LargeSteamCircuitAssemblerMachine.getAnimatedRainbowComponent("由GregTech Star Navigation添加"));
    }
}
