package com.mrcrayfish.furniture.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Invisible entity a player sits on when interacting with a seat block.
 */
public class SeatEntity extends Entity
{
    /** Ticks an empty seat waits before it removes itself. */
    private static final int EMPTY_LIFETIME = 20;
    private int emptyTicks;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level)
    {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage)
    {
        return false;
    }

    @Override
    public boolean isPickable()
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger)
    {
        return this.getPassengers().isEmpty();
    }

    @Override
    public void tick()
    {
        super.tick();
        if(this.level().isClientSide())
        {
            return;
        }
        if(!this.getPassengers().isEmpty())
        {
            this.emptyTicks = 0;
            return;
        }
        if(++this.emptyTicks > EMPTY_LIFETIME)
        {
            this.discard();
        }
    }
}