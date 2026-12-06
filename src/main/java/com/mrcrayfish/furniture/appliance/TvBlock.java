package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.menu.TvMenu;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.panel.Panels;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Television block. Sneak-right-click opens the channel panel, a normal right-click cycles channels.
 * The block entity remembers the channel so the panel can show it again later.
 */
public class TvBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    public TvBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static TvBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return com.mrcrayfish.furniture.block.FurnitureBlock.construct(definition, properties, TvBlock::new);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new TvBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(!(player instanceof ServerPlayer serverPlayer))
        {
            return InteractionResult.SUCCESS;
        }
        if(player.isSecondaryUseActive())
        {
            openMenu(serverPlayer, pos);
        }
        else
        {
            int channel = (tvChannel(level, pos) + 1) % Panels.TV_CHANNELS.size();
            setTvChannel(level, pos, channel);
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.translatable("gui.cfm.tv.channel", Panels.TV_CHANNELS.get(channel)), true);
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens the television screen. */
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
                return net.minecraft.network.chat.Component.translatable("gui.cfm.tv.title");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer)
            {
                return new TvMenu(containerId, inventory, pos);
            }
        });
    }

    public static int tvChannel(Level level, BlockPos pos)
    {
        return level.getBlockEntity(pos) instanceof TvBlockEntity tv ? tv.channel() : 0;
    }

    public static void setTvChannel(Level level, BlockPos pos, int channel)
    {
        if(level.getBlockEntity(pos) instanceof TvBlockEntity tv)
        {
            tv.setChannel(channel);
        }
    }
}