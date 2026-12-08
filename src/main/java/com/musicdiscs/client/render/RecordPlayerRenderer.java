package com.musicdiscs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.musicdiscs.blockentity.RecordPlayerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class RecordPlayerRenderer implements BlockEntityRenderer<RecordPlayerBlockEntity> {

    @Override
    public void render(RecordPlayerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (!blockEntity.hasDisc()) {
            return;
        }
        spawnNotes(blockEntity);
        ItemStack disc = blockEntity.getDisc();
        pose.pushPose();
        pose.translate(0.5D, 1.012D, 0.5D);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.scale(0.8F, 0.8F, 0.8F);
        Minecraft.getInstance().getItemRenderer().renderStatic(disc, ItemDisplayContext.FIXED,
                packedLight, packedOverlay, pose, buffers, blockEntity.getLevel(),
                blockEntity.getBlockPos().hashCode());
        pose.popPose();
    }

    private void spawnNotes(RecordPlayerBlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level == null || !blockEntity.isPlaying() || level.random.nextFloat() >= 0.15F) {
            return;
        }
        double x = blockEntity.getBlockPos().getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.5D;
        double y = blockEntity.getBlockPos().getY() + 1.05D + level.random.nextDouble() * 0.2D;
        double z = blockEntity.getBlockPos().getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.5D;
        level.addParticle(ParticleTypes.NOTE, x, y, z, level.random.nextDouble(), 0.0D, 0.0D);
    }
}
