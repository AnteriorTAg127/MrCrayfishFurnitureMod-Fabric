package com.mrcrayfish.furniture.appliance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mrcrayfish.furniture.FurnitureMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Blender recipes. Upstream kept them in a config driven array; the port reads a data file so packs can
 * add their own drinks. Matching is unordered, like the 1.12 ingredient list.
 */
public final class BlenderRecipes
{
    public record Recipe(List<Item> ingredients, String name, int colour, int heal, int count)
    {
        public boolean matches(List<ItemStack> stacks)
        {
            if(stacks.size() != this.ingredients.size())
            {
                return false;
            }
            List<Item> remaining = new ArrayList<>(this.ingredients);
            for(ItemStack stack : stacks)
            {
                if(stack.isEmpty() || !remaining.remove(stack.getItem()))
                {
                    return false;
                }
            }
            return remaining.isEmpty();
        }
    }

    private static List<Recipe> recipes = List.of();

    private BlenderRecipes()
    {
    }

    public static void load()
    {
        List<Recipe> loaded = new ArrayList<>();
        try(InputStream stream = BlenderRecipes.class.getResourceAsStream("/data/cfm/blender.json"))
        {
            if(stream != null)
            {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for(var element : root.getAsJsonArray("recipes"))
                {
                    JsonObject recipe = element.getAsJsonObject();
                    List<Item> ingredients = new ArrayList<>();
                    JsonArray ids = recipe.getAsJsonArray("ingredients");
                    for(var idElement : ids)
                    {
                        Identifier id = Identifier.parse(idElement.getAsString());
                        Item item = BuiltInRegistries.ITEM.getValue(id);
                        if(item == null || item == Items.AIR)
                        {
                            FurnitureMod.LOGGER.warn("Ignoring unknown blender ingredient {}", id);
                            ingredients.clear();
                            break;
                        }
                        ingredients.add(item);
                    }
                    if(ingredients.isEmpty())
                    {
                        continue;
                    }
                    String name = recipe.has("name") ? recipe.get("name").getAsString() : "Smoothie";
                    int colour = recipe.has("colour") ? recipe.get("colour").getAsInt() : 0xFFFFFF;
                    int heal = recipe.has("heal") ? recipe.get("heal").getAsInt() : 3;
                    int count = recipe.has("count") ? recipe.get("count").getAsInt() : 6;
                    loaded.add(new Recipe(List.copyOf(ingredients), name, colour, heal, Math.max(1, count)));
                }
            }
        }
        catch(Exception exception)
        {
            FurnitureMod.LOGGER.error("Failed to read the blender recipes", exception);
        }
        recipes = List.copyOf(loaded);
        FurnitureMod.LOGGER.info("Loaded {} blender recipes", recipes.size());
    }

    public static List<Recipe> recipes()
    {
        return recipes;
    }

    public static Recipe find(List<ItemStack> stacks)
    {
        for(Recipe recipe : recipes)
        {
            if(recipe.matches(stacks))
            {
                return recipe;
            }
        }
        return null;
    }
}