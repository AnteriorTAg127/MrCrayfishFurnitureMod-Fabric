package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Plate and cup blocks: they hold one item and the block entity renderer draws it in place.
 */
public class ItemDisplayBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    public ItemDisplayBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static ItemDisplayBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return FurnitureBlock.construct(definition, properties, ItemDisplayBlock::new);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new ItemDisplayBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
    {
        if(!(level.getBlockEntity(pos) instanceof ItemDisplayBlockEntity display))
        {
            return InteractionResult.PASS;
        }
        if(!display.stack().isEmpty())
        {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        ItemStack single = stack.copyWithCount(1);
        display.setStack(single);
        if(!player.getAbilities().instabuild)
        {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(!(level.getBlockEntity(pos) instanceof ItemDisplayBlockEntity display))
        {
            return InteractionResult.PASS;
        }
        ItemStack taken = display.take();
        if(taken.isEmpty())
        {
            return InteractionResult.PASS;
        }
        if(!level.isClientSide() && !player.getInventory().add(taken))
        {
            Block.popResource(level, pos, taken);
        }
        return InteractionResult.SUCCESS;
    }
}