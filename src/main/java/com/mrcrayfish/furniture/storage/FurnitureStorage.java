package com.mrcrayfish.furniture.storage;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Defines which furniture blocks provide item storage and how many rows they hold.
 *
 * <p>The upstream mod gave every cabinet, fridge, oven and appliance its own block entity and
 * inventory. The port keeps a single, generic storage block entity and drives its size from this
 * table so the whole family stays data driven.</p>
 */
public final class FurnitureStorage
{
    private static final Map<String, Integer> ROWS = new LinkedHashMap<>();

    static
    {
        put("cabinet_", 3);
        put("desk_cabinet_", 2);
        put("bedside_cabinet_", 1);
        put("crate", 3);
        put("fridge", 3);
        put("freezer", 3);
        put("wall_cabinet", 1);
        put("oven", 1);
        put("microwave", 1);
        put("dishwasher", 1);
        put("printer", 1);
        put("mail_box", 1);
        put("bin", 1);
        put("washing_machine", 1);
        put("counter_drawer", 1);
        put("cabinet_kitchen", 3);
    }

    private static void put(String prefix, int rows)
    {
        ROWS.put(prefix, rows);
    }

    public static boolean isStorage(String id)
    {
        return rows(id) > 0;
    }

    public static int rows(String id)
    {
        if(id == null)
        {
            return 0;
        }
        for(Map.Entry<String, Integer> entry : ROWS.entrySet())
        {
            if(id.equals(entry.getKey()) || id.startsWith(entry.getKey()))
            {
                return entry.getValue();
            }
        }
        return 0;
    }

    private FurnitureStorage() {}
}