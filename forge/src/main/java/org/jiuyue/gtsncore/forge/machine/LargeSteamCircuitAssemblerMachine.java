package org.jiuyue.gtsncore.forge.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.List;

public class LargeSteamCircuitAssemblerMachine extends SteamParallelMultiblockMachine {

    private static final int STEAM_PER_RECIPE = 4000;
    private static final int WATER_PER_TICK = 50;
    private static final int LAVA_PER_TICK = 50;
    private static final int FLUID_INTERVAL = 40;
    private static final double BASE_DURATION_MULTIPLIER = 1.5;
    private static final double MIN_DURATION_MULTIPLIER = 0.2;
    private static final int MAX_EXTRA_DEPTH = 8;

    private int fluidTickCounter = 0;
    private LongSet lampBlocks = new LongOpenHashSet();
    private int extensionCount = 0;

    public LargeSteamCircuitAssemblerMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        lampBlocks.clear();
        var matchContext = getMultiblockState().getMatchContext();
        var predicates = matchContext.getOrDefault("predicates", new java.util.HashMap<BlockPos, com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate>());
        if (predicates != null) {
            for (var entry : predicates.entrySet()) {
                BlockPos pos = entry.getKey();
                BlockState state = getLevel().getBlockState(pos);
                if (state.is(Blocks.REDSTONE_LAMP)) {
                    lampBlocks.add(pos.asLong());
                }
            }
        }
        var pattern = getPattern();
        if (pattern != null) {
            int[] repetitions = pattern.getFormedRepetitionCount();
            if (repetitions != null && repetitions.length > 0) {
                int lastRepetition = repetitions[repetitions.length - 1];
                this.extensionCount = Math.max(0, lastRepetition - 1);
            }
        }
    }

    @Override
    public void onStructureInvalid() {
        updateLampBlocks(false);
        lampBlocks.clear();
        super.onStructureInvalid();
    }

    @Override
    public void notifyStatusChanged(RecipeLogic.Status oldStatus, RecipeLogic.Status newStatus) {
        super.notifyStatusChanged(oldStatus, newStatus);
        if (newStatus == RecipeLogic.Status.WORKING || oldStatus == RecipeLogic.Status.WORKING) {
            updateLampBlocks(newStatus == RecipeLogic.Status.WORKING);
        }
    }

    private void updateLampBlocks(boolean active) {
        if (lampBlocks == null || lampBlocks.isEmpty()) return;
        for (long posLong : lampBlocks) {
            BlockPos pos = BlockPos.of(posLong);
            BlockState state = getLevel().getBlockState(pos);
            if (state.is(Blocks.REDSTONE_LAMP) && state.hasProperty(RedstoneLampBlock.LIT)) {
                boolean currentLit = state.getValue(RedstoneLampBlock.LIT);
                if (currentLit != active) {
                    BlockState newState = state.setValue(RedstoneLampBlock.LIT, active);
                    getLevel().setBlock(pos, newState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    @Override
    public boolean onWorking() {
        boolean result = super.onWorking();
        if (result && isActive()) {
            fluidTickCounter++;
            if (fluidTickCounter >= FLUID_INTERVAL) {
                fluidTickCounter = 0;
                consumeExtraFluids();
            }
        }
        return result;
    }

    private void consumeExtraFluids() {
        boolean hasWater = false;
        boolean hasLava = false;

        for (var part : getParts()) {
            if (!PartAbility.STEAM.isApplicable(part.self().getDefinition().getBlock())) continue;
            var handlers = part.getRecipeHandlers();
            for (var hl : handlers) {
                for (var fluidHandler : hl.getCapability(FluidRecipeCapability.CAP)) {
                    if (fluidHandler instanceof com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank tank) {
                        for (int i = 0; i < tank.getTanks(); i++) {
                            FluidStack fluid = tank.getFluidInTank(i);
                            if (fluid.getFluid() == Fluids.WATER && fluid.getAmount() >= WATER_PER_TICK) {
                                hasWater = true;
                            }
                            if (fluid.getFluid() == Fluids.LAVA && fluid.getAmount() >= LAVA_PER_TICK) {
                                hasLava = true;
                            }
                        }
                    }
                }
            }
        }

        if (!hasWater || !hasLava) {
            recipeLogic.setWaiting(hasWater ?
                    Component.translatable("gtsncore.multiblock.large_steam_circuit_assembler.no_lava") :
                    Component.translatable("gtsncore.multiblock.large_steam_circuit_assembler.no_water"));
            recipeLogic.setStatus(com.gregtechceu.gtceu.api.machine.trait.RecipeLogic.Status.WAITING);
            return;
        }

        for (var part : getParts()) {
            if (!PartAbility.STEAM.isApplicable(part.self().getDefinition().getBlock())) continue;
            var handlers = part.getRecipeHandlers();
            for (var hl : handlers) {
                for (var fluidHandler : hl.getCapability(FluidRecipeCapability.CAP)) {
                    if (fluidHandler instanceof com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank tank) {
                        for (int i = 0; i < tank.getTanks(); i++) {
                            FluidStack fluid = tank.getFluidInTank(i);
                            if (fluid.getFluid() == Fluids.WATER && fluid.getAmount() >= WATER_PER_TICK) {
                                tank.drain(new FluidStack(Fluids.WATER, WATER_PER_TICK), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                            }
                            if (fluid.getFluid() == Fluids.LAVA && fluid.getAmount() >= LAVA_PER_TICK) {
                                tank.drain(new FluidStack(Fluids.LAVA, LAVA_PER_TICK), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public double getConversionRate() {
        return STEAM_PER_RECIPE / 32.0;
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable(
                    "gtsncore.multiblock.large_steam_circuit_assembler.subtitle")
                    .setStyle(Style.EMPTY
                            .withColor(ChatFormatting.GOLD)
                            .withItalic(true)));
            if (extensionCount > 0) {
                double durationMultiplier = BASE_DURATION_MULTIPLIER -
                        (extensionCount * (BASE_DURATION_MULTIPLIER - MIN_DURATION_MULTIPLIER) / MAX_EXTRA_DEPTH);
                textList.add(Component.translatable("gtsncore.multiblock.large_steam_circuit_assembler.extension",
                        extensionCount, String.format("%.2f", durationMultiplier)));
            }
        }
    }

    @Override
    public void onAddFancyInformationTooltip(List<Component> tooltips) {
        super.onAddFancyInformationTooltip(tooltips);
        tooltips.add(Component.translatable("gtsncore.machine.large_steam_circuit_assembler.tooltip_2"));
        tooltips.add(getRainbowComponent("由GregTech Star Navigation添加", 2.0f));
    }

    private static Component getRainbowComponent(String text, float speed) {
        MutableComponent result = Component.literal("");
        long time = System.currentTimeMillis();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            float hue = ((time * speed / 1000.0f) + (i / (float) len)) % 1.0f;
            int rgb = Color.HSBtoRGB(hue, 1.0f, 1.0f);
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            int color = (r << 16) | (g << 8) | b;
            result.append(Component.literal(String.valueOf(text.charAt(i)))
                    .setStyle(Style.EMPTY.withColor(color)));
        }
        return result;
    }

    public static Component getStaticRainbowComponent(String text) {
        MutableComponent result = Component.literal("");
        long time = System.currentTimeMillis();
        float speed = 5.0f;
        String[] colorCodes = new String[] {
                "§c", // 红
                "§6", // 橙
                "§e", // 黄
                "§a", // 绿
                "§b", // 蓝/青
                "§9", // 靛
                "§d"  // 紫
        };
        int len = text.length();
        int offset = (int) ((time * speed / 1000.0f) * colorCodes.length) % colorCodes.length;
        if (offset < 0) offset += colorCodes.length;
        for (int i = 0; i < len; i++) {
            String code = colorCodes[Math.abs((offset + i) % colorCodes.length)];
            result.append(Component.literal(code + text.charAt(i)));
        }
        return result;
    }

    public static Component getAnimatedRainbowComponent(String text) {
        MutableComponent result = Component.literal("");
        long time = System.currentTimeMillis();
        float speed = 8.0f;
        String[] colorCodes = new String[] {
                "§c", // 红
                "§6", // 橙
                "§e", // 黄
                "§a", // 绿
                "§b", // 蓝/青
                "§9", // 靛
                "§d"  // 紫
        };
        int len = text.length();
        int totalColors = colorCodes.length;
        float position = (time * speed / 1000.0f) % totalColors;
        int offset = (int) position;
        for (int i = 0; i < len; i++) {
            int colorIndex = Math.abs((offset + i) % totalColors);
            String code = colorCodes[colorIndex];
            result.append(Component.literal(code + text.charAt(i)));
        }
        return result;
    }

    public static ModifierFunction recipeModifier(@NotNull MetaMachine machine, @NotNull GTRecipe recipe) {
        if (!(machine instanceof LargeSteamCircuitAssemblerMachine steamMachine)) {
            return RecipeModifier.nullWrongType(LargeSteamCircuitAssemblerMachine.class, machine);
        }
        if (RecipeHelper.getRecipeEUtTier(recipe) > GTValues.ULV) return ModifierFunction.NULL;

        long eut = recipe.getInputEUt().getTotalEU();
        int parallelAmount = com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic.getParallelAmount(machine, recipe, steamMachine.getMaxParallels());
        double eutMultiplier = (eut * 0.8888 * parallelAmount <= 32) ? (0.8888 * parallelAmount) : (32.0 / eut);

        // Calculate duration multiplier based on extension count
        // Base: 1.5, Max extension: 0.2, 8 extension steps
        // Each extension reduces duration multiplier by (1.5 - 0.2) / 8 = 0.1625
        double durationMultiplier = BASE_DURATION_MULTIPLIER -
                (steamMachine.extensionCount * (BASE_DURATION_MULTIPLIER - MIN_DURATION_MULTIPLIER) / MAX_EXTRA_DEPTH);
        durationMultiplier = Math.max(MIN_DURATION_MULTIPLIER, durationMultiplier);

        return ModifierFunction.builder()
                .inputModifier(ContentModifier.multiplier(parallelAmount))
                .outputModifier(ContentModifier.multiplier(parallelAmount))
                .durationMultiplier(durationMultiplier)
                .eutMultiplier(eutMultiplier)
                .parallels(parallelAmount)
                .build();
    }
}
