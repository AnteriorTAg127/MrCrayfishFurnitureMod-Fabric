package com.mrcrayfish.furniture.storage;

import com.mrcrayfish.furniture.FurnitureMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Registers the block entity type shared by every storage furniture block.
 */
public final class FurnitureBlockEntities
{
    private static BlockEntityType<StorageBlockEntity> storage;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.ToasterBlockEntity> toaster;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity> lightSwitch;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.OvenBlockEntity> oven;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.WashBlockEntity> wash;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.StereoBlockEntity> stereo;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.BlenderBlockEntity> blender;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.TvBlockEntity> tv;
    private static BlockEntityType<com.mrcrayfish.furniture.appliance.ItemDisplayBlockEntity> display;

    public static void register(Iterable<Block> storageBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        storageBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "storage");
        storage = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(StorageBlockEntity::create, validBlocks));
    }

    /** Registers the toaster block entity type for the blocks that were passed in. */
    /** Registers the shared washing machine and dishwasher block entity type. */
    public static void registerWash(Iterable<Block> washBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        washBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "wash");
        wash = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>((pos, state) -> new com.mrcrayfish.furniture.appliance.WashBlockEntity(washType(), pos, state,
                        state.getBlock() instanceof com.mrcrayfish.furniture.appliance.WashBlock washBlock ? washBlock.slots() : 7), validBlocks));
    }

    /** Registers the single slot display block entity used by plates and cups. */
    public static void registerDisplay(Iterable<Block> displayBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        displayBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "display");
        display = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(com.mrcrayfish.furniture.appliance.ItemDisplayBlockEntity::new, validBlocks));
    }

    public static void registerToaster(Iterable<Block> toasterBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        toasterBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "toaster");
        toaster = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>((pos, state) -> new com.mrcrayfish.furniture.appliance.ToasterBlockEntity(toasterType(), pos, state), validBlocks));
    }

    /** Registers the light switch block entity type for the switch blocks that were passed in. */
    public static void registerLightSwitch(Iterable<Block> switchBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        switchBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "light_switch");
        lightSwitch = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>((pos, state) -> new com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity(lightSwitchType(), pos, state), validBlocks));
    }

    /** Registers the oven block entity type for the blocks that were passed in. */
    public static void registerOven(Iterable<Block> ovenBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        ovenBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "oven");
        oven = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>((pos, state) -> new com.mrcrayfish.furniture.appliance.OvenBlockEntity(pos, state), validBlocks));
    }

    public static void registerStereo(Iterable<Block> stereoBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        stereoBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "stereo");
        stereo = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(com.mrcrayfish.furniture.appliance.StereoBlockEntity::new, validBlocks));
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.StereoBlockEntity> stereoType()
    {
        if(stereo == null)
        {
            throw new IllegalStateException("The stereo block entity type is not registered yet");
        }
        return stereo;
    }

    public static void registerBlender(Iterable<Block> blenderBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        blenderBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "blender");
        blender = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(com.mrcrayfish.furniture.appliance.BlenderBlockEntity::new, validBlocks));
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.BlenderBlockEntity> blenderType()
    {
        if(blender == null)
        {
            throw new IllegalStateException("The blender block entity type is not registered yet");
        }
        return blender;
    }

    public static void registerTv(Iterable<Block> tvBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        tvBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "tv");
        tv = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(com.mrcrayfish.furniture.appliance.TvBlockEntity::new, validBlocks));
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.TvBlockEntity> tvType()
    {
        if(tv == null)
        {
            throw new IllegalStateException("The television block entity type is not registered yet");
        }
        return tv;
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.WashBlockEntity> washType()
    {
        if(wash == null)
        {
            throw new IllegalStateException("The wash block entity type is not registered yet");
        }
        return wash;
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.OvenBlockEntity> ovenType()
    {
        if(oven == null)
        {
            throw new IllegalStateException("Oven block entity type has not been registered yet");
        }
        return oven;
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity> lightSwitchType()
    {
        if(lightSwitch == null)
        {
            throw new IllegalStateException("Light switch block entity type has not been registered yet");
        }
        return lightSwitch;
    }

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.ToasterBlockEntity> toasterType()
    {
        if(toaster == null)
        {
            throw new IllegalStateException("Toaster block entity type has not been registered yet");
        }
        return toaster;
    }

    public static BlockEntityType<StorageBlockEntity> storageType()
    {
        if(storage == null)
        {
            throw new IllegalStateException("Storage block entity type has not been registered yet");
        }
        return storage;
    }

    private FurnitureBlockEntities() {}

    public static BlockEntityType<com.mrcrayfish.furniture.appliance.ItemDisplayBlockEntity> displayType()
    {
        if(display == null)
        {
            throw new IllegalStateException("The furniture block entities have not been registered yet");
        }
        return display;
    }
}
