package com.mrcrayfish.furniture.storage;

import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Generic inventory block entity used by every cabinet, fridge and appliance of the mod.
 */
public class StorageBlockEntity extends BlockEntity implements Container
{
    private static final int MAX_STACK_SIZE = 64;

    private NonNullList<ItemStack> items;

    public StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size)
    {
        super(type, pos, state);
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    /**
     * Supplier used by the block entity type: the inventory size follows the registered block id.
     */
    public static StorageBlockEntity create(BlockPos pos, BlockState state)
    {
        int rows = Math.max(1, FurnitureStorage.rows(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()));
        return new StorageBlockEntity(FurnitureBlockEntities.storageType(), pos, state, rows * 9);
    }

    public StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        this(type, pos, state, 27);
    }

    public void resize(int size)
    {
        if(this.items.size() == size)
        {
            return;
        }
        NonNullList<ItemStack> resized = NonNullList.withSize(size, ItemStack.EMPTY);
        for(int i = 0; i < Math.min(size, this.items.size()); i++)
        {
            resized.set(i, this.items.get(i));
        }
        this.items = resized;
    }

    public int rows()
    {
        return Math.max(1, this.items.size() / 9);
    }

    @Override
    public int getContainerSize()
    {
        return this.items.size();
    }

    @Override
    public boolean isEmpty()
    {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot)
    {
        return slot >= 0 && slot < this.items.size() ? this.items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count)
    {
        ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
        if(!removed.isEmpty())
        {
            this.setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot)
    {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack)
    {
        if(slot >= 0 && slot < this.items.size())
        {
            this.items.set(slot, stack);
            if(stack.getCount() > this.getMaxStackSize())
            {
                stack.setCount(this.getMaxStackSize());
            }
            this.setChanged();
        }
    }

    @Override
    public int getMaxStackSize()
    {
        return MAX_STACK_SIZE;
    }

    @Override
    public boolean stillValid(Player player)
    {
        if(this.level == null || this.level.getBlockEntity(this.worldPosition) != this)
        {
            return false;
        }
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void setChanged()
    {
        super.setChanged();
    }

    @Override
    public void clearContent()
    {
        this.items.clear();
        this.setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.items = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, this.items);
    }

    public Component getDisplayName()
    {
        return Component.translatable(this.getBlockState().getBlock().getDescriptionId());
    }

    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player)
    {
        int rows = Math.min(6, this.rows());
        MenuType<ChestMenu> type = switch(rows)
        {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
        return new ChestMenu(type, containerId, inventory, this, rows);
    }
}