package com.mrcrayfish.furniture.block;

import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generic furniture block. The state definition, collision shape and rendering model are all data
 * driven: the original blockstates/models were converted into {@link FurnitureData}.
 */
public class FurnitureBlock extends Block
{
    private static final ThreadLocal<FurnitureData.BlockDefinition> CURRENT_DEFINITION = new ThreadLocal<>();
    private static final ThreadLocal<List<Property<?>>> CURRENT_PROPERTIES = new ThreadLocal<>();

    private final FurnitureData.BlockDefinition definition;
    private List<Property<?>> properties = List.of();
    private final Map<BlockState, VoxelShape> shapeCache = new IdentityHashMap<>();

    public FurnitureBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(properties);
        this.definition = definition;
    }

    /**
     * The block constructor calls {@link #createBlockStateDefinition} before any instance field of this
     * class is initialised, so the data driven definition and the created properties are passed through
     * thread locals.
     */
    public static FurnitureBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        CURRENT_DEFINITION.set(definition);
        CURRENT_PROPERTIES.set(new ArrayList<>());
        try
        {
            FurnitureBlock block = new FurnitureBlock(definition, properties);
            List<Property<?>> created = CURRENT_PROPERTIES.get();
            block.properties = created == null ? List.of() : List.copyOf(created);
            return block;
        }
        finally
        {
            CURRENT_DEFINITION.remove();
            CURRENT_PROPERTIES.remove();
        }
    }

    /**
     * Creates a subclass instance while the data driven state definition is available to the block
     * constructor (which runs before instance field initialisation).
     */
    public static <T extends FurnitureBlock> T construct(FurnitureData.BlockDefinition definition, Properties properties,
                                                         java.util.function.BiFunction<FurnitureData.BlockDefinition, Properties, T> factory)
    {
        CURRENT_DEFINITION.set(definition);
        CURRENT_PROPERTIES.set(new ArrayList<>());
        try
        {
            T block = factory.apply(definition, properties);
            List<Property<?>> created = CURRENT_PROPERTIES.get();
            block.setProperties(created == null ? List.of() : List.copyOf(created));
            return block;
        }
        finally
        {
            CURRENT_DEFINITION.remove();
            CURRENT_PROPERTIES.remove();
        }
    }

    /** Sound played when a block is toggled into the given state; overridden by interactive blocks. */
    public void playToggleSound(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {}

    protected void setProperties(List<Property<?>> properties)
    {
        this.properties = properties;
    }

    public FurnitureData.BlockDefinition definition()
    {
        return this.definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        FurnitureData.BlockDefinition definition = CURRENT_DEFINITION.get();
        if(definition == null)
        {
            return;
        }
        for(FurnitureData.StateProperty property : definition.properties())
        {
            StringProperty stringProperty = new StringProperty(property.name(), property.values());
            List<Property<?>> created = CURRENT_PROPERTIES.get();
            if(created != null)
            {
                created.add(stringProperty);
            }
            builder.add(stringProperty);
        }
    }

    /**
     * Builds the state to shape lookup once the block is registered and its states exist.
     */
    public void initializeShapes()
    {
        for(BlockState state : this.getStateDefinition().getPossibleStates())
        {
            this.shapeCache.put(state, this.createShape(state));
        }
    }

    private VoxelShape createShape(BlockState state)
    {
        List<float[]> boxes = this.definition.boxesFor(variantKey(state));
        if(boxes.isEmpty())
        {
            return Shapes.empty();
        }
        VoxelShape shape = Shapes.empty();
        for(float[] box : boxes)
        {
            VoxelShape part = Shapes.box(box[0] / 16.0, box[1] / 16.0, box[2] / 16.0, box[3] / 16.0, box[4] / 16.0, box[5] / 16.0);
            shape = Shapes.or(shape, part);
        }
        return shape;
    }

    public static String variantKey(BlockState state)
    {
        return state.getProperties().stream()
                .sorted(java.util.Comparator.comparing(property -> property.getName()))
                .map(property -> property.getName() + "=" + valueName(property, state))
                .collect(Collectors.joining(","));
    }

    private static <T extends Comparable<T>> String valueName(Property<T> property, BlockState state)
    {
        return property.getName(state.getValue(property));
    }

    public Property<?> property(String name)
    {
        for(Property<?> property : this.properties)
        {
            if(property.getName().equals(name))
            {
                return property;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<?> property, String value)
    {
        Property<T> typed = (Property<T>) property;
        return typed.getValue(value).map(v -> state.setValue(typed, v)).orElse(state);
    }

    /**
     * Copies every state property that exists on both states by name (used when swapping between two
     * related blocks such as lamp_on/lamp_off).
     */
    public static BlockState copyPropertyValues(BlockState from, BlockState to)
    {
        BlockState result = to;
        for(Property<?> target : List.copyOf(to.getProperties()))
        {
            for(Property<?> source : from.getProperties())
            {
                if(source.getName().equals(target.getName()))
                {
                    result = withValue(result, target, rawValue(source, from));
                    break;
                }
            }
        }
        return result;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String rawValue(Property property, BlockState state)
    {
        return property.getName(state.getValue(property));
    }

    public static boolean hasPropertyNamed(BlockState state, String name)
    {
        for(Property<?> property : state.getProperties())
        {
            if(property.getName().equals(name))
            {
                return true;
            }
        }
        return false;
    }

    public static String valueOf(BlockState state, String name)
    {
        for(Property<?> property : state.getProperties())
        {
            if(property.getName().equals(name))
            {
                return rawValue(property, state);
            }
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return this.shapeCache.getOrDefault(state, Shapes.block());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return this.shapeCache.getOrDefault(state, Shapes.block());
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos)
    {
        return this.shapeCache.getOrDefault(state, Shapes.block());
    }

    /**
     * Applies the entity effects some furniture has in the original mod: the trampoline bounces
     * falling entities, the fire pit sets them on fire and the electric fence hurts them.
     */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise)
    {
        String id = this.definition.id();
        if(id.contains("trampoline"))
        {
            Vec3 movement = entity.getDeltaMovement();
            if(movement.y < -0.08D)
            {
                double bounce = Math.min(-movement.y * 0.85D, 1.2D);
                entity.setDeltaMovement(movement.x * 0.9D, bounce, movement.z * 0.9D);
                entity.hurtMarked = true;
                if(!level.isClientSide())
                {
                    level.playSound(null, pos, FurnitureSounds.get("bounce"), SoundSource.BLOCKS, 0.6F, 1.0F);
                }
            }
        }
        else if(id.equals("fire_pit_on"))
        {
            if(!level.isClientSide())
            {
                entity.igniteForSeconds(3.0F);
            }
        }
        else if(id.contains("electric_fence"))
        {
            if(!level.isClientSide() && level.getGameTime() % 20L == 0L && level instanceof ServerLevel serverLevel)
            {
                entity.hurtServer(serverLevel, level.damageSources().lightningBolt(), 2.0F);
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        BlockState state = this.defaultBlockState();
        Property<?> facing = this.property("facing");
        if(facing != null)
        {
            Direction direction = context.getHorizontalDirection().getOpposite();
            state = withValue(state, facing, direction.getName());
        }
        return state;
    }

    public Map<BlockState, VoxelShape> shapes()
    {
        return this.shapeCache;
    }
}