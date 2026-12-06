package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.inventory.ContainerData;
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

    /** Data slot shown by the television screen: the tuned channel. */
    public ContainerData menuData()
    {
        return DATA;
    }

    private final ContainerData DATA = new ContainerData()
    {
        @Override
        public int get(int index)
        {
            return TvBlockEntity.this.channel;
        }

        @Override
        public void set(int index, int value)
        {
            TvBlockEntity.this.channel = value;
        }

        @Override
        public int getCount()
        {
            return 1;
        }
    };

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