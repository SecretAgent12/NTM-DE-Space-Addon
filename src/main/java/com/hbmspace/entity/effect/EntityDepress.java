// SPDX-FileCopyrightText: 2026 movblock <admin@movblock.mov>
// SPDX-License-Identifier: LGPL-3.0-only

package com.hbmspace.entity.effect;

import com.hbm.client.ClientEffects;
import com.hbmspace.entity.AtmosphereEntitiesSpace;
import com.hbmspace.handler.atmosphere.SpaceLivingProps;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.hbm.backport.storage.ValueInput;
import com.hbm.backport.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.hbm.backport.compat.EntityCompat;

public class EntityDepress extends EntityCompat {

    // Sable compat (not in 1.7.10 or 26.2): the flow is a vector, not a Direction, so a blast from a
    // turned physics build goes along its wall (0, -1, 0 = DOWN, the old default)
    private static final EntityDataAccessor<Float> FLOW_X =
            SynchedEntityData.defineId(EntityDepress.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FLOW_Y =
            SynchedEntityData.defineId(EntityDepress.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FLOW_Z =
            SynchedEntityData.defineId(EntityDepress.class, EntityDataSerializers.FLOAT);

    public static final double RANGE = 8;

    public int timeToLive;

    public EntityDepress(EntityType<? extends EntityDepress> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.timeToLive = 100;
    }

    public EntityDepress(Level level, Direction dir, int timeToLive) {
        this(level, Vec3.atLowerCornerOf(dir.getNormal()), timeToLive);
    }

    public EntityDepress(Level level, Vec3 flow, int timeToLive) {
        this(AtmosphereEntitiesSpace.DEPRESS.get(), level);
        this.timeToLive = timeToLive;
        setFlow(flow);
    }

    protected void setFlow(Vec3 flow) {
        this.entityData.set(FLOW_X, (float) flow.x);
        this.entityData.set(FLOW_Y, (float) flow.y);
        this.entityData.set(FLOW_Z, (float) flow.z);
    }

    protected Vec3 getFlow() {
        return new Vec3(
                this.entityData.get(FLOW_X), this.entityData.get(FLOW_Y), this.entityData.get(FLOW_Z));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLOW_X, 0F);
        builder.define(FLOW_Y, -1F);
        builder.define(FLOW_Z, 0F);
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 flow = getFlow();

        if (level().isClientSide()) {
            RandomSource rand = level().getRandom();
            double x = getX() + rand.nextGaussian() * 0.25;
            double y = getY() + rand.nextGaussian() * 0.25;
            double z = getZ() + rand.nextGaussian() * 0.25;
            double moX = flow.x * 0.5 + rand.nextGaussian() * 0.25;
            double moY = flow.y * 0.5 + rand.nextGaussian() * 0.25;
            double moZ = flow.z * 0.5 + rand.nextGaussian() * 0.25;
            ClientEffects.spawnRocketFlame(
                    level(), x, y, z, 0.5F, moX, moY, moZ, 100 + rand.nextInt(20), 1F, 1F, 1F);
        }

        for (Entity entity :
                level().getEntities(
                                this,
                                new AABB(
                                        getX() - RANGE,
                                        getY() - RANGE,
                                        getZ() - RANGE,
                                        getX() + RANGE,
                                        getY() + RANGE,
                                        getZ() + RANGE))) {
            Vec3 vec =
                    new Vec3(
                            getX() - entity.getX(), getY() - entity.getY(), getZ() - entity.getZ());

            if (entity instanceof Player player && SpaceLivingProps.hasGravity(player)) continue;

            double dist = vec.length();

            if (dist > RANGE) continue;

            // behind the hole (on the room's side) it pulls in, past it pushes on; for a world
            // Direction this is the old per-axis switch
            boolean succ = 0.0D > flow.dot(entity.position().subtract(position()));

            vec = vec.normalize();

            double speed = succ ? 0.1D : -0.1D;
            entity.setDeltaMovement(
                    entity.getDeltaMovement().add(vec.x * speed, vec.y * speed, vec.z * speed));
        }

        timeToLive--;

        if (timeToLive <= 0) {
            discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        timeToLive = input.getIntOr("ttl", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("ttl", timeToLive);
    }
}
