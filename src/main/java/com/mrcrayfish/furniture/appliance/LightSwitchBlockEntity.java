package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.FurnitureMod;
import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;

/**
 * Remembers which lights a light switch controls. The positions are copied from the light switch
 * item when the block is placed, mirroring the 1.12.2 tile entity behaviour.
 */
public class LightSwitchBlockEntity extends BlockEntity
{
    /** The 1.12.2 item refused to link a light that is further than this away from the switch. */
    public static final int MAX_DISTANCE = 16;

    private final List<BlockPos> lights = new ArrayList<>();

    public LightSwitchBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state);
    }

    public List<BlockPos> lights()
    {
        return List.copyOf(this.lights);
    }

    public boolean addLight(BlockPos pos)
    {
        if(this.getBlockPos().distSqr(pos) > (double) (MAX_DISTANCE * MAX_DISTANCE))
        {
            return false;
        }
        if(!this.lights.contains(pos))
        {
            this.lights.add(pos);
            this.setChanged();
        }
        return true;
    }

    public void clearLights()
    {
        this.lights.clear();
        this.setChanged();
    }

    /**
     * Switches every linked light and the switch itself to the requested state.
     */
    public void setPowered(Level level, boolean powered)
    {
        for(BlockPos lightPos : List.copyOf(this.lights))
        {
            BlockState state = level.getBlockState(lightPos);
            String id = idOf(state.getBlock());
            String target = powered ? onVariant(id) : offVariant(id);
            if(target == null || target.equals(id))
            {
                continue;
            }
            Block block = block(target);
            if(block != null)
            {
                level.setBlock(lightPos, FurnitureBlock.copyPropertyValues(state, block.defaultBlockState()), Block.UPDATE_ALL);
            }
        }
        String ownTarget = powered ? "light_switch_on" : "light_switch_off";
        Block own = block(ownTarget);
        if(own != null)
        {
            level.setBlock(this.getBlockPos(), FurnitureBlock.copyPropertyValues(this.getBlockState(), own.defaultBlockState()), Block.UPDATE_ALL);
        }
    }

    private static String idOf(Block block)
    {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.getPath();
    }

    private static Block block(String path)
    {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, path));
        return block == null || block == net.minecraft.world.level.block.Blocks.AIR ? null : block;
    }

    private static String offVariant(String id)
    {
        if(id.endsWith("_on"))
        {
            return id.substring(0, id.length() - 3) + "_off";
        }
        return null;
    }

    private static String onVariant(String id)
    {
        if(id.endsWith("_off"))
        {
            return id.substring(0, id.length() - 4) + "_on";
        }
        return null;
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.store("Lights", Codec.LONG_STREAM, this.lights.stream().mapToLong(BlockPos::asLong));
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.lights.clear();
        input.read("Lights", Codec.LONG_STREAM)
                .map(stream -> stream.toArray())
                .ifPresent(array -> LongStream.of(array).forEach(value -> this.lights.add(BlockPos.of(value))));
    }
}