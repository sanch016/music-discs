package com.musicdiscs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.musicdiscs.data.DiscInfo;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders a finished disc as one textured plane built from the cached dynamic
 * texture. Drawing front and back separately keeps the label readable from
 * both sides, unlike the old nine-layer item model.
 */
public class DiscItemRenderer extends BlockEntityWithoutLevelRenderer {

    public DiscItemRenderer() {
        super(null, null);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        DiscInfo info = DiscInfo.read(stack);
        ResourceLocation texture = DiscTextureCache.get(info);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();

        // Front face (+Z).
        vertex(consumer, pose, matrix, 0.0F, 0.0F, 0.501F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 1.0F, 0.0F, 0.501F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 1.0F, 1.0F, 0.501F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 0.0F, 1.0F, 0.501F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F,
                packedLight, packedOverlay);

        // Back face (-Z), with mirrored U so the label stays upright.
        vertex(consumer, pose, matrix, 1.0F, 0.0F, 0.499F, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 0.0F, 0.0F, 0.499F, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 0.0F, 1.0F, 0.499F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F,
                packedLight, packedOverlay);
        vertex(consumer, pose, matrix, 1.0F, 1.0F, 0.499F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F,
                packedLight, packedOverlay);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f matrix,
                               float x, float y, float z, float u, float v,
                               float normalX, float normalY, float normalZ,
                               int packedLight, int packedOverlay) {
        Vector3f position = matrix.transformPosition(x, y, z, new Vector3f());
        Vector3f normal = pose.transformNormal(normalX, normalY, normalZ, new Vector3f());
        consumer.addVertex(position.x, position.y, position.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(normal.x, normal.y, normal.z);
    }
}
