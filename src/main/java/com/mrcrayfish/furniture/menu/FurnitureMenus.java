package com.mrcrayfish.furniture.menu;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * The custom menu types used by the interactive appliances. Every one of them is an extended menu
 * that ships the position of the block it belongs to, so the server and the client both know which
 * block entity they are talking to.
 */
public final class FurnitureMenus
{
    public static final ExtendedMenuType<BlenderMenu, BlockPos> BLENDER =
            new ExtendedMenuType<>(BlenderMenu::new, BlockPos.STREAM_CODEC);
    public static final ExtendedMenuType<StereoMenu, BlockPos> STEREO =
            new ExtendedMenuType<>(StereoMenu::new, BlockPos.STREAM_CODEC);
    public static final ExtendedMenuType<TvMenu, BlockPos> TV =
            new ExtendedMenuType<>(TvMenu::new, BlockPos.STREAM_CODEC);
    public static final ExtendedMenuType<ComputerMenu, BlockPos> COMPUTER =
            new ExtendedMenuType<>(ComputerMenu::new, BlockPos.STREAM_CODEC);

    private static boolean registered;

    private FurnitureMenus() {}

    public static void register()
    {
        if(registered)
        {
            return;
        }
        registered = true;
        register("blender", BLENDER);
        register("stereo", STEREO);
        register("tv", TV);
        register("computer", COMPUTER);
    }

    private static void register(String name, ExtendedMenuType<?, ?> type)
    {
        Registry.register(BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath("cfm", name), type);
    }
}
