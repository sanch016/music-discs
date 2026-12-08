package com.musicdiscs.client.render;

import com.musicdiscs.tile.TileEntityRecordPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderRecordPlayer extends TileEntitySpecialRenderer<TileEntityRecordPlayer> {

    @Override
    public void render(TileEntityRecordPlayer te, double x, double y, double z, float partialTicks,
                       int destroyStage, float alpha) {
        if (te == null || !te.hasDisc()) {
            return;
        }
        spawnNotes(te);
        ItemStack stack = te.getDisc();
        if (stack.isEmpty()) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y + 1.012D, z + 0.5D);
        GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.8F, 0.8F, 0.8F);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void spawnNotes(TileEntityRecordPlayer te) {
        World world = te.getWorld();
        if (world == null || !te.isPlaying() || world.rand.nextFloat() >= 0.15F) {
            return;
        }
        double x = te.getPos().getX() + 0.5D + (world.rand.nextDouble() - 0.5D) * 0.5D;
        double y = te.getPos().getY() + 1.05D + world.rand.nextDouble() * 0.2D;
        double z = te.getPos().getZ() + 0.5D + (world.rand.nextDouble() - 0.5D) * 0.5D;
        world.spawnParticle(EnumParticleTypes.NOTE, x, y, z,
                world.rand.nextDouble(), 0.0D, 0.0D);
    }
}
