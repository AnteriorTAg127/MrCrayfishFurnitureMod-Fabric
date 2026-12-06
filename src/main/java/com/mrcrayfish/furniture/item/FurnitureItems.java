package com.mrcrayfish.furniture.item;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;

import java.util.Map;

/**
 * Configures the furniture mod items. The 1.12 item classes were mostly plain items with a
 * {@code setFoodProperties} or tool behaviour, so the port keeps the registration generic and
 * only supplies the item properties that differ.
 */
public final class FurnitureItems
{
    private static final Map<String, FoodProperties> FOODS = Map.ofEntries(
            Map.entry("item_flesh", food(2, 0.1F)),
            Map.entry("item_flesh_cooked", food(6, 0.8F)),
            Map.entry("item_bread_slice", food(3, 0.4F)),
            Map.entry("item_toast", food(4, 0.6F)),
            Map.entry("item_kebab", food(4, 0.5F)),
            Map.entry("item_kebab_cooked", food(8, 0.8F)),
            Map.entry("item_sausage", food(3, 0.4F)),
            Map.entry("item_sausage_cooked", food(6, 0.7F))
    );

    private FurnitureItems() {}

    /**
     * Builds the registered item instance for the given id.
     *
     * @param id         the registry path of the item
     * @param properties item properties already carrying the registry id
     * @param cup        the cup item, used by the drink to leave its container behind
     */
    public static Item create(String id, Item.Properties properties, Item cup)
    {
        FoodProperties food = FOODS.get(id);
        if(food != null)
        {
            return new Item(properties.food(food));
        }
        if(id.equals("item_drink"))
        {
            Item.Properties drink = properties.food(food(4, 0.3F), Consumables.DEFAULT_DRINK);
            if(cup != null)
            {
                drink = drink.usingConvertsTo(cup);
            }
            return new Item(drink);
        }
        if(id.equals("item_hammer"))
        {
            return new HammerItem(properties.durability(250));
        }
        if(id.equals("item_knife"))
        {
            return new Item(properties.sword(ToolMaterial.IRON, 1.0F, -1.8F));
        }
        if(id.equals("item_spatula") || id.equals("item_soap") || id.equals("item_cool_pack"))
        {
            return new Item(properties.durability(250));
        }
        return new Item(properties);
    }

    private static FoodProperties food(int nutrition, float saturation)
    {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }
}