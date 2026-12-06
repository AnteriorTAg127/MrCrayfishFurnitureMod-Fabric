package com.mrcrayfish.furniture.menu;

import com.mrcrayfish.furniture.appliance.StereoBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Stereo menu: shows what is playing and lets the player stop the record.
 */
public class StereoMenu extends AbstractContainerMenu
{
    private final BlockPos pos;
    private final ContainerData data;

    public StereoMenu(int containerId, Inventory inventory, BlockPos pos)
    {
        super(FurnitureMenus.STEREO, containerId);
        this.pos = pos;
        StereoBlockEntity stereo = inventory.player.level().getBlockEntity(pos) instanceof StereoBlockEntity found ? found : null;
        this.data = stereo != null ? stereo.menuData() : new SimpleContainerData(2);
        this.addDataSlots(this.data);
    }

    public boolean playing()
    {
        return this.data.get(0) != 0;
    }

    public boolean hasRecord()
    {
        return this.data.get(1) != 0;
    }

    public BlockPos pos()
    {
        return this.pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if(id != 0 || player.level().isClientSide())
        {
            return id == 0;
        }
        if(player.level().getBlockEntity(this.pos) instanceof StereoBlockEntity stereo)
        {
            ItemStack record = stereo.eject();
            if(!record.isEmpty() && !player.getInventory().add(record))
            {
                player.drop(record, false);
            }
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
        return player.level().getBlockEntity(this.pos) instanceof StereoBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
