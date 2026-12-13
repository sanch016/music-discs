package com.musicdiscs.client.render;

import com.musicdiscs.tile.TileEntityRecordPlayer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The disc itself is intentionally not drawn on the platter in 1.12.2; only
 * the playing notes are shown. The item keeps its full renderer.
 */
@SideOnly(Side.CLIENT)
public class RenderRecordPlayer extends TileEntitySpecialRenderer<TileEntityRecordPlayer> {

    @Override
    public void render(TileEntityRecordPlayer te, double x, double y, double z, float partialTicks,
                       int destroyStage, float alpha) {
        if (te == null || !te.hasDisc()) {
            return;
        }
        spawnNotes(te);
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
