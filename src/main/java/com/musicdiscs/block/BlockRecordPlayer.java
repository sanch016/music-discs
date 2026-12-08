package com.musicdiscs.block;

import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.tile.TileEntityRecordPlayer;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockRecordPlayer extends Block {

    public BlockRecordPlayer() {
        super(Material.WOOD);
        setHardness(2.5F);
        setResistance(6.0F);
        setSoundType(SoundType.WOOD);
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (worldIn.isRemote) {
            return true;
        }
        TileEntity tile = worldIn.getTileEntity(pos);
        if (!(tile instanceof TileEntityRecordPlayer)) {
            return false;
        }
        TileEntityRecordPlayer recordPlayer = (TileEntityRecordPlayer) tile;
        ItemStack held = playerIn.getHeldItem(hand);

        if (recordPlayer.hasDisc()) {
            ItemStack disc = recordPlayer.eject();
            if (!disc.isEmpty()) {
                if (!playerIn.inventory.addItemStackToInventory(disc)) {
                    EntityItem item = new EntityItem(worldIn, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, disc);
                    worldIn.spawnEntity(item);
                }
            }
            return true;
        }

        if (!held.isEmpty() && held.getItem() == ModItems.customDisc && ItemCustomDisc.hasValidData(held)) {
            recordPlayer.insert(held.copy());
            playerIn.setHeldItem(hand, ItemStack.EMPTY);
            return true;
        }
        return false;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityRecordPlayer();
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        TileEntity tile = worldIn.getTileEntity(pos);
        if (tile instanceof TileEntityRecordPlayer) {
            TileEntityRecordPlayer recordPlayer = (TileEntityRecordPlayer) tile;
            recordPlayer.stopPlayback();
            ItemStack disc = recordPlayer.removeDisc();
            if (!disc.isEmpty()) {
                InventoryHelper.spawnItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), disc);
            }
        }
        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState blockState, World worldIn, BlockPos pos) {
        TileEntity tile = worldIn.getTileEntity(pos);
        if (tile instanceof TileEntityRecordPlayer && ((TileEntityRecordPlayer) tile).isPlaying()) {
            return 15;
        }
        return 0;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return true;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return true;
    }
}
