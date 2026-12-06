package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.sound.FurnitureSounds;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * Blender block entity: four ingredient slots, a 200 tick blend, then up to six drinks.
 * Mirrors TileEntityBlender from 1.12 (progress, drinkCount, colour, name, heal).
 */
public class BlenderBlockEntity extends BlockEntity implements Container
{
    public static final int INGREDIENTS = 4;
    public static final int BLEND_TIME = 200;
    public static final int MAX_DRINKS = 6;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INGREDIENTS, ItemStack.EMPTY);
    private int progress;
    private boolean blending;
    private int drinkCount;
    private String drinkName = "";
    private int drinkColour = 0xFFFFFF;
    private int drinkHeal = 3;

    public BlenderBlockEntity(BlockPos pos, BlockState state)
    {
        super(FurnitureBlockEntities.blenderType(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BlenderBlockEntity blender)
    {
        if(level.isClientSide())
        {
            return;
        }
        if(blender.blending)
        {
            blender.progress++;
            if(blender.progress % 20 == 0)
            {
                level.playSound(null, pos, FurnitureSounds.get("blender"), SoundSource.BLOCKS, 0.4F, 1.0F);
            }
            if(blender.progress >= BLEND_TIME)
            {
                blender.finish();
            }
            blender.setChanged();
        }
    }

    private void finish()
    {
        BlenderRecipes.Recipe recipe = BlenderRecipes.find(this.ingredients());
        if(recipe == null)
        {
            this.blending = false;
            this.progress = 0;
            this.drinkCount = 0;
            return;
        }
        this.items.clear();
        this.progress = 0;
        this.blending = false;
        this.drinkCount = recipe.count();
        this.drinkName = recipe.name();
        this.drinkColour = recipe.colour();
        this.drinkHeal = recipe.heal();
        this.setChanged();
    }

    public NonNullList<ItemStack> items()
    {
        return this.items;
    }

    public List<ItemStack> ingredients()
    {
        List<ItemStack> list = new ArrayList<>();
        for(ItemStack stack : this.items)
        {
            if(!stack.isEmpty())
            {
                list.add(stack);
            }
        }
        return list;
    }

    public boolean isBlending()
    {
        return this.blending;
    }

    public int drinkCount()
    {
        return this.drinkCount;
    }

    public String drinkName()
    {
        return this.drinkName;
    }

    public int drinkColour()
    {
        return this.drinkColour;
    }

    public int drinkHeal()
    {
        return this.drinkHeal;
    }

    public int progress()
    {
        return this.progress;
    }

    public boolean addIngredient(ItemStack stack)
    {
        if(this.drinkCount > 0 || this.blending || this.items.stream().noneMatch(ItemStack::isEmpty))
        {
            return false;
        }
        for(int slot = 0; slot < this.items.size(); slot++)
        {
            if(this.items.get(slot).isEmpty())
            {
                this.items.set(slot, stack.copyWithCount(1));
                this.setChanged();
                return true;
            }
        }
        return false;
    }

    public ItemStack removeIngredient()
    {
        if(this.blending || this.drinkCount > 0)
        {
            return ItemStack.EMPTY;
        }
        for(int slot = this.items.size() - 1; slot >= 0; slot--)
        {
            ItemStack stack = this.items.get(slot);
            if(!stack.isEmpty())
            {
                this.items.set(slot, ItemStack.EMPTY);
                this.setChanged();
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public boolean startBlending()
    {
        if(this.blending || this.drinkCount > 0 || BlenderRecipes.find(this.ingredients()) == null)
        {
            return false;
        }
        this.blending = true;
        this.progress = 0;
        this.setChanged();
        return true;
    }

    public boolean takeDrink(boolean creative)
    {
        if(this.drinkCount <= 0)
        {
            return false;
        }
        if(!creative)
        {
            this.drinkCount--;
        }
        this.setChanged();
        return true;
    }

    /** Data slots shown by the blender screen: progress, finished drinks and whether it is running. */
    public ContainerData progressData()
    {
        return DATA;
    }

    private final ContainerData DATA = new ContainerData()
    {
        @Override
        public int get(int index)
        {
            return switch(index)
            {
                case 0 -> BlenderBlockEntity.this.progress;
                case 1 -> BlenderBlockEntity.this.drinkCount;
                case 2 -> BlenderBlockEntity.this.blending ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount()
        {
            return 3;
        }
    };

    @Override
    public int getContainerSize()
    {
        return INGREDIENTS;
    }

    @Override
    public boolean isEmpty()
    {
        for(ItemStack stack : this.items)
        {
            if(!stack.isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot)
    {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount)
    {
        ItemStack stack = this.items.get(slot);
        if(stack.isEmpty() || amount <= 0)
        {
            return ItemStack.EMPTY;
        }
        ItemStack split = stack.split(amount);
        this.setChanged();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot)
    {
        ItemStack stack = this.items.get(slot);
        this.items.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack)
    {
        this.items.set(slot, stack);
        if(stack.getCount() > this.getMaxStackSize())
        {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public void clearContent()
    {
        for(int slot = 0; slot < this.items.size(); slot++)
        {
            this.items.set(slot, ItemStack.EMPTY);
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public int getMaxStackSize()
    {
        return 64;
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        for(int slot = 0; slot < this.items.size(); slot++)
        {
            output.store("Item" + slot, ItemStack.OPTIONAL_CODEC, this.items.get(slot));
        }
        output.putInt("Progress", this.progress);
        output.putBoolean("Blending", this.blending);
        output.putInt("DrinkCount", this.drinkCount);
        output.putString("DrinkName", this.drinkName);
        output.putInt("DrinkColour", this.drinkColour);
        output.putInt("DrinkHeal", this.drinkHeal);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        for(int slot = 0; slot < this.items.size(); slot++)
        {
            this.items.set(slot, input.read("Item" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.progress = input.getIntOr("Progress", 0);
        this.blending = input.getBooleanOr("Blending", false);
        this.drinkCount = input.getIntOr("DrinkCount", 0);
        this.drinkName = input.getStringOr("DrinkName", "");
        this.drinkColour = input.getIntOr("DrinkColour", 0xFFFFFF);
        this.drinkHeal = input.getIntOr("DrinkHeal", 3);
    }
}