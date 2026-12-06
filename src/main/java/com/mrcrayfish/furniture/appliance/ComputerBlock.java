package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.menu.ComputerMenu;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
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
            ComputerBlock.openMenu(serverPlayer, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens the MineBay screen. */
    public static void openMenu(ServerPlayer player, BlockPos pos)
    {
        player.openMenu(new ExtendedMenuProvider<BlockPos>()
        {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer serverPlayer)
            {
                return pos;
            }

            @Override
            public net.minecraft.network.chat.Component getDisplayName()
            {
                return net.minecraft.network.chat.Component.translatable("gui.cfm.computer.title");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer)
            {
                return new ComputerMenu(containerId, inventory, pos);
            }
        });
    }
}
