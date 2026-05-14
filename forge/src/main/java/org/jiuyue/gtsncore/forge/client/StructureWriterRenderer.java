package org.jiuyue.gtsncore.forge.client;

import org.jiuyue.gtsncore.GTSNCore;
import org.jiuyue.gtsncore.forge.item.StructureWriteBehavior;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

@Mod.EventBusSubscriber(modid = GTSNCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
@OnlyIn(Dist.CLIENT)
public class StructureWriterRenderer {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;

        ItemStack held = player.getMainHandItem();
        if (!StructureWriteBehavior.isItemStructureWriter(held)) return;

        BlockPos[] poses = StructureWriteBehavior.getPos(held);
        if (poses == null) return;

        PoseStack poseStack = event.getPoseStack();
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();

        float minX = poses[0].getX();
        float minY = poses[0].getY();
        float minZ = poses[0].getZ();
        float maxX = poses[1].getX() + 1;
        float maxY = poses[1].getY() + 1;
        float maxZ = poses[1].getZ() + 1;

        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        renderQuad(buffer, poseStack, minX, minY, minZ, maxX, maxY, maxZ, 0.2f, 0.4f, 1.0f, 0.3f);
        tesselator.end();

        buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(3f);
        renderWireframe(buffer, poseStack, minX, minY, minZ, maxX, maxY, maxZ, 0.2f, 0.6f, 1.0f, 0.8f);
        tesselator.end();

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        poseStack.popPose();
    }

    private static void renderQuad(BufferBuilder buffer, PoseStack poseStack,
                                    float minX, float minY, float minZ,
                                    float maxX, float maxY, float maxZ,
                                    float r, float g, float b, float a) {
        // Bottom
        vertex(buffer, poseStack, minX, minY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, minY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, minY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, minX, minY, maxZ, r, g, b, a);
        // Top
        vertex(buffer, poseStack, minX, maxY, minZ, r, g, b, a);
        vertex(buffer, poseStack, minX, maxY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, minZ, r, g, b, a);
        // North (-Z)
        vertex(buffer, poseStack, minX, minY, minZ, r, g, b, a);
        vertex(buffer, poseStack, minX, maxY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, minY, minZ, r, g, b, a);
        // South (+Z)
        vertex(buffer, poseStack, minX, minY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, minY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, minX, maxY, maxZ, r, g, b, a);
        // West (-X)
        vertex(buffer, poseStack, minX, minY, minZ, r, g, b, a);
        vertex(buffer, poseStack, minX, minY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, minX, maxY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, minX, maxY, minZ, r, g, b, a);
        // East (+X)
        vertex(buffer, poseStack, maxX, minY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, minZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, maxY, maxZ, r, g, b, a);
        vertex(buffer, poseStack, maxX, minY, maxZ, r, g, b, a);
    }

    private static void renderWireframe(BufferBuilder buffer, PoseStack poseStack,
                                         float minX, float minY, float minZ,
                                         float maxX, float maxY, float maxZ,
                                         float r, float g, float b, float a) {
        // Bottom face
        line(buffer, poseStack, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
        line(buffer, poseStack, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
        line(buffer, poseStack, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        line(buffer, poseStack, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
        // Top face
        line(buffer, poseStack, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(buffer, poseStack, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
        line(buffer, poseStack, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        line(buffer, poseStack, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
        // Vertical edges
        line(buffer, poseStack, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
        line(buffer, poseStack, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(buffer, poseStack, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
        line(buffer, poseStack, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }

    private static void vertex(BufferBuilder buffer, PoseStack poseStack,
                                float x, float y, float z,
                                float r, float g, float b, float a) {
        buffer.vertex(poseStack.last().pose(), x, y, z).color(r, g, b, a).endVertex();
    }

    private static void line(BufferBuilder buffer, PoseStack poseStack,
                              float x1, float y1, float z1,
                              float x2, float y2, float z2,
                              float r, float g, float b, float a) {
        buffer.vertex(poseStack.last().pose(), x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).endVertex();
        buffer.vertex(poseStack.last().pose(), x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).endVertex();
    }
}