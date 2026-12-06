package com.mrcrayfish.furniture.panel;

import com.mrcrayfish.furniture.net.FurniturePayloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side panel builder. The 26.2 client has no public factory for custom menu screens, so the port
 * opens a lightweight server driven panel screen instead: the server sends the text and the button labels,
 * the client answers with {@code PanelAction(kind, index)}.
 */
public final class Panels
{
    public static final String COMPUTER = "computer";
    public static final String TV = "tv";

    public static final List<String> TV_CHANNELS = List.of("News", "Sports", "Cartoons", "Movies", "Music", "Nature");

    private Panels()
    {
    }

    public static void send(ServerPlayer player, String kind, String title, List<String> lines, List<String> buttons)
    {
        ServerPlayNetworking.send(player, new FurniturePayloads.OpenPanel(kind, title, lines, buttons));
    }

    public static void openComputer(ServerPlayer player)
    {
        List<String> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.cfm.minebay.balance", com.mrcrayfish.furniture.shop.MineBay.countCurrency(player)).getString());
        List<String> buttons = new ArrayList<>();
        var entries = com.mrcrayfish.furniture.shop.MineBay.entries();
        for(int i = 0; i < Math.min(entries.size(), 8); i++)
        {
            var entry = entries.get(i);
            buttons.add(entry.count() + "x " + Component.translatable(entry.item().getDescriptionId()).getString() + " - " + entry.price());
        }
        if(buttons.isEmpty())
        {
            lines.add(Component.translatable("gui.cfm.minebay.empty").getString());
        }
        send(player, COMPUTER, Component.translatable("gui.cfm.minebay.title").getString(), lines, buttons);
    }

    public static void openTv(ServerPlayer player, int channel)
    {
        List<String> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.cfm.tv.channel", TV_CHANNELS.get(Math.max(0, Math.min(channel, TV_CHANNELS.size() - 1)))).getString());
        send(player, TV, Component.translatable("gui.cfm.tv.title").getString(), lines, TV_CHANNELS);
    }

    /** Handles one panel button press. */
    public static void handle(ServerPlayer player, String kind, int index)
    {
        if(COMPUTER.equals(kind))
        {
            ItemStack bought = com.mrcrayfish.furniture.shop.MineBay.purchase(player, index);
            if(bought.isEmpty())
            {
                player.sendSystemMessage(Component.translatable("gui.cfm.minebay.poor"), true);
            }
            else
            {
                player.sendSystemMessage(Component.translatable("gui.cfm.minebay.bought", bought.getHoverName(), bought.getCount()), true);
            }
            openComputer(player);
        }
        else if(TV.equals(kind) && index >= 0 && index < TV_CHANNELS.size())
        {
            player.sendSystemMessage(Component.translatable("gui.cfm.tv.channel", TV_CHANNELS.get(index)), true);
        }
    }
}