package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Oven block. Right clicking opens the oven inventory (three input slots, a fuel slot and four output
 * slots); the block entity cooks anything the vanilla smelting recipe type accepts.
 */
public class OvenBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    protected OvenBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static OvenBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return FurnitureBlock.construct(definition, properties, OvenBlock::new);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new OvenBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if(level.isClientSide() || type != FurnitureBlockEntities.ovenType())
        {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if(blockEntity instanceof OvenBlockEntity oven)
            {
                OvenBlockEntity.tick(tickLevel, pos, tickState, oven);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof OvenBlockEntity oven)
        {
            if(level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer)
            {
                serverPlayer.openMenu(new SimpleMenuProvider(oven::createMenu, oven.getDisplayName()));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston)
    {
        if(level.getBlockEntity(pos) instanceof OvenBlockEntity oven)
        {
            Containers.dropContents(level, pos, oven);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}