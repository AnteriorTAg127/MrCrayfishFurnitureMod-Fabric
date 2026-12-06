package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers which channel the television is tuned to. */
public class TvBlockEntity extends BlockEntity
{
    private int channel;

    public TvBlockEntity(BlockPos pos, BlockState state)
    {
        super(FurnitureBlockEntities.tvType(), pos, state);
    }

    public int channel()
    {
        return this.channel;
    }

    public void setChannel(int channel)
    {
        int size = com.mrcrayfish.furniture.panel.Panels.TV_CHANNELS.size();
        this.channel = ((channel % size) + size) % size;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.putInt("Channel", this.channel);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.channel = input.getIntOr("Channel", 0);
    }
}