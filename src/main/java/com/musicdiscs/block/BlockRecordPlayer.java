package com.musicdiscs.block;

import com.mojang.serialization.MapCodec;
import com.musicdiscs.blockentity.RecordPlayerBlockEntity;
import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class BlockRecordPlayer extends Block implements EntityBlock {

    public static final MapCodec<BlockRecordPlayer> CODEC = simpleCodec(BlockRecordPlayer::new);

    public BlockRecordPlayer(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RecordPlayerBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        return interact(level, pos, player, stack, hand)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        return interact(level, pos, player, player.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND)
                ? InteractionResult.sidedSuccess(level.isClientSide)
                : InteractionResult.PASS;
    }

    private boolean interact(Level level, BlockPos pos, Player player, ItemStack held, InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof RecordPlayerBlockEntity recordPlayer)) {
            return false;
        }
        if (recordPlayer.hasDisc()) {
            if (!level.isClientSide) {
                ItemStack disc = recordPlayer.eject();
                if (!disc.isEmpty() && !player.getInventory().add(disc)) {
                    player.drop(disc, false);
                }
            }
            return true;
        }
        if (!held.isEmpty() && held.is(ModItems.CUSTOM_DISC.get()) && ItemCustomDisc.hasValidData(held)) {
            if (!level.isClientSide) {
                recordPlayer.insert(held.copy());
                if (!player.isCreative()) {
                    held.shrink(1);
                    if (held.isEmpty()) {
                        player.setItemInHand(hand, ItemStack.EMPTY);
                    }
                }
            }
            return true;
        }
        return false;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (BlockEntityTicker<T>) (lvl, pos, st, be) -> {
            if (be instanceof RecordPlayerBlockEntity player) {
                RecordPlayerBlockEntity.tick(lvl, pos, st, player);
            }
        };
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RecordPlayerBlockEntity player && player.isPlaying() ? 15 : 0;
    }
}
