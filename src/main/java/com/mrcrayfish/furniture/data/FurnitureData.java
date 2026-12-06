package com.mrcrayfish.furniture.data;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data driven description of every furniture block: its state properties and the collision boxes for
 * each variant. Generated from the original 1.12.2 blockstates and models by tools/convert_assets.py.
 */
public final class FurnitureData
{
    private static final Gson GSON = new Gson();

    private final Map<String, BlockDefinition> blocks = new HashMap<>();
    private final List<String> items = new ArrayList<>();

    public Map<String, BlockDefinition> blocks()
    {
        return this.blocks;
    }

    public List<String> items()
    {
        return this.items;
    }

    public static FurnitureData load(String resourcePath)
    {
        try(InputStream stream = FurnitureData.class.getResourceAsStream(resourcePath))
        {
            if(stream == null)
            {
                throw new IllegalStateException("Missing furniture data resource " + resourcePath);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            Raw raw = GSON.fromJson(reader, Raw.class);
            FurnitureData data = new FurnitureData();
            for(RawBlock block : raw.blocks)
            {
                BlockDefinition definition = new BlockDefinition(block.id);
                for(RawProperty property : block.props)
                {
                    definition.properties.add(new StateProperty(property.n, property.v));
                }
                if(block.boxes == null || block.boxes.isEmpty())
                {
                    definition.boxes.put("", List.of(new float[]{0, 0, 0, 16, 16, 16}));
                }
                else
                {
                    for(Map.Entry<String, List<List<Float>>> entry : block.boxes.entrySet())
                    {
                        List<float[]> boxes = new ArrayList<>();
                        for(List<Float> box : entry.getValue())
                        {
                            if(box.size() < 6)
                            {
                                continue;
                            }
                            boxes.add(new float[]{box.get(0), box.get(1), box.get(2), box.get(3), box.get(4), box.get(5)});
                        }
                        definition.boxes.put(entry.getKey(), boxes);
                    }
                }
                data.blocks.put(block.id, definition);
            }
            data.items.addAll(raw.items);
            return data;
        }
        catch(IOException | JsonParseException e)
        {
            throw new RuntimeException("Failed to load furniture data", e);
        }
    }

    public static final class BlockDefinition
    {
        private final String id;
        private final List<StateProperty> properties = new ArrayList<>();
        private final Map<String, List<float[]>> boxes = new HashMap<>();

        public BlockDefinition(String id)
        {
            this.id = id;
        }

        public String id()
        {
            return this.id;
        }

        public List<StateProperty> properties()
        {
            return this.properties;
        }

        public Map<String, List<float[]>> boxes()
        {
            return this.boxes;
        }

        public List<float[]> boxesFor(String variantKey)
        {
            return this.boxes.getOrDefault(variantKey, this.boxes.getOrDefault("", List.of()));
        }
    }

    public record StateProperty(String name, List<String> values) {}

    private static final class Raw
    {
        private List<RawBlock> blocks = new ArrayList<>();
        private List<String> items = new ArrayList<>();
    }

    private static final class RawBlock
    {
        private String id;
        private List<RawProperty> props = new ArrayList<>();
        private Map<String, List<List<Float>>> boxes = new HashMap<>();
    }

    private static final class RawProperty
    {
        private String n;
        private List<String> v = new ArrayList<>();
    }
}