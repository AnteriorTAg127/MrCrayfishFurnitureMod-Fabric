package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

/**
 * Toaster behaviour ported from the 1.12 {@code BlockToaster}/{@code TileEntityToaster}:
 * right-click inserts a bread slice, right-click on an empty hand pops one out and
 * sneak-right-click starts toasting.
 */
public class ToasterBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    public ToasterBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new ToasterBlockEntity(com.mrcrayfish.furniture.storage.FurnitureBlockEntities.toasterType(), pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if(level.isClientSide() || type != com.mrcrayfish.furniture.storage.FurnitureBlockEntities.toasterType())
        {
            return null;
        }
        return (tickLevel, tickPos, tickState, entity) -> {
            if(entity instanceof ToasterBlockEntity toaster)
            {
                ToasterBlockEntity.tick(tickLevel, tickPos, tickState, toaster);
            }
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult)
    {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if(!(blockEntity instanceof ToasterBlockEntity toaster))
        {
            return InteractionResult.PASS;
        }
        if(!toaster.isToasting() && !stack.isEmpty())
        {
            boolean bread = stack.getItem() == com.mrcrayfish.furniture.FurnitureRegistry.items().get("item_bread_slice");
            if(bread && !toaster.isFull() && toaster.addSlice(stack))
            {
                if(!player.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                level.playSound(null, pos, FurnitureSounds.get("toaster_down"), SoundSource.BLOCKS, 0.5F, 1.4F);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if(!(blockEntity instanceof ToasterBlockEntity toaster))
        {
            return InteractionResult.PASS;
        }
        if(level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        if(player.isShiftKeyDown())
        {
            if(!toaster.isToasting() && !toaster.isEmpty())
            {
                toaster.startToasting();
                level.playSound(null, pos, FurnitureSounds.get("toaster_down"), SoundSource.BLOCKS, 0.75F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if(!toaster.isToasting())
        {
            ItemStack slice = toaster.removeSlice();
            if(!slice.isEmpty())
            {
                Block.popResource(level, pos, slice);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, net.minecraft.core.Direction direction)
    {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof ToasterBlockEntity toaster ? toaster.comparatorOutput() : 0;
    }
}
