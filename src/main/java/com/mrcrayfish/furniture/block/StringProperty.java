package com.mrcrayfish.furniture.block;

import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Optional;

/**
 * A property whose values are plain strings, allowing data driven state definitions without an enum
 * per property (the original mod used dozens of custom enum properties).
 */
public class StringProperty extends Property<String>
{
    private final List<String> values;

    public StringProperty(String name, List<String> values)
    {
        super(name, String.class);
        if(values.isEmpty())
        {
            throw new IllegalArgumentException("Trying to make empty property '" + name + "'");
        }
        this.values = List.copyOf(values);
    }

    @Override
    public List<String> getPossibleValues()
    {
        return this.values;
    }

    @Override
    public String getName(String value)
    {
        return value;
    }

    @Override
    public Optional<String> getValue(String name)
    {
        return this.values.contains(name) ? Optional.of(name) : Optional.empty();
    }

    @Override
    public int getInternalIndex(String value)
    {
        return this.values.indexOf(value);
    }
}
