package com.mrcrayfish.furniture.menu;

import com.mrcrayfish.furniture.shop.MineBay;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Computer menu: the MineBay shop. The balance is synced through a data slot, the buttons buy the
 * catalogue entries with the coins the player is carrying.
 */
public class ComputerMenu extends AbstractContainerMenu
{
    private static final int DATA_COUNT = 2;

    private final BlockPos pos;
    private final ContainerData data;

    public ComputerMenu(int containerId, Inventory inventory, BlockPos pos)
    {
        super(FurnitureMenus.COMPUTER, containerId);
        this.pos = pos;
        this.data = new SimpleContainerData(DATA_COUNT)
        {
            private final int[] values = new int[DATA_COUNT];

            @Override
            public int get(int index)
            {
                return this.values[index];
            }

            @Override
            public void set(int index, int value)
            {
                this.values[index] = value;
            }

            @Override
            public int getCount()
            {
                return DATA_COUNT;
            }
        };
        this.addDataSlots(this.data);
        if(inventory.player instanceof ServerPlayer serverPlayer)
        {
            this.data.set(0, MineBay.countCurrency(serverPlayer));
            this.data.set(1, MineBay.entries().size());
        }
    }

    public int balance()
    {
        return this.data.get(0);
    }

    public int entryCount()
    {
        return this.data.get(1);
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if(player.level().isClientSide())
        {
            return id >= 0;
        }
        if(!(player instanceof ServerPlayer serverPlayer))
        {
            return false;
        }
        ItemStack bought = MineBay.purchase(serverPlayer, id);
        if(!bought.isEmpty())
        {
            if(!serverPlayer.getInventory().add(bought))
            {
                serverPlayer.drop(bought, false);
            }
        }
        this.data.set(0, MineBay.countCurrency(serverPlayer));
        this.data.set(1, MineBay.entries().size());
        this.broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
