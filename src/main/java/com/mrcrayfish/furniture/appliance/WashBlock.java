package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Washing machine and dishwasher. Right-click opens the inventory, sneak-right-click starts the
 * wash when the last slot holds a bucket of soapy water. A finished wash leaves the items in place,
 * matching the 1.12 behaviour where the actual cleaning comes from the recipe API.
 */
public class WashBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    private final int slots;

    public WashBlock(FurnitureData.BlockDefinition definition, Properties properties, int slots)
    {
        super(definition, properties);
        this.slots = slots;
    }

    public static WashBlock create(FurnitureData.BlockDefinition definition, Properties properties, int slots)
    {
        return com.mrcrayfish.furniture.block.FurnitureBlock.construct(definition, properties,
                (def, props) -> new WashBlock(def, props, slots));
    }

    public int slots()
    {
        return this.slots;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new WashBlockEntity(FurnitureBlockEntities.washType(), pos, state, this.slots);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if(level.isClientSide() || type != FurnitureBlockEntities.washType())
        {
            return null;
        }
        return (tickLevel, tickPos, tickState, entity) -> {
            if(entity instanceof WashBlockEntity machine)
            {
                WashBlockEntity.tick(tickLevel, tickPos, tickState, machine);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if(!(level.getBlockEntity(pos) instanceof WashBlockEntity machine))
        {
            return InteractionResult.PASS;
        }
        if(level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        if(player.isShiftKeyDown())
        {
            if(machine.isWashing())
            {
                machine.stop();
            }
            else if(machine.start())
            {
                level.playSound(null, pos, com.mrcrayfish.furniture.sound.FurnitureSounds.get("washing_machine"),
                        SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if(level instanceof ServerLevel serverLevel)
        {
            player.openMenu(new SimpleMenuProvider(machine::createMenu, machine.getDisplayName()));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston)
    {
        if(level.getBlockEntity(pos) instanceof WashBlockEntity machine)
        {
            net.minecraft.world.Containers.dropContents(level, pos, machine);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction)
    {
        return level.getBlockEntity(pos) instanceof WashBlockEntity machine ? machine.comparatorOutput() : 0;
    }

}