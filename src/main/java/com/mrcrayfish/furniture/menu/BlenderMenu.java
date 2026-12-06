package com.mrcrayfish.furniture.menu;

import com.mrcrayfish.furniture.appliance.BlenderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Blender menu: four ingredient slots, the progress bar data and a button that starts the blend.
 */
public class BlenderMenu extends AbstractContainerMenu
{
    private static final int INGREDIENTS = BlenderBlockEntity.INGREDIENTS;
    private static final int DATA_COUNT = 3;

    private final Container container;
    private final BlockPos pos;
    private final ContainerData data;

    public BlenderMenu(int containerId, Inventory inventory, BlockPos pos)
    {
        super(FurnitureMenus.BLENDER, containerId);
        this.pos = pos;
        BlenderBlockEntity blender = inventory.player.level().getBlockEntity(pos) instanceof BlenderBlockEntity found ? found : null;
        this.container = blender != null ? blender : new SimpleContainer(INGREDIENTS);
        this.data = blender != null ? blender.progressData() : new SimpleContainerData(DATA_COUNT);

        for(int i = 0; i < INGREDIENTS; i++)
        {
            this.addSlot(new Slot(this.container, i, 45 + i * 18, 22));
        }
        for(int row = 0; row < 3; row++)
        {
            for(int column = 0; column < 9; column++)
            {
                this.addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for(int column = 0; column < 9; column++)
        {
            this.addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        this.addDataSlots(this.data);
    }

    public int progress()
    {
        return this.data.get(0);
    }

    public int drinkCount()
    {
        return this.data.get(1);
    }

    public boolean blending()
    {
        return this.data.get(2) != 0;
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
        if(player.level().getBlockEntity(this.pos) instanceof BlenderBlockEntity blender)
        {
            blender.startBlending();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        Slot slot = this.slots.get(index);
        if(!slot.hasItem())
        {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if(index < INGREDIENTS)
        {
            if(!this.moveItemStackTo(stack, INGREDIENTS, this.slots.size(), true))
            {
                return ItemStack.EMPTY;
            }
        }
        else if(!this.moveItemStackTo(stack, 0, INGREDIENTS, false))
        {
            return ItemStack.EMPTY;
        }
        if(stack.isEmpty())
        {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        else
        {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.level().getBlockEntity(this.pos) instanceof BlenderBlockEntity
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
