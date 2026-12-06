package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.block.FurnitureBlock;
import com.mrcrayfish.furniture.block.InteractiveFurnitureBlock;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.item.FurnitureItems;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import com.mrcrayfish.furniture.storage.FurnitureStorage;
import com.mrcrayfish.furniture.storage.StorageFurnitureBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FurnitureRegistry
{
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "furniture"));

    public static Map<String, Block> blocks()
    {
        return BLOCKS;
    }

    public static Map<String, Item> items()
    {
        return ITEMS;
    }

    public static void register(FurnitureData data)
    {
        List<Block> washBlocks = new ArrayList<>();
        List<Block> stereoBlocks = new ArrayList<>();
        List<Block> blenderBlocks = new ArrayList<>();
        List<Block> tvBlocks = new ArrayList<>();
        List<Block> displayBlocks = new ArrayList<>();
        for(Map.Entry<String, FurnitureData.BlockDefinition> entry : data.blocks().entrySet())
        {
            String id = entry.getKey();
            FurnitureData.BlockDefinition definition = entry.getValue();
            Identifier identifier = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, id);
            BlockBehaviour.Properties properties = createProperties(id)
                    .setId(ResourceKey.create(Registries.BLOCK, identifier));
            FurnitureBlock block;
            if(id.equals("dishwasher") || id.equals("washing_machine"))
            {
                block = com.mrcrayfish.furniture.appliance.WashBlock.create(definition, properties,
                        id.equals("washing_machine") ? 5 : 7);
                washBlocks.add(block);
            }
            else if(id.equals("toaster"))
            {
                block = FurnitureBlock.construct(definition, properties, com.mrcrayfish.furniture.appliance.ToasterBlock::new);
            }
            else if(id.equals("light_switch_off") || id.equals("light_switch_on"))
            {
                block = FurnitureBlock.construct(definition, properties, com.mrcrayfish.furniture.appliance.LightSwitchBlock::new);
            }
            else if(id.equals("fire_alarm_off") || id.equals("fire_alarm_on"))
            {
                block = FurnitureBlock.construct(definition, properties, com.mrcrayfish.furniture.appliance.FireAlarmBlock::new);
            }
            else if(id.equals("oven") || id.equals("grill") || id.equals("microwave"))
            {
                block = com.mrcrayfish.furniture.appliance.OvenBlock.create(definition, properties);
            }
            else if(id.equals("computer"))
            {
                block = com.mrcrayfish.furniture.appliance.ComputerBlock.create(definition, properties);
            }
            else if(id.equals("tv"))
            {
                block = com.mrcrayfish.furniture.appliance.TvBlock.create(definition, properties);
                tvBlocks.add(block);
            }
            else if(id.equals("blender"))
            {
                block = com.mrcrayfish.furniture.appliance.BlenderBlock.create(definition, properties);
                blenderBlocks.add(block);
            }
            else if(id.equals("plate") || id.equals("cup"))
            {
                block = com.mrcrayfish.furniture.appliance.ItemDisplayBlock.create(definition, properties);
                displayBlocks.add(block);
            }
            else if(id.equals("stereo"))
            {
                block = com.mrcrayfish.furniture.appliance.StereoBlock.create(definition, properties);
                stereoBlocks.add(block);
            }
            else if(FurnitureStorage.isStorage(id))
            {
                block = StorageFurnitureBlock.create(definition, properties, FurnitureStorage.rows(id));
            }
            else if(InteractiveFurnitureBlock.isInteractive(id))
            {
                block = InteractiveFurnitureBlock.create(definition, properties);
            }
            else
            {
                block = FurnitureBlock.create(definition, properties);
            }
            Registry.register(BuiltInRegistries.BLOCK, identifier, block);
            BLOCKS.put(id, block);
        }
        for(Map.Entry<String, Block> entry : BLOCKS.entrySet())
        {
            Identifier identifier = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, entry.getKey());
            if(!(entry.getValue() instanceof FurnitureBlock))
            {
                continue;
            }
            Item item = entry.getValue() instanceof FurnitureBlock && entry.getKey().equals("light_switch_off")
                    ? new com.mrcrayfish.furniture.item.LightSwitchItem(entry.getValue(), new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, identifier)))
                    : new BlockItem(entry.getValue(), new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, identifier)));
            Registry.register(BuiltInRegistries.ITEM, identifier, item);
            ITEMS.put(entry.getKey(), item);
        }
        for(String id : data.items())
        {
            if(ITEMS.containsKey(id))
            {
                continue;
            }
            Identifier identifier = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, id);
            Item.Properties properties = new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, identifier));
            Item item = FurnitureItems.create(id, properties, ITEMS.get("item_cup"));
            Registry.register(BuiltInRegistries.ITEM, identifier, item);
            ITEMS.put(id, item);
        }
        InteractiveFurnitureBlock.buildTogglePartners(BLOCKS.keySet());
        FurnitureBlockEntities.registerWash(washBlocks);
        FurnitureBlockEntities.registerStereo(stereoBlocks);
        FurnitureBlockEntities.registerBlender(blenderBlocks);
        FurnitureBlockEntities.registerTv(tvBlocks);
        FurnitureBlockEntities.registerDisplay(displayBlocks);
        FurnitureBlockEntities.registerToaster(BLOCKS.entrySet().stream()
                .filter(entry -> entry.getValue() instanceof com.mrcrayfish.furniture.appliance.ToasterBlock)
                .map(Map.Entry::getValue)
                .toList());
        FurnitureBlockEntities.registerLightSwitch(BLOCKS.entrySet().stream()
                .filter(entry -> entry.getKey().equals("light_switch_off") || entry.getKey().equals("light_switch_on"))
                .map(Map.Entry::getValue)
                .toList());
        FurnitureBlockEntities.registerOven(BLOCKS.entrySet().stream()
                .filter(entry -> entry.getValue() instanceof com.mrcrayfish.furniture.appliance.OvenBlock)
                .map(Map.Entry::getValue)
                .toList());
        FurnitureBlockEntities.register(BLOCKS.entrySet().stream()
                .filter(entry -> entry.getValue() instanceof StorageFurnitureBlock)
                .map(Map.Entry::getValue)
                .toList());
        BLOCKS.values().stream().filter(FurnitureBlock.class::isInstance)
                .map(FurnitureBlock.class::cast).forEach(FurnitureBlock::initializeShapes);
    }

    private static BlockBehaviour.Properties createProperties(String id)
    {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .strength(hardness(id), 6.0F)
                .sound(sound(id))
                .noOcclusion();
        int light = light(id);
        if(light > 0)
        {
            properties = properties.lightLevel(state -> light);
        }
        return properties;
    }

    private static float hardness(String id)
    {
        if(id.contains("glass") || id.contains("window") || id.contains("mirror"))
        {
            return 0.3F;
        }
        if(id.contains("stone") || id.contains("granite") || id.contains("diorite") || id.contains("andesite")
                || id.startsWith("counter") || id.contains("chimney") || id.contains("sink"))
        {
            return 1.5F;
        }
        if(id.contains("metal") || id.contains("fridge") || id.contains("freezer") || id.contains("oven")
                || id.contains("microwave") || id.contains("washing") || id.contains("dishwasher") || id.contains("iron"))
        {
            return 3.0F;
        }
        return 1.0F;
    }

    private static SoundType sound(String id)
    {
        if(id.contains("glass") || id.contains("window") || id.contains("mirror") || id.contains("tv") || id.contains("computer"))
        {
            return SoundType.GLASS;
        }
        if(id.contains("stone") || id.contains("granite") || id.contains("diorite") || id.contains("andesite")
                || id.startsWith("counter") || id.contains("chimney") || id.contains("bath") || id.contains("toilet")
                || id.contains("basin"))
        {
            return SoundType.STONE;
        }
        if(id.contains("fridge") || id.contains("freezer") || id.contains("oven") || id.contains("microwave")
                || id.contains("washing") || id.contains("dishwasher") || id.contains("metal") || id.contains("iron"))
        {
            return SoundType.METAL;
        }
        if(id.contains("couch") || id.contains("bed") || id.contains("carpet") || id.contains("door_mat"))
        {
            return SoundType.WOOL;
        }
        if(id.contains("hedge") || id.contains("tree") || id.contains("plant") || id.contains("wreath"))
        {
            return SoundType.GRASS;
        }
        return SoundType.WOOD;
    }

    private static int light(String id)
    {
        return switch(id)
        {
            case "lamp_on", "modern_light_on", "ceiling_light_on", "fire_pit_on", "fire_alarm_on" -> 15;
            case "candle" -> 12;
            case "fairy_light", "digital_clock", "range_hood_powered" -> 7;
            case "tree_top" -> 4;
            case "electric_fence", "fire_alarm_off" -> 3;
            default -> 0;
        };
    }

    public static List<ItemStack> tabItems()
    {
        List<ItemStack> stacks = new ArrayList<>();
        for(Item item : ITEMS.values())
        {
            stacks.add(new ItemStack(item));
        }
        return stacks;
    }

    private FurnitureRegistry() {}
}