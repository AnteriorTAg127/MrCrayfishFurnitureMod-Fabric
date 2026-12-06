package com.mrcrayfish.furniture.shop;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mrcrayfish.furniture.FurnitureMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The MineBay catalogue. In 1.12 the computer fetched the shop from mrcrayfish.com; the port ships a
 * local catalogue so the computer works offline and servers can replace the file with a data pack.
 * Every entry costs coin items, which the player places in the computer to pay.
 */
public final class MineBay
{
    public record Entry(Item item, int count, int price)
    {
    }

    private static List<Entry> entries = List.of();
    private static String currency = "cfm:item_money";

    private MineBay()
    {
    }

    public static void load()
    {
        List<Entry> loaded = new ArrayList<>();
        try(InputStream stream = MineBay.class.getResourceAsStream("/data/cfm/minebay.json"))
        {
            if(stream == null)
            {
                FurnitureMod.LOGGER.warn("No MineBay catalogue found, the computer will only show an empty shop");
                entries = List.of();
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            if(root.has("currency"))
            {
                currency = root.get("currency").getAsString();
            }
            JsonArray list = root.getAsJsonArray("entries");
            for(JsonElement element : list)
            {
                JsonObject entry = element.getAsJsonObject();
                Identifier id = Identifier.parse(entry.get("item").getAsString());
                Item item = BuiltInRegistries.ITEM.getValue(id);
                if(item == null || item == net.minecraft.world.item.Items.AIR)
                {
                    FurnitureMod.LOGGER.warn("Ignoring unknown MineBay item {}", id);
                    continue;
                }
                int count = entry.has("count") ? entry.get("count").getAsInt() : 1;
                int price = entry.has("price") ? entry.get("price").getAsInt() : 1;
                loaded.add(new Entry(item, Math.max(1, count), Math.max(1, price)));
            }
        }
        catch(Exception exception)
        {
            FurnitureMod.LOGGER.error("Failed to read the MineBay catalogue", exception);
        }
        entries = List.copyOf(loaded);
        FurnitureMod.LOGGER.info("Loaded {} MineBay entries", entries.size());
    }

    public static List<Entry> entries()
    {
        return entries;
    }

    public static Item currencyItem()
    {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(currency));
        return item == null ? net.minecraft.world.item.Items.AIR : item;
    }

    public static int countCurrency(ServerPlayer player)
    {
        Item coin = currencyItem();
        int total = 0;
        for(int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
        {
            ItemStack stack = player.getInventory().getItem(slot);
            if(stack.is(coin))
            {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void removeCurrency(ServerPlayer player, int amount)
    {
        Item coin = currencyItem();
        int remaining = amount;
        for(int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++)
        {
            ItemStack stack = player.getInventory().getItem(slot);
            if(stack.is(coin))
            {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
    }

    /** Buys an entry, returning the bought stack so the caller can report the result. */
    public static ItemStack purchase(ServerPlayer player, int index)
    {
        if(index < 0 || index >= entries.size())
        {
            return ItemStack.EMPTY;
        }
        Entry entry = entries.get(index);
        if(countCurrency(player) < entry.price())
        {
            return ItemStack.EMPTY;
        }
        removeCurrency(player, entry.price());
        ItemStack bought = new ItemStack(entry.item(), entry.count());
        if(!player.getInventory().add(bought))
        {
            player.drop(bought, false);
        }
        return bought;
    }
}