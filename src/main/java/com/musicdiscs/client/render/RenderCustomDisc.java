package com.musicdiscs.client.render;

import com.musicdiscs.data.DiscInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renders custom discs from one composed texture instead of nine coloured
 * layers, so the vinyl stays dark and only the white label is recoloured.
 */
@SideOnly(Side.CLIENT)
public class RenderCustomDisc extends TileEntityItemStackRenderer {

    @Override
    public void renderByItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        DiscInfo info = DiscInfo.read(stack);
        ResourceLocation texture = DiscTextureCache.get(info);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        DiscQuadRenderer.render(DiscQuadRenderer.currentBrightness());
    }
}
