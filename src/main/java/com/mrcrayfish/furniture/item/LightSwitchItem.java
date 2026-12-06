package com.mrcrayfish.furniture.item;

import com.mrcrayfish.furniture.FurnitureMod;
import com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The light switch item links lights to the switch before it is placed, exactly like the 1.12.2 item:
 * right clicking a lamp with the switch stores its position in the item, and the position list is
 * copied into the block entity when the switch is placed. Sneak right clicking clears the list.
 */
public class LightSwitchItem extends BlockItem
{
    private static final String LIGHTS = "Lights";

    public LightSwitchItem(Block block, Properties properties)
    {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockState state = level.getBlockState(context.getClickedPos());
        if(context.getPlayer() != null && context.getPlayer().isShiftKeyDown() && isLight(state))
        {
            stack.remove(DataComponents.CUSTOM_DATA);
            return InteractionResult.SUCCESS;
        }
        if(isLight(state))
        {
            if(!level.isClientSide())
            {
                addLight(stack, context.getClickedPos());
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context)
    {
        InteractionResult result = super.place(context);
        if(result.consumesAction() && !context.getLevel().isClientSide())
        {
            BlockPos placed = findSwitch(context.getLevel(), context.getClickedPos(), context.getClickedFace());
            if(placed != null && context.getLevel().getBlockEntity(placed) instanceof LightSwitchBlockEntity entity)
            {
                for(long value : readLights(context.getItemInHand()))
                {
                    entity.addLight(BlockPos.of(value));
                }
            }
        }
        return result;
    }

    private static BlockPos findSwitch(Level level, BlockPos clicked, net.minecraft.core.Direction face)
    {
        if(level.getBlockEntity(clicked) instanceof LightSwitchBlockEntity)
        {
            return clicked;
        }
        BlockPos adjacent = clicked.relative(face);
        return level.getBlockEntity(adjacent) instanceof LightSwitchBlockEntity ? adjacent : null;
    }

    private static boolean isLight(BlockState state)
    {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if(id == null || !FurnitureMod.MOD_ID.equals(id.getNamespace()))
        {
            return false;
        }
        String path = id.getPath();
        return path.contains("lamp") || path.contains("light") && !path.startsWith("light_switch");
    }

    private static void addLight(ItemStack stack, BlockPos pos)
    {
        long[] current = readLights(stack);
        for(long value : current)
        {
            if(value == pos.asLong())
            {
                return;
            }
        }
        long[] updated = java.util.Arrays.copyOf(current, current.length + 1);
        updated[current.length] = pos.asLong();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.store(LIGHTS, Codec.LONG_STREAM, java.util.stream.LongStream.of(updated)));
    }

    private static long[] readLights(ItemStack stack)
    {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if(data == null)
        {
            return new long[0];
        }
        return data.copyTag().read(LIGHTS, Codec.LONG_STREAM).map(java.util.stream.LongStream::toArray).orElseGet(() -> new long[0]);
    }
}