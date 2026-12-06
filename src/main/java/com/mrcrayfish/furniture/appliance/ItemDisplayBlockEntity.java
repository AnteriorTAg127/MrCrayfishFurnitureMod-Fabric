package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A block entity that simply holds one item, used by the plate and the cup so a renderer can show
 * whatever the player put on them.
 */
public class ItemDisplayBlockEntity extends BlockEntity
{
    private ItemStack stack = ItemStack.EMPTY;

    public ItemDisplayBlockEntity(BlockPos pos, BlockState state)
    {
        super(FurnitureBlockEntities.displayType(), pos, state);
    }

    public ItemStack stack()
    {
        return this.stack;
    }

    public void setStack(ItemStack stack)
    {
        this.stack = stack.copyWithCount(1);
        this.setChanged();
    }

    public ItemStack take()
    {
        ItemStack taken = this.stack;
        this.stack = ItemStack.EMPTY;
        this.setChanged();
        return taken;
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.store("Item", ItemStack.OPTIONAL_CODEC, this.stack);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.stack = input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }
}