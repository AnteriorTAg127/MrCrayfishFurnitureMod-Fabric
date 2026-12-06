package com.mrcrayfish.furniture.menu;

import com.mrcrayfish.furniture.appliance.TvBlockEntity;
import com.mrcrayfish.furniture.panel.Panels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Television menu: one button per channel, the selected channel is synced back from the block entity.
 */
public class TvMenu extends AbstractContainerMenu
{
    private final BlockPos pos;
    private final ContainerData data;

    public TvMenu(int containerId, Inventory inventory, BlockPos pos)
    {
        super(FurnitureMenus.TV, containerId);
        this.pos = pos;
        TvBlockEntity tv = inventory.player.level().getBlockEntity(pos) instanceof TvBlockEntity found ? found : null;
        this.data = tv != null ? tv.menuData() : new SimpleContainerData(1);
        this.addDataSlots(this.data);
    }

    public int channel()
    {
        return this.data.get(0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if(player.level().isClientSide())
        {
            return id >= 0 && id < Panels.TV_CHANNELS.size();
        }
        if(player.level().getBlockEntity(this.pos) instanceof TvBlockEntity tv && id >= 0 && id < Panels.TV_CHANNELS.size())
        {
            tv.setChannel(id);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.level().getBlockEntity(this.pos) instanceof TvBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
