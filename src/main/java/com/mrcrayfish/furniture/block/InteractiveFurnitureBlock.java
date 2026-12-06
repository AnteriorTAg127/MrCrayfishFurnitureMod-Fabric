package com.mrcrayfish.furniture.block;

import com.mrcrayfish.furniture.FurnitureEntities;
import com.mrcrayfish.furniture.FurnitureMod;
import com.mrcrayfish.furniture.data.FurnitureData;
import com.mrcrayfish.furniture.sound.FurnitureSounds;
import com.mrcrayfish.furniture.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Furniture block that reacts to player interaction: it can be re-coloured with dye, toggled between
 * its two states (lamp on/off, blinds open/closed, esky open/closed, …) and used as a seat.
 */
public class InteractiveFurnitureBlock extends FurnitureBlock
{
    private static final Map<String, String> TOGGLE_PARTNERS = new HashMap<>();
    private static final List<String> SEAT_KEYWORDS = List.of("chair", "stool", "bench", "couch", "sofa");

    public static InteractiveFurnitureBlock create(FurnitureData.BlockDefinition definition, Properties properties)
    {
        return construct(definition, properties, InteractiveFurnitureBlock::new);
    }

    public InteractiveFurnitureBlock(FurnitureData.BlockDefinition definition, Properties properties)
    {
        super(definition, properties);
    }

    /**
     * Builds the id to id map of blocks that can be swapped by right clicking. Called once all blocks
     * are registered.
     */
    public static void buildTogglePartners(Iterable<String> ids)
    {
        TOGGLE_PARTNERS.clear();
        List<String> all = new java.util.ArrayList<>();
        ids.forEach(all::add);
        for(String id : all)
        {
            for(String partner : candidates(id))
            {
                if(all.contains(partner))
                {
                    TOGGLE_PARTNERS.put(id, partner);
                    break;
                }
            }
        }
    }

    private static List<String> candidates(String id)
    {
        if(id.endsWith("_on"))
        {
            return List.of(id.substring(0, id.length() - 3) + "_off");
        }
        if(id.endsWith("_off"))
        {
            return List.of(id.substring(0, id.length() - 4) + "_on");
        }
        if(id.endsWith("_open"))
        {
            return List.of(id.substring(0, id.length() - 5) + "_closed");
        }
        if(id.endsWith("_closed"))
        {
            return List.of(id.substring(0, id.length() - 7) + "_open");
        }
        if(id.endsWith("_powered"))
        {
            return List.of(id.substring(0, id.length() - 8));
        }
        return List.of(id + "_powered");
    }

    public static boolean isInteractive(String id)
    {
        return hasToggleCandidate(id) || isSeat(id);
    }

    private static boolean hasToggleCandidate(String id)
    {
        return id.endsWith("_on") || id.endsWith("_off") || id.endsWith("_open") || id.endsWith("_closed")
                || id.endsWith("_powered");
    }

    public static boolean isSeat(String id)
    {
        for(String keyword : SEAT_KEYWORDS)
        {
            if(id.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hitResult)
    {
        DyeColor dye = stack.get(DataComponents.DYE);
        if(dye != null)
        {
            Property<?> colour = this.property("colour");
            String value = colour == null ? null : colourValue(colour, dye);
            if(value != null)
            {
                if(!level.isClientSide())
                {
                    level.setBlock(pos, withValue(state, colour, value), Block.UPDATE_ALL);
                    level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if(!player.getAbilities().instabuild)
                    {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        String id = this.definition().id();
        if(level.getBlockEntity(pos) instanceof com.mrcrayfish.furniture.appliance.LightSwitchBlockEntity lightSwitch)
        {
            if(!level.isClientSide())
            {
                lightSwitch.setPowered(level, id.equals("light_switch_off"));
                level.playSound(null, pos, FurnitureSounds.get("light_switch"), SoundSource.BLOCKS, 0.6F, 0.9F + level.getRandom().nextFloat() * 0.1F);
            }
            return InteractionResult.SUCCESS;
        }
        String partnerId = TOGGLE_PARTNERS.get(id);
        if(partnerId != null)
        {
            Block partner = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(FurnitureMod.MOD_ID, partnerId));
            if(partner instanceof FurnitureBlock furniture)
            {
                BlockState target = copyPropertyValues(state, partner.defaultBlockState());
                if(!level.isClientSide())
                {
                    level.setBlock(pos, target, Block.UPDATE_ALL);
                    furniture.playToggleSound(level, pos, target);
                }
                return InteractionResult.SUCCESS;
            }
        }
        if(toggleBooleanProperty(state, level, pos, "open") || toggleBooleanProperty(state, level, pos, "opened"))
        {
            return InteractionResult.SUCCESS;
        }
        if(isSeat(id))
        {
            return sit(level, pos, player, this.seatHeight(id));
        }
        return InteractionResult.PASS;
    }

    private boolean toggleBooleanProperty(BlockState state, Level level, BlockPos pos, String name)
    {
        String value = valueOf(state, name);
        if(value == null || !(value.equals("true") || value.equals("false")))
        {
            return false;
        }
        Property<?> property = this.property(name);
        if(property == null)
        {
            return false;
        }
        String flipped = value.equals("true") ? "false" : "true";
        if(!level.isClientSide())
        {
            BlockState updated = withValue(state, property, flipped);
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            this.playToggleSound(level, pos, updated);
        }
        return true;
    }

    /**
     * Maps a furniture block to the sound effect shipped by the mod for that family.
     *
     * @return the cfm sound path, or null when the block keeps a vanilla sound
     */
    public static String toggleSoundPath(String id, boolean active)
    {
        if(id.contains("door_bell")) return "door_bell";
        if(id.contains("light_switch")) return "light_switch";
        if(id.contains("fire_alarm")) return "fire_alarm";
        if(id.contains("bin")) return active ? "bin_open" : "bin_close";
        if(id.contains("toaster")) return active ? "toaster_down" : "toaster_up";
        if(id.contains("microwave")) return "microwave_running";
        if(id.contains("dishwasher")) return "dishwasher";
        if(id.contains("washing_machine")) return "washing_machine";
        if(id.contains("blender")) return "blender";
        if(id.contains("sliding_door")) return active ? "sliding_door_open" : "sliding_door_close";
        if(id.contains("electric_fence")) return "zap";
        if(id.contains("trampoline")) return "bounce";
        if(id.contains("shower")) return "shower";
        if(id.contains("toilet")) return "flush";
        if(id.contains("tap") || id.contains("sink")) return "tap";
        if(id.contains("chopping_board")) return "knife_chop";
        if(id.contains("cabinet") || id.contains("fridge") || id.contains("freezer"))
        {
            return active ? "cabinet_open" : "cabinet_close";
        }
        return null;
    }

    @Override
    public void playToggleSound(Level level, BlockPos pos, BlockState state)
    {
        String id = this.definition().id();
        boolean active = valueOf(state, "lit") != null ? "true".equals(valueOf(state, "lit")) : id.endsWith("_on");
        String custom = toggleSoundPath(id, active);
        if(custom != null)
        {
            level.playSound(null, pos, FurnitureSounds.get(custom), SoundSource.BLOCKS, 0.8F, 1.0F);
            return;
        }
        var event = id.contains("light") || id.contains("lamp") || id.contains("fire")
                ? (active ? SoundEvents.LANTERN_PLACE : SoundEvents.LANTERN_BREAK)
                : (active ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE);
        level.playSound(null, pos, event, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    public static InteractionResult sit(Level level, BlockPos pos, Player player, double seatHeight)
    {
        if(player.isShiftKeyDown() || player.isSpectator())
        {
            return InteractionResult.PASS;
        }
        if(level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        SeatEntity seat = level.getEntitiesOfClass(SeatEntity.class, new AABB(pos).inflate(0.7D)).stream().findFirst().orElse(null);
        boolean created = false;
        if(seat == null)
        {
            seat = new SeatEntity(FurnitureEntities.SEAT, level);
            seat.setPos(pos.getX() + 0.5D, pos.getY() + seatHeight, pos.getZ() + 0.5D);
            if(!level.addFreshEntity(seat))
            {
                return InteractionResult.PASS;
            }
            created = true;
        }
        if(!player.startRiding(seat, true, true))
        {
            if(created)
            {
                seat.discard();
            }
            return InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    private double seatHeight(String id)
    {
        if(id.startsWith("bar_stool"))
        {
            return 1.1D;
        }
        if(id.startsWith("grand_chair"))
        {
            return 0.95D;
        }
        if(id.contains("couch") || id.contains("sofa"))
        {
            return 0.45D;
        }
        if(id.contains("bench"))
        {
            return 0.5D;
        }
        return 0.55D;
    }

    private static String colourValue(Property<?> property, DyeColor dye)
    {
        for(Object possible : property.getPossibleValues())
        {
            String name = String.valueOf(possible);
            if(name.equals(String.valueOf(dye.getId())) || name.equalsIgnoreCase(dye.getName()))
            {
                return name;
            }
        }
        return null;
    }
}