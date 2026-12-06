package com.mrcrayfish.furniture.storage;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Cabinet, fridge, oven and appliance block. Right clicking opens its inventory while sneaking keeps
 * the regular toggle and dye behaviour of {@link InteractiveFurnitureBlock}.
 */
public class StorageFurnitureBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    private final int rows;

    protected StorageFurnitureBlock(FurnitureData.BlockDefinition definition, Properties properties, int rows)
    {
        super(definition, properties);
        this.rows = rows;
    }

    public static StorageFurnitureBlock create(FurnitureData.BlockDefinition definition, Properties properties, int rows)
    {
        return FurnitureBlock.construct(definition, properties,
                (def, props) -> new StorageFurnitureBlock(def, props, rows));
    }

    public int rows()
    {
        return this.rows;
    }

    public int size()
    {
        return this.rows * 9;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new StorageBlockEntity(FurnitureBlockEntities.storageType(), pos, state, this.size());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof StorageBlockEntity storage)
        {
            if(level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer)
            {
                serverPlayer.openMenu(new SimpleMenuProvider(storage::createMenu, storage.getDisplayName()));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston)
    {
        if(level.getBlockEntity(pos) instanceof StorageBlockEntity storage)
        {
            Containers.dropContents(level, pos, storage);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}