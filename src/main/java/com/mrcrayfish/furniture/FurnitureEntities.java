package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.entity.SeatEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class FurnitureEntities
{
    public static final ResourceKey<EntityType<?>> SEAT_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, "seat"));

    public static final EntityType<SeatEntity> SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEAT_KEY,
            EntityType.Builder.of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.0F, 0.0F)
                    .clientTrackingRange(4)
                    .build(SEAT_KEY));

    /** Forces initialisation of the entity type (registration happens in the static initialiser). */
    public static void init() {}

    private FurnitureEntities() {}
}