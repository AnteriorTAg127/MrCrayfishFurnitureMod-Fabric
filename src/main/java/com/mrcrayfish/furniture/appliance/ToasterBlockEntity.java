package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.FurnitureRegistry;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import com.mrcrayfish.furniture.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The toaster holds up to two bread slices and toasts them in ten seconds, mirroring the
 * upstream {@code TileEntityToaster}. Finished slices pop out as items, which is why the
 * block entity spawns them itself instead of exposing an inventory.
 */
public class ToasterBlockEntity extends StorageBlockEntity
{
    public static final int SLOTS = 2;
    public static final int TOAST_TIME = 200;

    private int toastingTime;
    private boolean toasting;

    public ToasterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state, SLOTS);
    }

    /** Ticker installed by {@link ToasterBlock}. */
    public static void tick(Level level, BlockPos pos, BlockState state, ToasterBlockEntity toaster)
    {
        if(!toaster.toasting)
        {
            return;
        }
        if(toaster.toastingTime >= TOAST_TIME)
        {
            if(!level.isClientSide())
            {
                for(int i = 0; i < SLOTS; i++)
                {
                    ItemStack slice = toaster.getItem(i);
                    if(!slice.isEmpty())
                    {
                        Block.popResource(level, pos, toaster.toasted(slice));
                        toaster.setItem(i, ItemStack.EMPTY);
                    }
                }
                level.playSound(null, pos, FurnitureSounds.get("toaster_up"), SoundSource.BLOCKS, 0.75F, 1.0F);
                toaster.setChanged();
            }
            toaster.toastingTime = 0;
            toaster.toasting = false;
            return;
        }
        toaster.toastingTime++;
    }

    private ItemStack toasted(ItemStack input)
    {
        Item bread = FurnitureRegistry.items().get("item_bread_slice");
        Item toast = FurnitureRegistry.items().get("item_toast");
        if(toast != null && bread != null && input.getItem() == bread)
        {
            return new ItemStack(toast, input.getCount());
        }
        return input.copy();
    }

    public boolean isToasting()
    {
        return this.toasting;
    }

    public boolean addSlice(ItemStack stack)
    {
        for(int i = 0; i < SLOTS; i++)
        {
            if(this.getItem(i).isEmpty())
            {
                this.setItem(i, new ItemStack(stack.getItem(), 1));
                this.setChanged();
                return true;
            }
        }
        return false;
    }

    /** Removes the first slice and returns it, or an empty stack when the toaster is empty. */
    public ItemStack removeSlice()
    {
        for(int i = 0; i < SLOTS; i++)
        {
            ItemStack slice = this.getItem(i);
            if(!slice.isEmpty())
            {
                this.setItem(i, ItemStack.EMPTY);
                this.setChanged();
                return slice;
            }
        }
        return ItemStack.EMPTY;
    }

    public void startToasting()
    {
        this.toasting = true;
        this.toastingTime = 0;
        this.setChanged();
    }

    public boolean isFull()
    {
        return !this.getItem(0).isEmpty() && !this.getItem(1).isEmpty();
    }

    public boolean isEmpty()
    {
        return this.getItem(0).isEmpty() && this.getItem(1).isEmpty();
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.putInt("ToastTime", this.toastingTime);
        output.putBoolean("Toasting", this.toasting);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.toastingTime = input.getIntOr("ToastTime", 0);
        this.toasting = input.getBooleanOr("Toasting", false);
    }

    @Override
    public void setChanged()
    {
        super.setChanged();
        if(this.level != null)
        {
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    /** Comparator output: one while the toaster is on, matching the upstream block. */
    public int comparatorOutput()
    {
        return this.toasting ? 1 : 0;
    }

}