package com.mrcrayfish.furniture.item;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The hammer rotates furniture. Furniture blocks expose their orientation through the
 * generic {@code facing} string property, so the hammer simply advances that property to the
 * next horizontal direction and lets the block state (and therefore the baked model) follow.
 */
public class HammerItem extends Item
{
    private static final Direction[] ORDER = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public HammerItem(Properties properties)
    {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if(!(state.getBlock() instanceof FurnitureBlock furniture))
        {
            return InteractionResult.PASS;
        }
        Property<?> property = furniture.property("facing");
        if(property == null)
        {
            return InteractionResult.PASS;
        }
        String current = FurnitureBlock.valueOf(state, "facing");
        Direction next = rotate(current);
        if(next == null)
        {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if(player != null && !level.isClientSide())
        {
            level.setBlock(pos, FurnitureBlock.withValue(state, property, next.getName()), 3);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.7F, 1.4F);
            if(!player.getAbilities().instabuild)
            {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static Direction rotate(String current)
    {
        if(current == null)
        {
            return null;
        }
        for(int i = 0; i < ORDER.length; i++)
        {
            if(ORDER[i].getName().equals(current))
            {
                return ORDER[(i + 1) % ORDER.length];
            }
        }
        return null;
    }
}