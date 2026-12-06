package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.panel.Panels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Computer block: opens the MineBay catalogue panel. */
public class ComputerBlock extends InteractiveFurnitureBlock
{
    public ComputerBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static ComputerBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return com.mrcrayfish.furniture.block.FurnitureBlock.construct(definition, properties, ComputerBlock::new);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(player instanceof ServerPlayer serverPlayer)
        {
            Panels.openComputer(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }
}