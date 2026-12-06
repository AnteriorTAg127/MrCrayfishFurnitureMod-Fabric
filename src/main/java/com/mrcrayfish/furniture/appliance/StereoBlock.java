package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.menu.StereoMenu;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Stereo block. Insert a music disc to play it, right-click again to stop and take the disc back.
 * The block also answers redstone comparators while a song is playing.
 */
public class StereoBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    public StereoBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static StereoBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return com.mrcrayfish.furniture.block.FurnitureBlock.construct(definition, properties, StereoBlock::new);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new StereoBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if(level.isClientSide() || type != FurnitureBlockEntities.stereoType())
        {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> StereoBlockEntity.tick(tickLevel, pos, tickState, (StereoBlockEntity) blockEntity);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
    {
        if(!(level.getBlockEntity(pos) instanceof StereoBlockEntity stereo))
        {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if(!stereo.record().isEmpty())
        {
            return this.eject(level, pos, player, hand, stereo);
        }
        if(!stereo.insert(stack))
        {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if(!player.getAbilities().instabuild)
        {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(player instanceof ServerPlayer serverPlayer)
        {
            openMenu(serverPlayer, pos);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens the stereo screen. */
    public static void openMenu(ServerPlayer player, BlockPos pos)
    {
        player.openMenu(new ExtendedMenuProvider<BlockPos>()
        {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer serverPlayer)
            {
                return pos;
            }

            @Override
            public Component getDisplayName()
            {
                return Component.translatable("gui.cfm.stereo.title");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer)
            {
                return new StereoMenu(containerId, inventory, pos);
            }
        });
    }

    private InteractionResult eject(Level level, BlockPos pos, Player player, InteractionHand hand, StereoBlockEntity stereo)
    {
        ItemStack record = stereo.eject();
        if(!level.isClientSide() && !record.isEmpty())
        {
            if(!player.getInventory().add(record))
            {
                Vec3 centre = Vec3.atCenterOf(pos).add(0.0, 0.6, 0.0);
                ItemEntity entity = new ItemEntity(level, centre.x, centre.y, centre.z, record);
                entity.setDefaultPickUpDelay();
                level.addFreshEntity(entity);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston)
    {
        if(level.getBlockEntity(pos) instanceof StereoBlockEntity stereo)
        {
            ItemStack record = stereo.eject();
            if(!record.isEmpty())
            {
                Block.popResource(level, pos, record);
            }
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
        return StereoBlockEntity.comparatorFor(level, pos);
    }
}