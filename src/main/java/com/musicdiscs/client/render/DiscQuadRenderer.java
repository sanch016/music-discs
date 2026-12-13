package com.musicdiscs.client.render;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Draws the disc as two flat quads in a 0..1 model box. The second quad is
 * mirrored horizontally so the label reads upright from the back as well.
 * The quads are unlit so the item never turns black under item lighting.
 */
@SideOnly(Side.CLIENT)
public final class DiscQuadRenderer {

    private DiscQuadRenderer() {
    }

    public static void render() {
        int tint = 255;

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);

        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        // Front face (+Z).
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        vertex(buffer, 0.0D, 0.0D, 0.501D, 0.0D, 1.0D, tint);
        vertex(buffer, 1.0D, 0.0D, 0.501D, 1.0D, 1.0D, tint);
        vertex(buffer, 1.0D, 1.0D, 0.501D, 1.0D, 0.0D, tint);
        vertex(buffer, 0.0D, 1.0D, 0.501D, 0.0D, 0.0D, tint);
        tessellator.draw();

        // Back face (-Z), mirrored horizontally so the label stays upright.
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        vertex(buffer, 1.0D, 0.0D, 0.499D, 0.0D, 1.0D, tint);
        vertex(buffer, 0.0D, 0.0D, 0.499D, 1.0D, 1.0D, tint);
        vertex(buffer, 0.0D, 1.0D, 0.499D, 1.0D, 0.0D, tint);
        vertex(buffer, 1.0D, 1.0D, 0.499D, 0.0D, 0.0D, tint);
        tessellator.draw();

        GlStateManager.shadeModel(GL11.GL_FLAT);
        if (alphaTest) {
            GlStateManager.enableAlpha();
        } else {
            GlStateManager.disableAlpha();
        }
        if (blend) {
            GlStateManager.enableBlend();
        } else {
            GlStateManager.disableBlend();
        }
        if (cull) {
            GlStateManager.enableCull();
        }
        if (lighting) {
            GlStateManager.enableLighting();
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
                               double u, double v, int tint) {
        buffer.pos(x, y, z).tex(u, v).color(tint, tint, tint, 255).endVertex();
    }
}
