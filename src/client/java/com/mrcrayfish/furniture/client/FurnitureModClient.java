package com.mrcrayfish.furniture.client;

import com.mrcrayfish.furniture.client.menu.BlenderScreen;
import com.mrcrayfish.furniture.client.menu.ComputerScreen;
import com.mrcrayfish.furniture.client.menu.StereoScreen;
import com.mrcrayfish.furniture.client.menu.TvScreen;
import com.mrcrayfish.furniture.client.render.DisplayRenderer;
import com.mrcrayfish.furniture.client.render.OvenRenderer;
import com.mrcrayfish.furniture.client.render.ToasterRenderer;
import com.mrcrayfish.furniture.menu.FurnitureMenus;
import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class FurnitureModClient implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        MenuScreens.register(FurnitureMenus.BLENDER, BlenderScreen::new);
        MenuScreens.register(FurnitureMenus.STEREO, StereoScreen::new);
        MenuScreens.register(FurnitureMenus.TV, TvScreen::new);
        MenuScreens.register(FurnitureMenus.COMPUTER, ComputerScreen::new);

        BlockEntityRenderers.register(FurnitureBlockEntities.toasterType(), ToasterRenderer::new);
        BlockEntityRenderers.register(FurnitureBlockEntities.ovenType(), OvenRenderer::new);
        BlockEntityRenderers.register(FurnitureBlockEntities.displayType(), DisplayRenderer::new);
    }
}