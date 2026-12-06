package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.FurnitureMod;
import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fire alarm that watches a 9x9x9 area for fire and starts ringing when it finds some. The ringing
 * variant repeats its siren every 34 ticks and powers the block below while it is active, matching
 * the 1.12.2 implementation.
 */
public class FireAlarmBlock extends InteractiveFurnitureBlock
{
    private static final int SCAN_RADIUS = 4;
    private static final int RING_INTERVAL = 34;

    private final boolean ringing;

    public FireAlarmBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
        this.ringing = definition.id().endsWith("_on");
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston)
    {
        if(level instanceof ServerLevel serverLevel)
        {
            serverLevel.scheduleTick(pos, this, this.ringing ? RING_INTERVAL : 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
    {
        if(this.ringing)
        {
            level.playSound(null, pos, FurnitureSounds.get("fire_alarm"), SoundSource.BLOCKS, 5.0F, 1.0F);
            level.scheduleTick(pos, this, RING_INTERVAL);
            return;
        }
        if(hasFireNearby(level, pos))
        {
            level.playSound(null, pos, FurnitureSounds.get("fire_alarm"), SoundSource.BLOCKS, 5.0F, 1.0F);
            Block active = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "fire_alarm_on"));
            if(active != null && active != Blocks.AIR)
            {
                level.setBlock(pos, FurnitureBlock.copyPropertyValues(state, active.defaultBlockState()), Block.UPDATE_ALL);
            }
            return;
        }
        level.scheduleTick(pos, this, 1);
    }

    private static boolean hasFireNearby(ServerLevel level, BlockPos pos)
    {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for(int x = -SCAN_RADIUS; x <= SCAN_RADIUS; x++)
        {
            for(int y = -SCAN_RADIUS; y <= SCAN_RADIUS; y++)
            {
                for(int z = -SCAN_RADIUS; z <= SCAN_RADIUS; z++)
                {
                    if(level.getBlockState(cursor.setWithOffset(pos, x, y, z)).is(Blocks.FIRE))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected boolean isSignalSource(BlockState state)
    {
        return this.ringing;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
    {
        // The 1.12.2 alarm only answered for the downward face, which made a lamp below it impossible
        // to power because the queried direction is the face the neighbour sits on. Emitting in every
        // direction keeps the alarm useful as a redstone source.
        return this.ringing ? 15 : 0;
    }
}