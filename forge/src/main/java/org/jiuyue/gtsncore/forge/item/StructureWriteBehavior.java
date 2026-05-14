package org.jiuyue.gtsncore.forge.item;

import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.api.pattern.DebugBlockPattern;
import org.jiuyue.gtsncore.forge.api.pattern.DebugBlockPattern.AisleGroup;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.api.item.component.IItemUIFactory;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class StructureWriteBehavior implements IItemUIFactory {

    private static final String KEY = "gtsncore.structure_writer.";

    public static final StructureWriteBehavior INSTANCE = new StructureWriteBehavior();

    protected StructureWriteBehavior() {}

    @Override
    public ModularUI createUI(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        var infoGroup = new WidgetGroup(8, 8, 160, 70);
        infoGroup
                .addWidget(new ImageWidget(4, 4, 152, 62, GuiTextures.DISPLAY))
                .addWidget(new LabelWidget(7, 7, () -> {
                    BlockPos[] poses = getPos(holder.getHeld());
                    if (poses == null) return Component.translatable(KEY + "no_region").getString();
                    int x = 1 + poses[1].getX() - poses[0].getX();
                    int y = 1 + poses[1].getY() - poses[0].getY();
                    int z = 1 + poses[1].getZ() - poses[0].getZ();
                    return Component.translatable(KEY + "size", x, y, z).getString();
                }).setTextColor(0xFAF9F6))
                .addWidget(new LabelWidget(7, 20, () -> {
                    Direction dir = getDir(holder.getHeld());
                    RelativeDirection[] dirs = DebugBlockPattern.getDir(dir);
                    return Component.translatable(KEY + "order", dirs[0].name(), dirs[1].name(), dirs[2].name()).getString();
                }).setTextColor(0xFAF9F6))
                .addWidget(new LabelWidget(7, 33, () -> {
                    BlockPos[] poses = getPos(holder.getHeld());
                    if (poses == null) return "";
                    Direction dir = getDir(holder.getHeld());
                    DebugBlockPattern p = new DebugBlockPattern(
                            player.level(),
                            poses[0].getX(), poses[0].getY(), poses[0].getZ(),
                            poses[1].getX(), poses[1].getY(), poses[1].getZ());
                    RelativeDirection[] dirs = DebugBlockPattern.getDir(dir);
                    p.changeDir(dirs[0], dirs[1], dirs[2]);
                    List<AisleGroup> groups = p.getConsolidatedAisles();
                    int baseCount = 0;
                    int repeatableCount = 0;
                    for (AisleGroup g : groups) {
                        if (g.isRepeatable()) {
                            repeatableCount++;
                        } else {
                            baseCount++;
                        }
                    }
                    return Component.translatable(KEY + "aisles", groups.size(), baseCount, repeatableCount).getString();
                }).setTextColor(0xFAF9F6))
                .addWidget(new LabelWidget(7, 46, () -> {
                    BlockPos[] poses = getPos(holder.getHeld());
                    if (poses == null) return "";
                    Direction dir = getDir(holder.getHeld());
                    DebugBlockPattern p = new DebugBlockPattern(
                            player.level(),
                            poses[0].getX(), poses[0].getY(), poses[0].getZ(),
                            poses[1].getX(), poses[1].getY(), poses[1].getZ());
                    RelativeDirection[] dirs = DebugBlockPattern.getDir(dir);
                    p.changeDir(dirs[0], dirs[1], dirs[2]);
                    return Component.translatable(KEY + "unique_blocks", p.legend.size() - 1).getString();
                }).setTextColor(0xFAF9F6));
        infoGroup.setBackground(GuiTextures.BACKGROUND_INVERSE);

        return new ModularUI(176, 166, holder, player)
                .background(GuiTextures.BACKGROUND)
                .widget(infoGroup)
                .widget(new ButtonWidget(9, 84, 158, 20,
                        new GuiTextureGroup(GuiTextures.BUTTON,
                                new TextTexture(Component.translatable(KEY + "rotate_x").getString())),
                        cd -> rotateX(holder)))
                .widget(new ButtonWidget(9, 106, 77, 20,
                        new GuiTextureGroup(GuiTextures.BUTTON,
                                new TextTexture(Component.translatable(KEY + "rotate_y").getString())),
                        cd -> rotateY(holder)))
                .widget(new ButtonWidget(90, 106, 77, 20,
                        new GuiTextureGroup(GuiTextures.BUTTON,
                                new TextTexture(Component.translatable(KEY + "rotate_z").getString())),
                        cd -> rotateZ(holder)))
                .widget(new ButtonWidget(9, 130, 158, 20,
                        new GuiTextureGroup(GuiTextures.BUTTON,
                                new TextTexture(Component.translatable(KEY + "export_log").getString())),
                        cd -> exportToLog(holder, player)))
                .widget(new ButtonWidget(9, 152, 158, 20,
                        new GuiTextureGroup(GuiTextures.BUTTON,
                                new TextTexture(Component.translatable(KEY + "export_file").getString())),
                        cd -> exportToFile(holder, player)));
    }

    private String generateCode(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        BlockPos[] poses = getPos(holder.getHeld());
        if (poses == null) return "// No region selected";

        Direction dir = getDir(holder.getHeld());
        DebugBlockPattern blockPattern = new DebugBlockPattern(
                player.level(),
                poses[0].getX(), poses[0].getY(), poses[0].getZ(),
                poses[1].getX(), poses[1].getY(), poses[1].getZ());
        RelativeDirection[] dirs = DebugBlockPattern.getDir(dir);
        blockPattern.changeDir(dirs[0], dirs[1], dirs[2]);

        StringBuilder builder = new StringBuilder();
        builder.append(".pattern(definition -> FactoryBlockPattern.start(")
                .append(dirs[0].name()).append(", ")
                .append(dirs[1].name()).append(", ")
                .append(dirs[2].name()).append(")\n");

        List<AisleGroup> groups = blockPattern.getConsolidatedAisles();
        for (AisleGroup group : groups) {
            builder.append("    .aisle(\"")
                    .append(group.getAisleString())
                    .append("\")");
            if (group.isRepeatable()) {
                builder.append(".setRepeatable(")
                        .append(group.repeatMin)
                        .append(", ")
                        .append(group.repeatMax)
                        .append(")");
            }
            builder.append("\n");
        }

        builder.append("    .where('~', Predicates.controller(Predicates.blocks(definition.getBlock())))\n");

        blockPattern.legend.forEach((block, c) -> {
            if (c.equals(' ')) return;
            builder.append("    .where('").append(c).append("', ")
                    .append(DebugBlockPattern.resolveBlockReference(block))
                    .append(")\n");
        });

        builder.append("    .build())");
        return builder.toString();
    }

    private void exportToLog(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        String code = generateCode(holder, player);
        GTSNCore.LOGGER.info("\n" + code);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable(KEY + "exported_log"));
        }
    }

    private void exportToFile(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        String code = generateCode(holder, player);
        try {
            Path exportDir = Paths.get("exports", "gtsncore");
            Files.createDirectories(exportDir);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path file = exportDir.resolve("pattern_" + timestamp + ".txt");
            Files.writeString(file, code);
            if (player instanceof ServerPlayer sp) {
                Component msg = Component.translatable(KEY + "exported_file", file.toAbsolutePath())
                        .withStyle(Style.EMPTY
                                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE,
                                        file.toAbsolutePath().toString()))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                        Component.translatable(KEY + "click_open"))));
                sp.sendSystemMessage(msg);
            }
        } catch (IOException e) {
            GTSNCore.LOGGER.error("Failed to export pattern to file", e);
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable(KEY + "export_failed", e.getMessage()));
            }
        }
    }

    private void rotateX(HeldItemUIFactory.HeldItemHolder holder) {
        ItemStack stack = holder.getHeld();
        Direction dir = getDir(stack);
        setDir(stack, dir.getClockWise(Direction.Axis.X));
    }

    private void rotateY(HeldItemUIFactory.HeldItemHolder holder) {
        ItemStack stack = holder.getHeld();
        Direction dir = getDir(stack);
        setDir(stack, dir.getClockWise(Direction.Axis.Y));
    }

    private void rotateZ(HeldItemUIFactory.HeldItemHolder holder) {
        ItemStack stack = holder.getHeld();
        Direction dir = getDir(stack);
        setDir(stack, dir.getClockWise(Direction.Axis.Z));
    }

    public static boolean isItemStructureWriter(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof ComponentItem item) {
            return item.getComponents().contains(INSTANCE);
        }
        return false;
    }

    public static Direction getDir(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTagElement("structure_writer");
        if (!tag.contains("dir")) return Direction.WEST;
        return Direction.byName(tag.getString("dir"));
    }

    public static void setDir(ItemStack stack, Direction dir) {
        CompoundTag tag = stack.getOrCreateTagElement("structure_writer");
        tag.putString("dir", dir.getName());
    }

    public static BlockPos[] getPos(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTagElement("structure_writer");
        if (!tag.contains("minX")) return null;
        return new BlockPos[] {
                new BlockPos(tag.getInt("minX"), tag.getInt("minY"), tag.getInt("minZ")),
                new BlockPos(tag.getInt("maxX"), tag.getInt("maxY"), tag.getInt("maxZ"))
        };
    }

    public static void addPos(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTagElement("structure_writer");
        if (!tag.contains("minX") || tag.getInt("minX") > pos.getX()) {
            tag.putInt("minX", pos.getX());
        }
        if (!tag.contains("maxX") || tag.getInt("maxX") < pos.getX()) {
            tag.putInt("maxX", pos.getX());
        }
        if (!tag.contains("minY") || tag.getInt("minY") > pos.getY()) {
            tag.putInt("minY", pos.getY());
        }
        if (!tag.contains("maxY") || tag.getInt("maxY") < pos.getY()) {
            tag.putInt("maxY", pos.getY());
        }
        if (!tag.contains("minZ") || tag.getInt("minZ") > pos.getZ()) {
            tag.putInt("minZ", pos.getZ());
        }
        if (!tag.contains("maxZ") || tag.getInt("maxZ") < pos.getZ()) {
            tag.putInt("maxZ", pos.getZ());
        }
    }

    public static void removePos(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTagElement("structure_writer");
        tag.remove("minX");
        tag.remove("maxX");
        tag.remove("minY");
        tag.remove("maxY");
        tag.remove("minZ");
        tag.remove("maxZ");
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack itemStack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(context.getHand());
        if (!player.isShiftKeyDown()) {
            addPos(stack, context.getClickedPos());
            if (!player.level().isClientSide) {
                BlockPos[] poses = getPos(stack);
                if (poses != null) {
                    int x = 1 + poses[1].getX() - poses[0].getX();
                    int y = 1 + poses[1].getY() - poses[0].getY();
                    int z = 1 + poses[1].getZ() - poses[0].getZ();
                    player.sendSystemMessage(Component.translatable(KEY + "region", x, y, z));
                }
            }
        } else {
            removePos(stack);
            if (!player.level().isClientSide) {
                player.sendSystemMessage(Component.translatable(KEY + "region_cleared"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Item item, Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (player.isShiftKeyDown()) {
            removePos(stack);
            if (!level.isClientSide) {
                player.sendSystemMessage(Component.translatable(KEY + "region_cleared"));
            }
        } else {
            if (player instanceof ServerPlayer serverPlayer) {
                HeldItemUIFactory.INSTANCE.openUI(serverPlayer, usedHand);
            }
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }
}