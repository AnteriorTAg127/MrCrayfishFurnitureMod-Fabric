package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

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
        }
        else
        {
            FurnitureMod.LOGGER.error("Self test reported {} problem(s)", failures);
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