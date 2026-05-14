package org.jiuyue.gtsncore.forge.item;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.ToggleButtonWidget;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.api.item.component.IItemUIFactory;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockState;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.error.PatternError;
import com.gregtechceu.gtceu.api.pattern.error.PatternStringError;
import com.gregtechceu.gtceu.api.pattern.error.SinglePredicateError;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jiuyue.gtsncore.forge.addon.GTSNCoreAddon;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class SuperTerminalBehavior implements IItemUIFactory {

    public static final SuperTerminalBehavior INSTANCE = new SuperTerminalBehavior();

    private static final String KEY_HATCHES = "TerminalHatches";
    private static final String KEY_CYCLE_COUNT = "TerminalCycleCount";

    private static final ExecutorService ASYNC_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "GTSN-SuperTerminal-Async");
        t.setDaemon(true);
        return t;
    });

    @Override
    public ModularUI createUI(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        ItemStack stack = holder.getHeld();
        CompoundTag tag = stack.getOrCreateTag();

        boolean initialHatches = !tag.contains(KEY_HATCHES) || tag.getBoolean(KEY_HATCHES);
        int initialCycle = tag.contains(KEY_CYCLE_COUNT) ? tag.getInt(KEY_CYCLE_COUNT) : 1;

        boolean[] hatches = { initialHatches };
        int[] cycleCount = { initialCycle };

        return new ModularUI(176, 166, holder, player)
                .background(GuiTextures.BACKGROUND)
                .widget(new ImageWidget(0, 0, 176, 16, GuiTextures.TITLE_BAR_BACKGROUND))
                .widget(new LabelWidget(8, 3,
                        Component.translatable("item.gtsncore.super_terminal.name").getString()))
                .widget(new ImageWidget(6, 22, 164, 40,
                        new ResourceBorderTexture("gtceu:textures/gui/base/display.png", 164, 40, 4, 4)))
                .widget(new LabelWidget(12, 26,
                        Component.translatable("item.gtsncore.super_terminal.hatches").getString()))
                .widget(new ToggleButtonWidget(14, 40, 14, 14, GuiTextures.VANILLA_BUTTON,
                        () -> hatches[0],
                        pressed -> {
                            hatches[0] = pressed;
                            tag.putBoolean(KEY_HATCHES, pressed);
                            holder.markAsDirty();
                        }))
                .widget(new LabelWidget(32, 42, () -> hatches[0]
                        ? Component.translatable("item.gtsncore.super_terminal.yes").getString()
                        : Component.translatable("item.gtsncore.super_terminal.no").getString()))
                .widget(new ImageWidget(6, 68, 164, 40,
                        new ResourceBorderTexture("gtceu:textures/gui/base/display.png", 164, 40, 4, 4)))
                .widget(new LabelWidget(12, 72,
                        Component.translatable("item.gtsncore.super_terminal.cycle_count").getString()))
                .widget(new ButtonWidget(14, 88, 14, 14,
                        new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture("-")),
                        cd -> {
                            if (cycleCount[0] > 1) {
                                cycleCount[0]--;
                                tag.putInt(KEY_CYCLE_COUNT, cycleCount[0]);
                                holder.markAsDirty();
                            }
                        }))
                .widget(new LabelWidget(34, 90, () -> String.valueOf(cycleCount[0])))
                .widget(new ButtonWidget(52, 88, 14, 14,
                        new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture("+")),
                        cd -> {
                            cycleCount[0]++;
                            tag.putInt(KEY_CYCLE_COUNT, cycleCount[0]);
                            holder.markAsDirty();
                        }))
                .widget(new LabelWidget(8, 114,
                        Component.translatable("item.gtsncore.super_terminal.hint_build").getString()))
                .widget(new LabelWidget(8, 126,
                        Component.translatable("item.gtsncore.super_terminal.hint_detect").getString()))
                .widget(new LabelWidget(8, 138,
                        Component.translatable("item.gtsncore.super_terminal.hint_gui").getString()));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof IMachineBlockEntity holder)) {
            return InteractionResult.PASS;
        }
        if (!(holder.getMetaMachine() instanceof MultiblockControllerMachine controller)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            if (controller.isFormed()) {
                if (!level.isClientSide && player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.already_formed"));
                }
                return InteractionResult.PASS;
            }

            if (!level.isClientSide) {
                var stack = context.getItemInHand();
                var tag = stack.getOrCreateTag();
                boolean includeHatches = !tag.contains(KEY_HATCHES) || tag.getBoolean(KEY_HATCHES);
                int cycleCount = tag.contains(KEY_CYCLE_COUNT) ? tag.getInt(KEY_CYCLE_COUNT) : 1;
                doBuild(player, pos, controller, includeHatches, cycleCount);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            doDetect(player, pos, controller);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void doBuild(Player player, BlockPos controllerPos,
                         MultiblockControllerMachine controller,
                         boolean includeHatches, int cycleCount) {
        Level level = player.level();
        BlockPattern pattern = controller.getPattern();
        if (pattern == null) {
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.no_pattern"));
            }
            return;
        }

        int[][] originalReps = new int[pattern.aisleRepetitions.length][2];
        for (int i = 0; i < pattern.aisleRepetitions.length; i++) {
            originalReps[i][0] = pattern.aisleRepetitions[i][0];
            originalReps[i][1] = pattern.aisleRepetitions[i][1];
            if (pattern.aisleRepetitions[i][1] > pattern.aisleRepetitions[i][0]) {
                int capped = Math.min(cycleCount, pattern.aisleRepetitions[i][1]);
                pattern.aisleRepetitions[i][0] = Math.max(capped, originalReps[i][0]);
            }
        }

        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.build_start"));
        }

        if (!includeHatches) {
            Map<TraceabilityPredicate, List<List<SimplePredicate>>> saved = removeHatchPredicatesFromPattern(pattern);
            pattern.autoBuild(player, controller.getMultiblockState());
            restorePatternPredicates(saved);
        } else {
            pattern.autoBuild(player, controller.getMultiblockState());
            if (cycleCount > 1) {
                replacePartsInPattern(level, controllerPos, pattern, controller, player, true);
            }
        }

        for (int i = 0; i < pattern.aisleRepetitions.length; i++) {
            pattern.aisleRepetitions[i][0] = originalReps[i][0];
            pattern.aisleRepetitions[i][1] = originalReps[i][1];
        }

        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.build_success"));
        }
    }

    private void doDetect(Player player, BlockPos controllerPos,
                          MultiblockControllerMachine controller) {
        Level level = player.level();
        BlockPattern pattern = controller.getPattern();
        if (pattern == null) {
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.no_pattern"));
            }
            return;
        }

        if (controller.isFormed()) {
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.already_formed"));
            }
            return;
        }

        Direction frontFacing = controller.getFrontFacing();
        Direction upwardsFacing = controller.getUpwardsFacing();
        boolean allowsFlip = controller.self().allowFlip();

        AtomicInteger errorCount = new AtomicInteger(0);
        List<Component> errorMessages = new ArrayList<>();

        CompletableFuture.runAsync(() -> {
            try {
                Direction[] facings = controller.hasFrontFacing() ?
                        new Direction[] { frontFacing } :
                        new Direction[] { Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST };

                for (Direction facing : facings) {
                    MultiblockState worldState = new MultiblockState(level, controllerPos);
                    pattern.checkPatternAt(worldState, controllerPos, facing, upwardsFacing, false, false);
                    if (worldState.hasError()) {
                        addErrorMessages(player, worldState.error, false, errorMessages);
                        errorCount.incrementAndGet();
                    }
                    if (allowsFlip) {
                        worldState = new MultiblockState(level, controllerPos);
                        pattern.checkPatternAt(worldState, controllerPos, facing, upwardsFacing, true, false);
                        if (worldState.hasError()) {
                            addErrorMessages(player, worldState.error, true, errorMessages);
                            errorCount.incrementAndGet();
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }, ASYNC_EXECUTOR).thenRun(() -> {
            if (errorCount.get() == 0) {
                if (player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.detect_ok"));
                }
            } else {
                for (Component msg : errorMessages) {
                    player.sendSystemMessage(msg);
                }
                if (player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("item.gtsncore.super_terminal.detect_errors",
                            errorCount.get()));
                }
            }
        });
    }

    private void addErrorMessages(Player player, PatternError error, boolean flip,
                                   List<Component> messages) {
        if (error instanceof PatternStringError pe) {
            messages.add(Component.literal("Error: ").append(pe.getErrorInfo()));
            return;
        }
        var pos = error.getPos();
        var posComponent = Component.translatable("item.gtsncore.super_terminal.detect.pos",
                pos.getX(), pos.getY(), pos.getZ(),
                flip ? Component.translatable("item.gtsncore.super_terminal.detect.flip").withStyle(ChatFormatting.GREEN) :
                        Component.translatable("item.gtsncore.super_terminal.detect.normal").withStyle(ChatFormatting.YELLOW));

        if (error instanceof SinglePredicateError) {
            List<List<ItemStack>> candidates = error.getCandidates();
            var name = candidates.isEmpty() || candidates.get(0).isEmpty() ?
                    Component.literal("???") : candidates.get(0).get(0).getHoverName();
            messages.add(Component.translatable("item.gtsncore.super_terminal.detect.single", posComponent));
            messages.add(Component.literal("  -> ").append(name).append(" ").append(error.getErrorInfo()));
        } else {
            messages.add(Component.translatable("item.gtsncore.super_terminal.detect.multi", posComponent));
            for (List<ItemStack> candidate : error.getCandidates()) {
                if (!candidate.isEmpty()) {
                    messages.add(Component.literal("  - ").append(candidate.get(0).getHoverName()));
                }
            }
        }
    }

    private Map<TraceabilityPredicate, List<List<SimplePredicate>>> removeHatchPredicatesFromPattern(BlockPattern pattern) {
        Map<TraceabilityPredicate, List<List<SimplePredicate>>> saved = new HashMap<>();
        try {
            Field blockMatchesField = BlockPattern.class.getDeclaredField("blockMatches");
            Field fingerLenField = BlockPattern.class.getDeclaredField("fingerLength");
            Field thumbLenField = BlockPattern.class.getDeclaredField("thumbLength");
            Field palmLenField = BlockPattern.class.getDeclaredField("palmLength");
            blockMatchesField.setAccessible(true);
            fingerLenField.setAccessible(true);
            thumbLenField.setAccessible(true);
            palmLenField.setAccessible(true);

            TraceabilityPredicate[][][] blockMatches = (TraceabilityPredicate[][][]) blockMatchesField.get(pattern);
            int fingerLength = fingerLenField.getInt(pattern);
            int thumbLength = thumbLenField.getInt(pattern);
            int palmLength = palmLenField.getInt(pattern);

            for (int c = 0; c < fingerLength; c++) {
                for (int b = 0; b < thumbLength; b++) {
                    for (int a = 0; a < palmLength; a++) {
                        TraceabilityPredicate predicate = blockMatches[c][b][a];
                        if (predicate == null || saved.containsKey(predicate)) continue;

                        List<SimplePredicate> newCommon = new ArrayList<>();
                        List<SimplePredicate> newLimited = new ArrayList<>();
                        boolean hasHatch = false;

                        for (SimplePredicate sp : predicate.common) {
                            if (isHatchPredicate(sp)) {
                                hasHatch = true;
                            } else {
                                newCommon.add(sp);
                            }
                        }
                        for (SimplePredicate sp : predicate.limited) {
                            if (isHatchPredicate(sp)) {
                                hasHatch = true;
                            } else {
                                newLimited.add(sp);
                            }
                        }

                        if (hasHatch) {
                            saved.put(predicate, List.of(
                                    new ArrayList<>(predicate.common),
                                    new ArrayList<>(predicate.limited)
                            ));
                            predicate.common.clear();
                            predicate.common.addAll(newCommon);
                            predicate.limited.clear();
                            predicate.limited.addAll(newLimited);
                        }
                    }
                }
            }
            GTSNCoreAddon.LOGGER.info("SuperTerminal removed hatch predicates from {} predicate(s)", saved.size());
        } catch (Exception e) {
            GTSNCoreAddon.LOGGER.error("Failed to remove hatch predicates", e);
        }
        return saved;
    }

    private boolean isHatchPredicate(SimplePredicate sp) {
        List<ItemStack> candidates = sp.getCandidates();
        if (candidates.isEmpty()) return false;
        for (ItemStack candidate : candidates) {
            if (!(candidate.getItem() instanceof ComponentItem)) {
                return false;
            }
        }
        return true;
    }

    private void restorePatternPredicates(Map<TraceabilityPredicate, List<List<SimplePredicate>>> saved) {
        for (var entry : saved.entrySet()) {
            TraceabilityPredicate predicate = entry.getKey();
            List<List<SimplePredicate>> original = entry.getValue();
            predicate.common.clear();
            predicate.common.addAll(original.get(0));
            predicate.limited.clear();
            predicate.limited.addAll(original.get(1));
        }
    }

    private void replacePartsInPattern(Level level, BlockPos controllerPos,
                                      BlockPattern pattern, MultiblockControllerMachine controller,
                                      Player player, boolean keepFirstLayer) {
        try {
            Field fingerLenField = BlockPattern.class.getDeclaredField("fingerLength");
            Field thumbLenField = BlockPattern.class.getDeclaredField("thumbLength");
            Field palmLenField = BlockPattern.class.getDeclaredField("palmLength");
            Field centerOffsetField = BlockPattern.class.getDeclaredField("centerOffset");
            Field blockMatchesField = BlockPattern.class.getDeclaredField("blockMatches");
            Method setOffsetMethod = BlockPattern.class.getDeclaredMethod("setActualRelativeOffset",
                    int.class, int.class, int.class, Direction.class, Direction.class, boolean.class);

            fingerLenField.setAccessible(true);
            thumbLenField.setAccessible(true);
            palmLenField.setAccessible(true);
            centerOffsetField.setAccessible(true);
            blockMatchesField.setAccessible(true);
            setOffsetMethod.setAccessible(true);

            int fingerLength = fingerLenField.getInt(pattern);
            int thumbLength = thumbLenField.getInt(pattern);
            int palmLength = palmLenField.getInt(pattern);
            int[] centerOffset = (int[]) centerOffsetField.get(pattern);
            TraceabilityPredicate[][][] blockMatches = (TraceabilityPredicate[][][]) blockMatchesField.get(pattern);

            Direction facing = controller.getFrontFacing();
            Direction upwardsFacing = controller.getUpwardsFacing();
            boolean isFlipped = controller.isFlipped();

            int minZ = -centerOffset[4];
            int replacedCount = 0;
            int skippedFirstLayer = 0;
            int noReplacement = 0;

            for (int c = 0, z = minZ; c < fingerLength; c++) {
                for (int r = 0; r < pattern.aisleRepetitions[c][0]; r++) {
                    for (int b = 0, y = -centerOffset[1]; b < thumbLength; b++, y++) {
                        for (int a = 0, x = -centerOffset[0]; a < palmLength; a++, x++) {
                            BlockPos pos = ((BlockPos) setOffsetMethod.invoke(pattern,
                                    x, y, z, facing, upwardsFacing, isFlipped))
                                    .offset(controllerPos.getX(), controllerPos.getY(), controllerPos.getZ());

                            if (level.getBlockEntity(pos) instanceof IMachineBlockEntity machineHolder &&
                                    machineHolder.getMetaMachine() instanceof IMultiPart) {

                                if (keepFirstLayer && r == 0) {
                                    skippedFirstLayer++;
                                    continue;
                                }

                                BlockState replacement = findReplacementState(blockMatches, c, b, a, level, pos);
                                if (replacement != null) {
                                    level.removeBlock(pos, false);
                                    level.setBlock(pos, replacement, 3);
                                    replacedCount++;
                                } else {
                                    noReplacement++;
                                    GTSNCoreAddon.LOGGER.warn(
                                            "SuperTerminal: no replacement found for hatch at {} (c={},b={},a={})",
                                            pos, c, b, a);
                                }
                            }
                        }
                    }
                    z++;
                }
            }
            GTSNCoreAddon.LOGGER.info(
                    "SuperTerminal replaced {} hatch blocks, skipped {} first-layer, {} had no replacement",
                    replacedCount, skippedFirstLayer, noReplacement);
        } catch (Exception e) {
            GTSNCoreAddon.LOGGER.error("SuperTerminal replacePartsInPattern failed", e);
        }
    }

    private BlockState findReplacementState(TraceabilityPredicate[][][] blockMatches,
                                            int c, int b, int a,
                                            Level level, BlockPos pos) {
        BlockState fromPredicate = findStateFromPredicate(blockMatches, c, b, a);
        if (fromPredicate != null) return fromPredicate;

        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighbor);
            if (!neighborState.isAir() &&
                    !(level.getBlockEntity(neighbor) instanceof IMachineBlockEntity)) {
                return neighborState;
            }
        }
        return null;
    }

    private BlockState findStateFromPredicate(TraceabilityPredicate[][][] blockMatches,
                                              int c, int b, int a) {
        if (blockMatches == null || c >= blockMatches.length ||
                blockMatches[c] == null ||
                b >= blockMatches[c].length || blockMatches[c][b] == null ||
                a >= blockMatches[c][b].length) {
            return null;
        }
        TraceabilityPredicate predicate = blockMatches[c][b][a];
        if (predicate == null) return null;

        List<SimplePredicate> allPredicates = new ArrayList<>();
        try {
            Field commonField = TraceabilityPredicate.class.getDeclaredField("common");
            Field limitedField = TraceabilityPredicate.class.getDeclaredField("limited");
            commonField.setAccessible(true);
            limitedField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<SimplePredicate> common = (List<SimplePredicate>) commonField.get(predicate);
            @SuppressWarnings("unchecked")
            List<SimplePredicate> limited = (List<SimplePredicate>) limitedField.get(predicate);
            if (common != null) allPredicates.addAll(common);
            if (limited != null) allPredicates.addAll(limited);
        } catch (Exception e) {
            return null;
        }

        for (SimplePredicate sp : allPredicates) {
            List<ItemStack> candidates = sp.getCandidates();
            for (ItemStack candidate : candidates) {
                if (candidate.getItem() instanceof BlockItem && !(candidate.getItem() instanceof ComponentItem)) {
                    BlockState state = ((BlockItem) candidate.getItem()).getBlock().defaultBlockState();
                    if (state != null && !state.isAir()) {
                        return state;
                    }
                }
            }
        }
        return null;
    }
}