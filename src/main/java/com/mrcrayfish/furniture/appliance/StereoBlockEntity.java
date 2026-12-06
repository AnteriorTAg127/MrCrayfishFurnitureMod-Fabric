package com.mrcrayfish.furniture.appliance;

import com.mrcrayfish.furniture.storage.FurnitureBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;

/**
 * The stereo is a jukebox with a furniture skin: it plays any item that carries a jukebox song and
 * pops it out again when stopped. Its comparator output follows the playing song, exactly like the
 * vanilla jukebox, which is what the 1.12 tile entity did with its "playing" flag.
 */
public class StereoBlockEntity extends BlockEntity
{
    private ItemStack record = ItemStack.EMPTY;
    private final JukeboxSongPlayer songPlayer = new JukeboxSongPlayer(this::onSongChanged, this.getBlockPos());

    public StereoBlockEntity(BlockPos pos, BlockState state)
    {
        super(FurnitureBlockEntities.stereoType(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StereoBlockEntity stereo)
    {
        if(!level.isClientSide())
        {
            stereo.songPlayer.tick(level, state);
        }
    }

    public ItemStack record()
    {
        return this.record;
    }

    public boolean isPlaying()
    {
        return this.songPlayer.isPlaying();
    }

    public boolean insert(ItemStack stack)
    {
        if(!this.record.isEmpty() || this.level == null)
        {
            return false;
        }
        Optional<Holder<JukeboxSong>> song = JukeboxSong.fromStack(stack);
        if(song.isEmpty())
        {
            return false;
        }
        this.record = stack.copyWithCount(1);
        this.songPlayer.play(this.level, song.get());
        this.setChanged();
        return true;
    }

    public ItemStack eject()
    {
        if(this.record.isEmpty())
        {
            return ItemStack.EMPTY;
        }
        if(this.level != null)
        {
            this.songPlayer.stop(this.level, this.getBlockState());
        }
        ItemStack ejected = this.record;
        this.record = ItemStack.EMPTY;
        this.setChanged();
        return ejected;
    }

    public int comparatorOutput()
    {
        if(!this.songPlayer.isPlaying())
        {
            return 0;
        }
        JukeboxSong song = this.songPlayer.getSong();
        return song == null ? 0 : song.comparatorOutput();
    }

    private void onSongChanged()
    {
        this.setChanged();
        if(this.level != null)
        {
            this.level.updateNeighborsAt(this.getBlockPos(), this.getBlockState().getBlock());
        }
    }

    /** Data slots shown by the stereo screen: playing state and whether a record is in the slot. */
    public ContainerData menuData()
    {
        return DATA;
    }

    private final ContainerData DATA = new ContainerData()
    {
        @Override
        public int get(int index)
        {
            return switch(index)
            {
                case 0 -> StereoBlockEntity.this.isPlaying() ? 1 : 0;
                case 1 -> StereoBlockEntity.this.record.isEmpty() ? 0 : 1;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount()
        {
            return 2;
        }
    };

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.store("Record", ItemStack.OPTIONAL_CODEC, this.record);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        this.record = input.read("Record", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    public static int comparatorFor(Level level, BlockPos pos)
    {
        return level.getBlockEntity(pos) instanceof StereoBlockEntity stereo ? stereo.comparatorOutput() : 0;
    }

    public static Direction ignoredDirection()
    {
        return Direction.NORTH;
    }
}