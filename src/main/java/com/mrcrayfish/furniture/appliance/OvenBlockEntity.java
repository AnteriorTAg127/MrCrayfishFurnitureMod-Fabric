package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import com.mrcrayfish.furniture.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Oven block entity. The oven keeps three input slots, one fuel slot and four output slots and cooks
 * any item the vanilla smelting recipe type accepts. Four copies of the port could have used a custom
 * recipe type, but reusing the vanilla one means datapacks and mods extend the oven for free.
 */
public class OvenBlockEntity extends StorageBlockEntity
{
    public static final int INPUT_SLOTS = 3;
    public static final int FUEL_SLOT = 3;
    public static final int OUTPUT_SLOT = 4;
    public static final int OUTPUT_SLOTS = 4;
    public static final int OVEN_COOK_TIME = 100;
    public static final int GRILL_COOK_TIME = 140;
    public static final int MICROWAVE_COOK_TIME = 40;
    private static final int SIZE = 9;

    private final int cookTimeTicks;
    private final boolean needsFuel;

    private int burnTime;
    private int burnDuration;
    private int cookTime;

    public OvenBlockEntity(BlockPos pos, BlockState state)
    {
        super(FurnitureBlockEntities.ovenType(), pos, state, SIZE);
        this.cookTimeTicks = cookTimeFor(state);
        this.needsFuel = needsFuel(state);
    }

    /**
     * The 1.12 oven, grill and microwave all cooked food; the port keeps one cooker block entity and
     * only varies the cooking time. The microwave heats without fuel, like the original.
     */
    public static int cookTimeFor(BlockState state)
    {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return switch(id)
        {
            case "grill" -> GRILL_COOK_TIME;
            case "microwave" -> MICROWAVE_COOK_TIME;
            default -> OVEN_COOK_TIME;
        };
    }

    public static boolean needsFuel(BlockState state)
    {
        return !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals("microwave");
    }

    public static void tick(Level level, BlockPos pos, BlockState state, OvenBlockEntity oven)
    {
        if(!(level instanceof ServerLevel serverLevel))
        {
            return;
        }

        boolean dirty = false;
        int inputSlot = oven.findCookableSlot(serverLevel);
        boolean cooking = inputSlot >= 0;

        if(oven.burnTime > 0)
        {
            oven.burnTime--;
            dirty = true;
        }
        else if(cooking && oven.needsFuel)
        {
            ItemStack fuel = oven.getItem(FUEL_SLOT);
            if(!fuel.isEmpty() && level.fuelValues().isFuel(fuel))
            {
                oven.burnDuration = Math.max(1, level.fuelValues().burnDuration(fuel));
                oven.burnTime = oven.burnDuration;
                fuel.shrink(1);
                dirty = true;
            }
        }

        if(!cooking || (oven.needsFuel && oven.burnTime <= 0))
        {
            if(oven.cookTime != 0)
            {
                oven.cookTime = 0;
                dirty = true;
            }
            if(dirty)
            {
                oven.setChanged();
            }
            return;
        }

        if(++oven.cookTime < oven.cookTimeTicks)
        {
            oven.setChanged();
            return;
        }

        ItemStack input = oven.getItem(inputSlot);
        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        SmeltingRecipe recipe = serverLevel.recipeAccess()
                .getRecipeFor(RecipeType.SMELTING, recipeInput, level)
                .map(holder -> holder.value())
                .orElse(null);
        if(recipe == null)
        {
            oven.cookTime = 0;
            oven.setChanged();
            return;
        }

        ItemStack result = recipe.assemble(recipeInput);
        if(!oven.storeOutput(result))
        {
            oven.cookTime = oven.cookTimeTicks - 1;
            oven.setChanged();
            return;
        }

        input.shrink(1);
        if(input.isEmpty())
        {
            oven.setItem(inputSlot, ItemStack.EMPTY);
        }
        oven.cookTime = 0;
        oven.setChanged();
    }

    /**
     * @return the first input slot holding an item that the vanilla smelting recipe type accepts
     */
    private int findCookableSlot(ServerLevel level)
    {
        for(int i = 0; i < INPUT_SLOTS; i++)
        {
            ItemStack stack = this.getItem(i);
            if(!stack.isEmpty() && level.recipeAccess()
                    .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level)
                    .isPresent())
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * Merges the cooked stack into the output area, falling back to a free output slot.
     */
    private boolean storeOutput(ItemStack result)
    {
        ItemStack remaining = result.copy();
        for(int i = OUTPUT_SLOT; i < OUTPUT_SLOT + OUTPUT_SLOTS; i++)
        {
            ItemStack existing = this.getItem(i);
            if(ItemStack.isSameItemSameComponents(existing, remaining))
            {
                int space = existing.getMaxStackSize() - existing.getCount();
                if(space > 0)
                {
                    int moved = Math.min(space, remaining.getCount());
                    existing.grow(moved);
                    remaining.shrink(moved);
                    this.setChanged();
                    if(remaining.isEmpty())
                    {
                        return true;
                    }
                }
            }
        }
        if(remaining.isEmpty())
        {
            return true;
        }
        for(int i = OUTPUT_SLOT; i < OUTPUT_SLOT + OUTPUT_SLOTS; i++)
        {
            if(this.getItem(i).isEmpty())
            {
                this.setItem(i, remaining);
                return true;
            }
        }
        return false;
    }

    public boolean isBurning()
    {
        return this.burnTime > 0;
    }

    public int burnTime()
    {
        return this.burnTime;
    }

    public int cookTime()
    {
        return this.cookTime;
    }

    public NonNullList<ItemStack> snapshot()
    {
        NonNullList<ItemStack> copy = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for(int i = 0; i < getContainerSize(); i++)
        {
            copy.set(i, this.getItem(i).copy());
        }
        return copy;
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.putInt("BurnTime", this.burnTime);
        output.putInt("BurnDuration", this.burnDuration);
        output.putInt("CookTime", this.cookTime);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.burnTime = input.getIntOr("BurnTime", 0);
        this.burnDuration = input.getIntOr("BurnDuration", 0);
        this.cookTime = input.getIntOr("CookTime", 0);
    }
}