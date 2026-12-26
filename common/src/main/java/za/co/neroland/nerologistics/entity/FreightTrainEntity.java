package za.co.neroland.nerologistics.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * One vehicle of a Freight Train: the locomotive or a cargo car. It is only a picture of a haul: the goods stay in the
 * shipment queue, it is never saved, it cannot be ridden, pushed or hurt, and {@code rail.TrainHauls} moves it.
 */
public class FreightTrainEntity extends Entity {

    /** The most crates a cargo car shows. */
    public static final int MAX_CRATES = 6;

    private static final int LOCOMOTIVE = -1;
    /** Ticks without a word from the haul after which a vehicle removes itself. */
    private static final int ORPHAN_TICKS = 100;

    /** Crates on a cargo car, or {@link #LOCOMOTIVE}. */
    private static final EntityDataAccessor<Integer> LOAD =
            SynchedEntityData.defineId(FreightTrainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WAITING =
            SynchedEntityData.defineId(FreightTrainEntity.class, EntityDataSerializers.BOOLEAN);

    private int silent;
    private boolean still;

    //? if <26.3 {
    /*private final InterpolationHandler interpolation = new InterpolationHandler(this);
    *///?}

    @SuppressWarnings("this-escape")
    public FreightTrainEntity(EntityType<? extends FreightTrainEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Makes this the locomotive. */
    public void asLocomotive() {
        getEntityData().set(LOAD, LOCOMOTIVE);
    }

    /** Makes this a cargo car with {@code crates} on it. */
    public void asCar(int crates) {
        getEntityData().set(LOAD, Math.max(0, Math.min(crates, MAX_CRATES)));
    }

    /** Leaves it standing where it is until something removes it: the gallery and the demo world. */
    public void standStill() {
        this.still = true;
    }

    public boolean isLocomotive() {
        return getEntityData().get(LOAD) == LOCOMOTIVE;
    }

    public int crates() {
        return Math.max(0, getEntityData().get(LOAD));
    }

    /** Whether the train stands at broken track. */
    public boolean isWaiting() {
        return getEntityData().get(WAITING);
    }

    /** Moves the vehicle to {@code point}, looking along {@code heading}. */
    public void follow(Vec3 point, Vec3 heading, boolean waiting) {
        this.silent = 0;
        double flat = Math.sqrt(heading.x * heading.x + heading.z * heading.z);
        if (flat > 1.0E-4D) {
            setYRot((float) Math.toDegrees(Math.atan2(-heading.x, heading.z)));
            setXRot((float) -Math.toDegrees(Math.atan2(heading.y, flat)));
        }
        setPos(point.x, point.y, point.z);
        getEntityData().set(WAITING, waiting);
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOAD, LOCOMOTIVE);
        builder.define(WAITING, false);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        getEntityData().define(LOAD, LOCOMOTIVE);
        getEntityData().define(WAITING, false);
    }
    *///?}

    //? if >=26.3 {
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return net.minecraft.world.entity.LinearInterpolationHandler.create(this);
    }
    //?} else {
    /*public InterpolationHandler getInterpolation() {
        return this.interpolation;
    }
    *///?}
    //? if >=1.20.2 && <1.21.5 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.interpolation.interpolateTo(x, y, z, yRot, xRot, steps);
    }
    *///?}
    //? if <1.20.2 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.interpolation.interpolateTo(x, y, z, yRot, xRot, steps);
    }
    *///?}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            //? if <26.3 {
            /*if (this.interpolation.hasActiveInterpolation()) {
                this.interpolation.interpolate();
            }
            *///?}
            return;
        }
        if (!this.still && ++this.silent > ORPHAN_TICKS) {
            discard();
        }
    }

    @Override
    //? if >=1.21.2 {
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*public boolean hurt(DamageSource source, float amount) {
    *///?}
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    // Never saved (see ModEntities), so there is nothing to read or write.
    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
