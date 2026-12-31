//Human Made, AI Edited (0 created, 2 deleted, 3 modified)
package com.arcticlibrary.entity;

import com.arcticlibrary.utils.EntityUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

public class MultipartEntity extends Entity implements GeoAnimatable {
    public static final TrackedData<Float> DIMENSION_WIDTH = DataTracker.registerData(MultipartEntity.class, TrackedDataHandlerRegistry.FLOAT);
    public static final TrackedData<Float> DIMENSION_HEIGHT = DataTracker.registerData(MultipartEntity.class, TrackedDataHandlerRegistry.FLOAT);
    public static final TrackedData<Optional<UUID>> PARENT_UUID = DataTracker.registerData(MultipartEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);

    private final AnimatableInstanceCache CACHE = GeckoLibUtil.createInstanceCache(this);
    private Vec3d lastPos;

    public MultipartEntity(EntityType<?> type, World world) {
        super(type, world);
    }
    public static MultipartEntity create(World world, EntityDimensions dimensions) {
        MultipartEntity entity = new MultipartEntity(ArcticEntities.MULTIPART_ENTITY, world);
        entity.setDimensions(dimensions.width(),dimensions.height());
        entity.calculateDimensions();
        entity.calculateBoundingBox();
        return entity;
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (data == DIMENSION_WIDTH || data == DIMENSION_HEIGHT) {
            this.calculateDimensions();
        }
    }

    @Override public EntityDimensions getDimensions(EntityPose pose) { return this.getDimensions(); }
    @Override protected Box calculateBoundingBox() { return this.getDimensions().getBoxAt(this.getPos()); }

    @Override protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(DIMENSION_HEIGHT, 3f);
        builder.add(DIMENSION_WIDTH, 3f);
        builder.add(PARENT_UUID, Optional.empty());
    }
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.setDimensions(
                nbt.getFloat("width"),
                nbt.getFloat("height")
        );

    }
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putFloat("width", this.getDimensions().width());
        nbt.putFloat("height", this.getDimensions().height());
        this.dataTracker.get(PARENT_UUID).ifPresent(u->nbt.putUuid("parent",u));
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d now = this.getPos();
        if (lastPos != null) {
            Vec3d delta = now.subtract(lastPos);
            if (delta.lengthSquared() > 0) carryEntities(delta);
        }
        lastPos = now;
    }
    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        this.setBoundingBox(this.calculateBoundingBox());
    }
    private void carryEntities(Vec3d delta) {
        Box b = this.getBoundingBox();
        Box zone = new Box(
                b.minX - 0.3, b.maxY - 1.0, b.minZ - 0.3,
                b.maxX + 0.3, b.maxY + 1.5, b.maxZ + 0.3);
        boolean client = this.getWorld().isClient;

        for (Entity e : this.getWorld().getOtherEntities(this, zone,
                x -> !x.getUuid().equals(this.getOwnerUuid()) && !x.hasVehicle())) {

            // Players move on their own client, everything else on the server
            if (e instanceof PlayerEntity != client) continue;

            e.move(MovementType.SHULKER, delta);
            if (e.getY() < b.maxY) e.setPosition(e.getX(), b.maxY, e.getZ());
        }
    }

    public UUID getOwnerUuid() { return this.dataTracker.get(PARENT_UUID).orElse(null); }
    public Entity getOwner() { return EntityUtils.getEntity(Entity.class, this.getWorld(), this.getOwnerUuid()); }
    public void setOwnerUuid(UUID uuid) { this.dataTracker.set(PARENT_UUID, Optional.ofNullable(uuid)); }
    @Override public boolean isCollidable() { return true; }   // players can't walk through it
    @Override public boolean canHit() { return false; }        // attacks pass through to the dragon
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldSave() { return false; }    // don't save it to the world
    public EntityDimensions getDimensions() {
        return EntityDimensions.fixed(this.dataTracker.get(DIMENSION_WIDTH), this.dataTracker.get(DIMENSION_HEIGHT));
    }

    public void setDimensions(float width, float height) {
        int prevWidth = Math.round(this.getDimensions().width());
        int prevHeight = Math.round(this.getDimensions().height());
        int roundWidth = Math.round(width);
        int roundHeight = Math.round(height);

        if (prevWidth == roundWidth && prevHeight == roundHeight) return;
        this.dataTracker.set(DIMENSION_WIDTH, width);
        this.dataTracker.set(DIMENSION_HEIGHT, height);
        this.calculateDimensions();
        this.calculateBoundingBox();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return CACHE;
    }

    @Override
    public double getTick(Object object) {
        return this.age;
    }
}
