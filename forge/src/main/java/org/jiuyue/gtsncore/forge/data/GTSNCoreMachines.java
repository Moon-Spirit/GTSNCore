package org.jiuyue.gtsncore.forge.data;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.common.block.StoneBlockType;
import com.gregtechceu.gtceu.common.block.StoneTypes;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.block.LargeSteamCircuitAssemblerBlock;
import org.jiuyue.gtsncore.forge.item.LargeSteamCircuitAssemblerItem;
import org.jiuyue.gtsncore.forge.item.StructureWriteBehavior;
import org.jiuyue.gtsncore.forge.item.SuperTerminalBehavior;
import org.jiuyue.gtsncore.forge.machine.ConverterMachine;
import org.jiuyue.gtsncore.forge.machine.LargeSteamCircuitAssemblerMachine;

import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock;

import static com.gregtechceu.gtceu.api.pattern.Predicates.*;
import static com.gregtechceu.gtceu.common.data.GTBlocks.*;
import static com.gregtechceu.gtceu.common.data.machines.GTMachineUtils.*;

public class GTSNCoreMachines {
    public static final GTRegistrate REGISTRATE = GTRegistrate.create(GTSNCore.MOD_ID);

    public static MultiblockMachineDefinition LARGE_STEAM_CIRCUIT_ASSEMBLER;

    public static ItemEntry<ComponentItem> DEBUG_STRUCTURE_WRITER;
    public static ItemEntry<ComponentItem> SUPER_TERMINAL;

    public static MachineDefinition CONVERTER;

    public static void init() {
        GTSNCoreRecipeTypes.init();

        DEBUG_STRUCTURE_WRITER = REGISTRATE
                .item("debug_structure_writer", ComponentItem::create)
                .onRegister(GTItems.attach(StructureWriteBehavior.INSTANCE))
                .register();

        SUPER_TERMINAL = REGISTRATE
                .item("super_terminal", ComponentItem::create)
                .onRegister(GTItems.attach(SuperTerminalBehavior.INSTANCE))
                .register();

        GTRegistries.MACHINES.unfreeze();

        CONVERTER = REGISTRATE
                .machine("converter",
                        (holder) -> new ConverterMachine(holder, GTValues.ULV,
                                defaultTankSizeFunction))
                .editableUI(SimpleTieredMachine.EDITABLE_UI_CREATOR.apply(new ResourceLocation(GTSNCore.MOD_ID + ":converter"),
                        GTSNCoreRecipeTypes.CONVERTER_RECIPES))
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GTSNCoreRecipeTypes.CONVERTER_RECIPES)
                .register();

        LARGE_STEAM_CIRCUIT_ASSEMBLER = REGISTRATE
                .multiblock("large_steam_circuit_assembler", LargeSteamCircuitAssemblerMachine::new,
                        (properties, definition) -> new LargeSteamCircuitAssemblerBlock(properties, definition),
                        LargeSteamCircuitAssemblerItem::new, MetaMachineBlockEntity::new)
                .rotationState(RotationState.NON_Y_AXIS)
                .appearanceBlock(CASING_BRONZE_BRICKS)
                .recipeType(GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES)
                .recipeModifier(LargeSteamCircuitAssemblerMachine::recipeModifier, true)
                .addOutputLimit(ItemRecipeCapability.CAP, 1)
                .pattern(definition -> FactoryBlockPattern.start(RelativeDirection.UP, RelativeDirection.RIGHT, RelativeDirection.BACK)
                        .aisle("XBBK", "XDDL", "ATTB", "XDDL", "XBBK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK")
                        .aisle("XCFK", "XEHL", "XGJO", "XEHL", "XCFK").setRepeatable(1, 9)
                        .where('A', controller(blocks(definition.getBlock())))
                        .where('K', air())
                        .where('B', Predicates.frames(GTMaterials.Steel))
                        .where('C', blocks(CASING_BRONZE_GEARBOX.get()))
                        .where('D', blocks(TinkerSmeltery.searedGlass.get()))
                        .where('E', blocks(Blocks.GLASS))
                        .where('T', blocks(TinkerSmeltery.searedTank.get(SearedTankBlock.TankType.FUEL_TANK)))
                        .where('G', blocks(BRONZE_HULL.get()))
                        .where('F', blocks(CASING_BRONZE_PIPE.get()))
                        .where('H', blocks(Blocks.REDSTONE_LAMP))
                        .where('J', blocks(ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Bronze)))
                        .where('L', blocks(Blocks.CUT_COPPER_SLAB))
                        .where('O', blocks(BRONZE_BRICKS_HULL.get()))
                        .where('X', blocks(GTBlocks.STONE_BLOCKS.get(StoneBlockType.TILED, StoneTypes.MARBLE).get()).setMinGlobalLimited(36)
                                .or(abilities(PartAbility.STEAM_IMPORT_ITEMS).setMinGlobalLimited(1).setPreviewCount(1))
                                .or(abilities(PartAbility.STEAM_EXPORT_ITEMS).setMinGlobalLimited(1).setPreviewCount(1))
                                .or(abilities(PartAbility.STEAM).setExactLimit(1)))
                        .build())
                .workableCasingModel(
                        GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                        GTCEu.id("block/multiblock/steam_grinder"))
                .langValue("Large Steam Circuit Assembler")
                .register();
        GTRegistries.MACHINES.freeze();
    }
}