package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.sound.FurnitureSounds;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.menu.BlenderMenu;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Blender block. Right-click with an ingredient to add it, right-click empty handed to take the last one
 * back, sneak-right-click to blend, right-click with a cup to fill it once a drink is ready.
 */
public class BlenderBlock extends InteractiveFurnitureBlock implements EntityBlock
{
    private static final Identifier DRINK_ID = Identifier.fromNamespaceAndPath("cfm", "item_drink");

    public BlenderBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    public static BlenderBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return com.mrcrayfish.furniture.block.FurnitureBlock.construct(definition, properties, BlenderBlock::new);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new BlenderBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if(level.isClientSide() || type != FurnitureBlockEntities.blenderType())
        {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> BlenderBlockEntity.tick(tickLevel, pos, tickState, (BlenderBlockEntity) blockEntity);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
    {
        if(!(level.getBlockEntity(pos) instanceof BlenderBlockEntity blender))
        {
            return InteractionResult.PASS;
        }
        if(blender.drinkCount() > 0)
        {
            if(isCup(stack))
            {
                if(!level.isClientSide())
                {
                    ItemStack drink = createDrink(blender);
                    if(!player.getAbilities().instabuild)
                    {
                        stack.shrink(1);
                    }
                    if(!player.getInventory().add(drink))
                    {
                        Vec3 centre = Vec3.atCenterOf(pos);
                        ItemEntity entity = new ItemEntity(level, centre.x, centre.y + 0.6, centre.z, drink);
                        entity.setDefaultPickUpDelay();
                        level.addFreshEntity(entity);
                    }
                    blender.takeDrink(player.getAbilities().instabuild);
                    level.playSound(null, pos, FurnitureSounds.get("blender"), SoundSource.BLOCKS, 0.3F, 1.4F);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if(blender.addIngredient(stack))
        {
            if(!player.getAbilities().instabuild)
            {
                stack.shrink(1);
            }
            level.playSound(null, pos, FurnitureSounds.get("knife_chop"), SoundSource.BLOCKS, 0.35F, 1.6F);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if(!(level.getBlockEntity(pos) instanceof BlenderBlockEntity blender))
        {
            return InteractionResult.PASS;
        }
        if(player.isSecondaryUseActive())
        {
            if(player instanceof ServerPlayer serverPlayer)
            {
                openMenu(serverPlayer, pos);
            }
            return InteractionResult.SUCCESS;
        }
        ItemStack removed = blender.removeIngredient();
        if(removed.isEmpty())
        {
            return InteractionResult.PASS;
        }
        if(!level.isClientSide())
        {
            if(!player.getInventory().add(removed))
            {
                Block.popResource(level, pos, removed);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens the blending screen; the block entity is found again from the menu's position. */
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
                return Component.translatable("gui.cfm.blender.title");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer)
            {
                return new BlenderMenu(containerId, inventory, pos);
            }
        });
    }

    /** Builds the finished drink: name, colour hint, lore and the recipe's healing value. */
    public static ItemStack createDrink(BlenderBlockEntity blender)
    {
        Item item = BuiltInRegistries.ITEM.getValue(DRINK_ID);
        ItemStack drink = item == null ? ItemStack.EMPTY : new ItemStack(item);
        if(drink.isEmpty())
        {
            return drink;
        }
        String name = blender.drinkName().isEmpty() ? "Smoothie" : blender.drinkName();
        drink.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(style -> style.withItalic(false)));
        drink.set(DataComponents.FOOD, new FoodProperties(blender.drinkHeal(), 0.3F, false));
        int colour = blender.drinkColour();
        drink.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(String.format("#%06X", colour & 0xFFFFFF))
                .withStyle(ChatFormatting.GRAY))));
        CustomData.update(DataComponents.CUSTOM_DATA, drink, tag -> tag.putInt("DrinkColour", colour));
        return drink;
    }

    private static boolean isCup(ItemStack stack)
    {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("cfm") && id.getPath().equals("item_cup");
    }

    @Override
    public void playToggleSound(Level level, BlockPos pos, BlockState state)
    {
        level.playSound(null, pos, FurnitureSounds.get("blender"), SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston)
    {
        if(level.getBlockEntity(pos) instanceof BlenderBlockEntity blender)
        {
            for(ItemStack stack : blender.items())
            {
                if(!stack.isEmpty())
                {
                    Block.popResource(level, pos, stack);
                }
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
        if(level.getBlockEntity(pos) instanceof BlenderBlockEntity blender)
        {
            return blender.drinkCount() > 0 ? 15 : blender.progress() * 14 / BlenderBlockEntity.BLEND_TIME;
        }
        return 0;
    }
}