package com.mrcrayfish.furniture;

import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FurnitureMod implements ModInitializer
{
    public static final String MOD_ID = "cfm";
    public static final Logger LOGGER = LoggerFactory.getLogger("cfm");

    private static FurnitureData data;

    @Override
    public void onInitialize()
    {
        FurnitureEntities.init();
        com.mrcrayfish.furniture.net.FurniturePayloads.register();
        com.mrcrayfish.furniture.appliance.BlenderRecipes.load();
        data = FurnitureData.load("/data/cfm/furniture.json");
        LOGGER.info("Loaded {} furniture blocks and {} items", data.blocks().size(), data.items().size());
        FurnitureRegistry.register(data);
        com.mrcrayfish.furniture.shop.MineBay.load();
        FurnitureSounds.register();
        FurnitureSelfTest.register();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FurnitureRegistry.TAB_KEY, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.cfm.furniture"))
                .icon(() -> new ItemStack(FurnitureRegistry.items().values().stream().findFirst().orElseThrow()))
                .displayItems((parameters, output) -> FurnitureRegistry.tabItems().forEach(output::accept))
                .build());
    }

    public static FurnitureData data()
    {
        return data;
    }
}