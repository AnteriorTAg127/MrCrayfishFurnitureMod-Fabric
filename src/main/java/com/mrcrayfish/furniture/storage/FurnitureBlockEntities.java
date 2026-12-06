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

    public static void register(Iterable<Block> storageBlocks)
    {
        Set<Block> validBlocks = new LinkedHashSet<>();
        storageBlocks.forEach(validBlocks::add);
        Identifier id = Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "storage");
        storage = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, id),
                new BlockEntityType<>(StorageBlockEntity::create, validBlocks));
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
}