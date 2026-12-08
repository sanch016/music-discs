package com.musicdiscs.common;

import com.musicdiscs.client.gui.GuiRecordLathe;
import com.musicdiscs.inventory.ContainerRecordLathe;
import com.musicdiscs.tile.TileEntityRecordLathe;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public class GuiHandler implements IGuiHandler {

    public static final int RECORD_LATHE = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == RECORD_LATHE) {
            TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
            if (tile instanceof TileEntityRecordLathe) {
                return new ContainerRecordLathe(player.inventory, (TileEntityRecordLathe) tile);
            }
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == RECORD_LATHE) {
            TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
            if (tile instanceof TileEntityRecordLathe) {
                return new GuiRecordLathe(player.inventory, (TileEntityRecordLathe) tile);
            }
        }
        return null;
    }
}
