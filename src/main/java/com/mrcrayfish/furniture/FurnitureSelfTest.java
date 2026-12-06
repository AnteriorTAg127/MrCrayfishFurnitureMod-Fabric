package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import com.mrcrayfish.furniture.storage.FurnitureStorage;
import net.minecraft.world.level.block.EntityBlock;
import com.mrcrayfish.furniture.storage.StorageBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.Map;

/**
 * Runtime sanity check executed once a server finished starting. It verifies that the data driven
 * content produced by the converters is actually registered and consistent.
 */
public final class FurnitureSelfTest
{
    private static int failures;

    public static void register()
    {
        ServerLifecycleEvents.SERVER_STARTED.register(FurnitureSelfTest::onServerStarted);
    }

    private static void onServerStarted(MinecraftServer server)
    {
        failures = 0;
        int states = 0;
        int emptyShapes = 0;
        int recipes = server.getRecipeManager().getRecipes().size();
        var lootTables = server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE);

        for(var entry : FurnitureRegistry.blocks().entrySet())
        {
            String id = entry.getKey();
            Block block = entry.getValue();
            var possibleStates = block.getStateDefinition().getPossibleStates();
            states += possibleStates.size();
            if(possibleStates.isEmpty())
            {
                fail("block " + id + " has no states");
            }
            for(BlockState state : possibleStates)
            {
                if(state.getBlock() != block)
                {
                    fail("state of " + id + " points at another block");
                    break;
                }
            }
            if(block instanceof FurnitureBlock furniture)
            {
                if(furniture.shapes().size() != possibleStates.size())
                {
                    fail("block " + id + " has " + furniture.shapes().size() + " cached shapes for "
                            + possibleStates.size() + " states");
                }
                emptyShapes += (int) possibleStates.stream()
                        .filter(state -> furniture.shapes().get(state) == null || furniture.shapes().get(state).isEmpty())
                        .count();
            }
            if(!FurnitureRegistry.items().containsKey(id))
            {
                fail("no item for block " + id);
            }
            if(lootTables != null && lootTables.get(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "blocks/" + id))).isEmpty())
            {
                fail("no loot table for block " + id);
            }
        }

        for(String id : FurnitureRegistry.items().keySet())
        {
            Identifier identifier = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, id);
            if(BuiltInRegistries.ITEM.getValue(identifier) == null)
            {
                fail("item " + id + " is not registered");
            }
        }

        if(recipes < 400)
        {
            fail("only " + recipes + " recipes were loaded");
        }

        int storage = 0;
        for(Map.Entry<String, Block> entry : FurnitureRegistry.blocks().entrySet())
        {
            boolean expected = FurnitureStorage.isStorage(entry.getKey()) || entry.getKey().equals("toaster");
            boolean actual = entry.getValue() instanceof EntityBlock;
            if(expected != actual)
            {
                fail("storage mismatch for " + entry.getKey() + " (expected " + expected + ")");
            }
            if(actual)
            {
                storage++;
            }
            if(FurnitureStorage.isStorage(entry.getKey()) && !FurnitureBlockEntities.storageType().isValid(entry.getValue().defaultBlockState()))
            {
                fail("block entity type does not accept " + entry.getKey());
            }
        }

        checkContainers();
        checkItems();
        checkToaster();

        int seats = 0;
        for(String id : FurnitureRegistry.blocks().keySet())
        {
            if(InteractiveFurnitureBlock.isSeat(id))
            {
                seats++;
            }
        }

        if(failures == 0)
        {
            FurnitureMod.LOGGER.info("Self test passed: {} blocks, {} states ({} with an empty collision shape), {} items, {} recipes, {} seat blocks",
                    FurnitureRegistry.blocks().size(), states, emptyShapes, FurnitureRegistry.items().size(), recipes, seats);
            FurnitureMod.LOGGER.info("Self test storage: {} container blocks backed by block entity type {}", storage,
                    BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(FurnitureBlockEntities.storageType()));
        }
        else
        {
            FurnitureMod.LOGGER.error("Self test reported {} problem(s)", failures);
        }
    }

    /**
     * Exercises the generic storage block entity without a level: slot writes, partial removal,
     * clearing and stack size clamping.
     */
    private static void checkContainers()
    {
        Block cabinet = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "cabinet_oak"));
        Block fridge = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "fridge"));
        if(cabinet == null || fridge == null)
        {
            fail("storage test blocks are missing");
            return;
        }
        StorageBlockEntity storage = new StorageBlockEntity(FurnitureBlockEntities.storageType(),
                net.minecraft.core.BlockPos.ZERO, cabinet.defaultBlockState(), 27);
        if(storage.getContainerSize() != 27 || !storage.isEmpty())
        {
            fail("fresh storage container is not empty with 27 slots");
        }
        storage.setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, 64));
        if(storage.getItem(3).getCount() != 64)
        {
            fail("storage container did not keep the inserted stack");
        }
        net.minecraft.world.item.ItemStack removed = storage.removeItem(3, 24);
        if(removed.getCount() != 24 || storage.getItem(3).getCount() != 40)
        {
            fail("storage container split stacks incorrectly");
        }
        storage.setItem(4, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 100));
        if(storage.getItem(4).getCount() > storage.getMaxStackSize())
        {
            fail("storage container did not clamp the stack size");
        }
        storage.clearContent();
        if(!storage.isEmpty())
        {
            fail("storage container did not clear its content");
        }
    }

    /**
     * Verifies the item factory produced the expected item classes and data components.
     */
    private static void checkItems()
    {
        Item hammer = FurnitureRegistry.items().get("item_hammer");
        if(!(hammer instanceof com.mrcrayfish.furniture.item.HammerItem))
        {
            fail("item_hammer is not a HammerItem");
        }
        if(!new net.minecraft.world.item.ItemStack(hammer).isDamageableItem())
        {
            fail("item_hammer is not damageable");
        }
        for(String food : new String[]{"item_toast", "item_flesh_cooked", "item_kebab_cooked", "item_sausage_cooked"})
        {
            Item item = FurnitureRegistry.items().get(food);
            if(item == null || new net.minecraft.world.item.ItemStack(item).get(net.minecraft.core.component.DataComponents.FOOD) == null)
            {
                fail("food component missing on " + food);
            }
        }
        Item drink = FurnitureRegistry.items().get("item_drink");
        if(drink == null || new net.minecraft.world.item.ItemStack(drink).get(net.minecraft.core.component.DataComponents.CONSUMABLE) == null)
        {
            fail("item_drink is not consumable");
        }
    }

    /**
     * Verifies the toaster block entity type accepts the toaster block and toasts a bread slice.
     */
    private static void checkToaster()
    {
        Block toasterBlock = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "toaster"));
        if(toasterBlock == null || !(toasterBlock instanceof EntityBlock))
        {
            fail("toaster block is missing its block entity");
            return;
        }
        if(!com.mrcrayfish.furniture.storage.FurnitureBlockEntities.toasterType().isValid(toasterBlock.defaultBlockState()))
        {
            fail("toaster block entity type does not accept the toaster block");
        }
        com.mrcrayfish.furniture.appliance.ToasterBlockEntity toaster = new com.mrcrayfish.furniture.appliance.ToasterBlockEntity(
                com.mrcrayfish.furniture.storage.FurnitureBlockEntities.toasterType(), net.minecraft.core.BlockPos.ZERO, toasterBlock.defaultBlockState());
        Item bread = FurnitureRegistry.items().get("item_bread_slice");
        if(toaster.getContainerSize() != 2 || !toaster.addSlice(new net.minecraft.world.item.ItemStack(bread, 1)))
        {
            fail("toaster does not accept a bread slice");
        }
        if(toaster.isToasting())
        {
            fail("toaster started toasting without being asked to");
        }
        toaster.startToasting();
        if(!toaster.isToasting() || toaster.comparatorOutput() != 1)
        {
            fail("toaster did not enter the toasting state");
        }
        net.minecraft.world.item.ItemStack removed = toaster.removeSlice();
        if(removed.isEmpty() || removed.getItem() != bread)
        {
            fail("toaster did not return the inserted bread slice");
        }
    }

    private static void fail(String message)
    {
        failures++;
        if(failures <= 20)
        {
            FurnitureMod.LOGGER.error("Self test: {}", message);
        }
    }

    private FurnitureSelfTest() {}
}