package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.FurnitureMod;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import com.mrcrayfish.furniture.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The washing machine and the dishwasher share this cycle: the last slot takes a bucket of soapy
 * water, using the machine consumes it into an empty bucket and runs a five thousand tick wash that
 * reports its state through the comparator.
 */
public class WashBlockEntity extends StorageBlockEntity
{
    public static final int WASH_TIME = 5000;
    private static final int SOUND_INTERVAL = 360;

    private int progress;
    private int timeRemaining;
    private boolean washing;

    public WashBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size)
    {
        super(type, pos, state, size);
    }

    public int soapSlot()
    {
        return getContainerSize() - 1;
    }

    public boolean isWashing()
    {
        return this.washing;
    }

    public int progress()
    {
        return this.progress;
    }

    public int timeRemaining()
    {
        return this.timeRemaining;
    }

    private boolean hasSoapWater()
    {
        ItemStack stack = getItem(soapSlot());
        return isSoapWater(stack);
    }

    private static boolean isSoapWater(ItemStack stack)
    {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(FurnitureMod.MOD_ID)
                && (id.getPath().equals("item_soap_water") || id.getPath().equals("item_super_soap_water"));
    }

    private boolean hasWashableItem()
    {
        for(int i = 0; i < soapSlot(); i++)
        {
            if(!getItem(i).isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Starts a wash if the machine holds soapy water and something to wash.
     *
     * @return true when the wash was started by this call
     */
    public boolean start()
    {
        if(this.washing || !hasSoapWater() || !hasWashableItem())
        {
            return false;
        }
        setItem(soapSlot(), new ItemStack(Items.BUCKET));
        this.washing = true;
        this.progress = 0;
        this.timeRemaining = WASH_TIME;
        setChanged();
        return true;
    }

    public void stop()
    {
        this.washing = false;
        this.progress = 0;
        setChanged();
    }

    public int comparatorOutput()
    {
        if(!this.washing)
        {
            return 0;
        }
        return 1 + Math.min(14, this.progress * 14 / WASH_TIME);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, WashBlockEntity machine)
    {
        if(level.isClientSide() || !machine.washing)
        {
            return;
        }
        machine.timeRemaining--;
        machine.progress++;
        if(machine.progress % SOUND_INTERVAL == 0)
        {
            machine.playCycleSound(level, pos);
        }
        if(machine.timeRemaining <= 0)
        {
            machine.washing = false;
            machine.progress = 0;
            machine.playCycleSound(level, pos);
        }
        machine.setChanged();
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }

    private void playCycleSound(Level level, BlockPos pos)
    {
        String id = BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath();
        String sound = id.contains("dishwasher") ? "dishwasher" : "washing_machine";
        level.playSound(null, pos, com.mrcrayfish.furniture.sound.FurnitureSounds.get(sound), SoundSource.BLOCKS, 0.6F, 1.0F);
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.putInt("Progress", this.progress);
        output.putInt("TimeRemaining", this.timeRemaining);
        output.putBoolean("Washing", this.washing);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.progress = input.getIntOr("Progress", 0);
        this.timeRemaining = input.getIntOr("TimeRemaining", 0);
        this.washing = input.getBooleanOr("Washing", false);
    }
}