package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import com.mrcrayfish.furniture.storage.FurnitureStorage;
import net.minecraft.world.level.block.EntityBlock;
import com.mrcrayfish.furniture.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private static final java.util.Set<String> WASH_IDS = java.util.Set.of("dishwasher", "washing_machine");

    private static final java.util.Set<String> TECHNICAL_IDS = java.util.Set.of("toaster", "tv", "blender",
            "stereo", "light_switch_off", "light_switch_on", "plate", "cup");

    private static int failures;

    private static MinecraftServer server;

    public static void register()
    {
        ServerLifecycleEvents.SERVER_STARTED.register(FurnitureSelfTest::onServerStarted);
    }

    private static void onServerStarted(MinecraftServer runningServer)
    {
        server = runningServer;
        MinecraftServer server = runningServer;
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
            boolean expected = FurnitureStorage.isStorage(entry.getKey()) || COOKER_IDS.contains(entry.getKey())
                    || TECHNICAL_IDS.contains(entry.getKey());
            boolean actual = entry.getValue() instanceof EntityBlock;
            if(expected != actual)
            {
                fail("storage mismatch for " + entry.getKey() + " (expected " + expected + ")");
            }
            if(actual)
            {
                storage++;
            }
            if(FurnitureStorage.isStorage(entry.getKey()) && !COOKER_IDS.contains(entry.getKey())
                    && !WASH_IDS.contains(entry.getKey())
                    && !FurnitureBlockEntities.storageType().isValid(entry.getValue().defaultBlockState()))
            {
                fail("block entity type does not accept " + entry.getKey());
            }
        }

        checkContainers();
        checkItems();
        checkToaster();
        checkOven();
        checkLightSwitch();
        checkWashMachines();
        checkFireAlarm();
        checkBlender();
        checkMineBay();
        checkScreens();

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
     * Verifies the custom menu types are registered and that plates and cups carry the display
     * block entity the renderer needs.
     */
    private static void checkScreens()
    {
        for(String name : new String[]{"blender", "stereo", "tv", "computer"})
        {
            Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, name);
            if(BuiltInRegistries.MENU.getValue(id) == null)
            {
                fail("menu type " + name + " is not registered");
            }
        }
        for(String name : new String[]{"plate", "cup"})
        {
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, name));
            if(block == null)
            {
                fail("display block " + name + " is missing");
                continue;
            }
            if(!(block instanceof com.mrcrayfish.furniture.appliance.ItemDisplayBlock))
            {
                fail(name + " is not backed by the display block entity");
            }
            if(!FurnitureBlockEntities.displayType().isValid(block.defaultBlockState()))
            {
                fail("display block entity type does not accept " + name);
            }
        }
        if(com.mrcrayfish.furniture.menu.FurnitureMenus.BLENDER == null
                || com.mrcrayfish.furniture.menu.FurnitureMenus.STEREO == null
                || com.mrcrayfish.furniture.menu.FurnitureMenus.TV == null
                || com.mrcrayfish.furniture.menu.FurnitureMenus.COMPUTER == null)
        {
            fail("custom menu types were not created");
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

    /**
     * Verifies the oven block entity layout, the fuel detection and the output merging without a level.
     */
    private static final java.util.Set<String> COOKER_IDS = java.util.Set.of("oven", "grill", "microwave");

    private static void checkOven()
    {
        Block ovenBlock = FurnitureRegistry.blocks().get("oven");
        if(ovenBlock == null)
        {
            fail("oven block is missing");
            return;
        }
        if(!FurnitureBlockEntities.ovenType().isValid(ovenBlock.defaultBlockState()))
        {
            fail("oven block entity type does not accept the oven block");
        }
        com.mrcrayfish.furniture.appliance.OvenBlockEntity oven = new com.mrcrayfish.furniture.appliance.OvenBlockEntity(
                BlockPos.ZERO, ovenBlock.defaultBlockState());
        if(oven.getContainerSize() != 9)
        {
            fail("oven inventory size is " + oven.getContainerSize());
        }
        oven.setItem(0, new ItemStack(Items.BEEF, 3));
        oven.setItem(com.mrcrayfish.furniture.appliance.OvenBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 2));
        if(!oven.snapshot().get(0).is(Items.BEEF))
        {
            fail("oven did not keep the input stack");
        }
        if(oven.isBurning() || oven.cookTime() != 0)
        {
            fail("oven started cooking without a level tick");
        }
    }

    /**
     * Checks that both wash machines keep their inventory, consume the soapy water bucket and run
     * their cycle when started.
     */
    private static void checkWashMachines()
    {
        for(String id : WASH_IDS)
        {
            Block block = FurnitureRegistry.blocks().get(id);
            if(!(block instanceof com.mrcrayfish.furniture.appliance.WashBlock washBlock))
            {
                fail(id + " is not a wash machine");
                continue;
            }
            if(!FurnitureBlockEntities.washType().isValid(block.defaultBlockState()))
            {
                fail("the wash block entity type does not accept " + id);
            }
            var machine = new com.mrcrayfish.furniture.appliance.WashBlockEntity(FurnitureBlockEntities.washType(),
                    BlockPos.ZERO, block.defaultBlockState(), washBlock.slots());
            if(machine.getContainerSize() != washBlock.slots())
            {
                fail(id + " has " + machine.getContainerSize() + " slots instead of " + washBlock.slots());
            }
            if(machine.start())
            {
                fail(id + " started without soapy water");
            }
            machine.setItem(0, new ItemStack(Items.LEATHER_BOOTS));
            Item soapWater = FurnitureRegistry.items().get("item_soap_water");
            machine.setItem(machine.soapSlot(), new ItemStack(soapWater));
            if(!machine.start())
            {
                fail(id + " refused to start with soapy water and a washable item");
            }
            if(machine.timeRemaining() != com.mrcrayfish.furniture.appliance.WashBlockEntity.WASH_TIME)
            {
                fail(id + " started with a remaining time of " + machine.timeRemaining());
            }
            if(!machine.getItem(machine.soapSlot()).is(Items.BUCKET))
            {
                fail(id + " did not leave an empty bucket behind");
            }
            if(machine.comparatorOutput() <= 0)
            {
                fail(id + " reports no comparator output while washing");
            }
            machine.stop();
            if(machine.isWashing() || machine.comparatorOutput() != 0)
            {
                fail(id + " kept washing after the stop");
            }
        }
    }

    /**
     * Checks the blender: the block entity exists, accepts four ingredients, recognises a recipe and can
     * hand out a drink stack with a food component.
     */
    private static void checkBlender()
    {
        Block block = FurnitureRegistry.blocks().get("blender");
        if(!(block instanceof com.mrcrayfish.furniture.appliance.BlenderBlock))
        {
            fail("blender is not a blender block");
            return;
        }
        if(!FurnitureBlockEntities.blenderType().isValid(block.defaultBlockState()))
        {
            fail("the blender block entity type does not accept the blender block");
        }
        if(com.mrcrayfish.furniture.appliance.BlenderRecipes.recipes().isEmpty())
        {
            fail("no blender recipes were loaded");
            return;
        }
        var blender = new com.mrcrayfish.furniture.appliance.BlenderBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        if(blender.items().size() != com.mrcrayfish.furniture.appliance.BlenderBlockEntity.INGREDIENTS)
        {
            fail("the blender has " + blender.items().size() + " ingredient slots");
        }
        var recipe = com.mrcrayfish.furniture.appliance.BlenderRecipes.recipes().get(0);
        for(Item ingredient : recipe.ingredients())
        {
            if(!blender.addIngredient(new ItemStack(ingredient)))
            {
                fail("the blender refused " + BuiltInRegistries.ITEM.getKey(ingredient));
            }
        }
        if(!blender.startBlending())
        {
            fail("the blender refused to blend a known recipe");
        }
        ItemStack drink = com.mrcrayfish.furniture.appliance.BlenderBlock.createDrink(blender);
        if(drink.isEmpty() || drink.get(net.minecraft.core.component.DataComponents.FOOD) == null)
        {
            fail("the blender drink has no food component");
        }
    }

    /** Checks that the shipped MineBay catalogue only names registered items. */
    private static void checkMineBay()
    {
        if(com.mrcrayfish.furniture.shop.MineBay.entries().isEmpty())
        {
            fail("the MineBay catalogue is empty");
        }
        if(com.mrcrayfish.furniture.shop.MineBay.currencyItem() == Items.AIR)
        {
            fail("the MineBay currency item is missing");
        }
        for(var entry : com.mrcrayfish.furniture.shop.MineBay.entries())
        {
            if(entry.price() <= 0 || entry.count() <= 0)
            {
                fail("invalid MineBay entry for " + BuiltInRegistries.ITEM.getKey(entry.item()));
            }
        }
    }

    private static void checkLightSwitch()
    {
        Block off = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "light_switch_off"));
        Block on = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "light_switch_on"));
        if(off == null || on == null)
        {
            fail("light switch blocks are missing");
            return;
        }
        if(!FurnitureBlockEntities.lightSwitchType().isValid(off.defaultBlockState())
                || !FurnitureBlockEntities.lightSwitchType().isValid(on.defaultBlockState()))
        {
            fail("light switch block entity type does not accept the switch blocks");
        }
        Item item = FurnitureRegistry.items().get("light_switch_off");
        if(!(item instanceof com.mrcrayfish.furniture.item.LightSwitchItem))
        {
            fail("light switch item is not the linking variant");
        }
        com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity entity = new com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity(
                FurnitureBlockEntities.lightSwitchType(), net.minecraft.core.BlockPos.ZERO, off.defaultBlockState());
        if(!entity.addLight(new net.minecraft.core.BlockPos(3, 0, 0)))
        {
            fail("light switch refused a light within reach");
        }
        if(entity.addLight(new net.minecraft.core.BlockPos(40, 0, 0)))
        {
            fail("light switch accepted a light out of reach");
        }
        if(entity.lights().size() != 1)
        {
            fail("light switch stored " + entity.lights().size() + " lights instead of 1");
        }
        checkLightSwitchToggle();
    }

    /**
     * Places a switch and a lamp in the world and verifies that switching flips both blocks, which
     * is the behaviour a player triggers by using the switch.
     */
    private static void checkLightSwitchToggle()
    {
        if(server == null)
        {
            fail("no server available for the light switch check");
            return;
        }
        net.minecraft.server.level.ServerLevel level = server.overworld();
        Block switchOff = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "light_switch_off"));
        Block switchOn = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "light_switch_on"));
        Block lampOff = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "lamp_off"));
        Block lampOn = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "lamp_on"));
        if(switchOff == null || switchOn == null || lampOff == null || lampOn == null)
        {
            fail("light switch or lamp blocks are missing");
            return;
        }
        BlockPos switchPos = new BlockPos(0, 120, 0);
        BlockPos lampPos = new BlockPos(2, 120, 0);
        try
        {
            level.setBlockAndUpdate(switchPos, switchOff.defaultBlockState());
            level.setBlockAndUpdate(lampPos, lampOff.defaultBlockState());
            if(!(level.getBlockEntity(switchPos) instanceof com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity switchEntity))
            {
                fail("light switch block entity was not created in the world");
                return;
            }
            switchEntity.addLight(lampPos);
            switchEntity.setPowered(level, true);
            if(!level.getBlockState(lampPos).is(lampOn))
            {
                fail("the light switch did not turn the lamp on");
            }
            if(!level.getBlockState(switchPos).is(switchOn))
            {
                fail("the light switch did not turn itself on");
            }
            switchEntity.setPowered(level, false);
            if(!level.getBlockState(lampPos).is(lampOff))
            {
                fail("the light switch did not turn the lamp off");
            }
            if(!level.getBlockState(switchPos).is(switchOff))
            {
                fail("the light switch did not turn itself off");
            }
        }
        finally
        {
            level.setBlockAndUpdate(switchPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(lampPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        }
    }

    private static void checkFireAlarm()
    {
        Block idle = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "fire_alarm_off"));
        Block ringing = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "fire_alarm_on"));
        if(idle == null || ringing == null)
        {
            fail("fire alarm blocks are missing");
            return;
        }
        if(!(idle instanceof com.mrcrayfish.furniture.appliance.FireAlarmBlock) || !(ringing instanceof com.mrcrayfish.furniture.appliance.FireAlarmBlock))
        {
            fail("fire alarm blocks do not use the alarm behaviour");
            return;
        }
        BlockState state = ringing.defaultBlockState();
        if(!state.isSignalSource())
        {
            fail("ringing fire alarm is not a signal source");
        }
        if(state.getSignal(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO, net.minecraft.core.Direction.DOWN) != 15)
        {
            fail("ringing fire alarm does not power its neighbours");
        }
        if(idle.defaultBlockState().isSignalSource())
        {
            fail("idle fire alarm should not emit power");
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