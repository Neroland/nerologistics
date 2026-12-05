package za.co.neroland.nerologistics.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerologistics.conduit.DronePortBlockEntity;
import za.co.neroland.nerologistics.transport.InventoryTransfer;

/**
 * A non-living delivery drone. Dispatched by a drone hub with a cargo stack and a target position; flies
 * straight to the target (a cached point — no per-tick pathfinding), deposits its cargo into the
 * {@link Container} there (dropping any remainder), then despawns. A failsafe age bounds its lifetime so
 * a stranded drone never lingers. Movement is server-authoritative; the client just interpolates the
 * tracked position.
 */
public class DeliveryDroneEntity extends Entity {

    private static final int MAX_AGE_TICKS = 6_000;
    private static final double SPEED = 0.4D;
    private static final double ARRIVE_DISTANCE = 1.2D;

    private BlockPos homePos = BlockPos.ZERO;
    private BlockPos targetPos = BlockPos.ZERO;
    private ItemStack cargo = ItemStack.EMPTY;
    private int age;
    /** False until a hub assigns a route; an unassigned (e.g. /summon'ed) drone just hovers. */
    private boolean dispatched;

    @SuppressWarnings("this-escape")
    public DeliveryDroneEntity(EntityType<? extends DeliveryDroneEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Configure a freshly-created drone and place it at its home hub. Call before {@code addFreshEntity}. */
    public void dispatch(BlockPos home, BlockPos target, ItemStack cargo) {
        this.homePos = home.immutable();
        this.targetPos = target.immutable();
        this.cargo = cargo.copy();
        this.dispatched = true;
        this.setPos(home.getX() + 0.5D, home.getY() + 0.5D, home.getZ() + 0.5D);
    }

    public BlockPos homePos() {
        return this.homePos;
    }

    /** Where this drone is flying to (its cached target point). Meaningful only while {@link #isDispatched()}. */
    public BlockPos targetPos() {
        return this.targetPos;
    }

    /** Whether a port or hub assigned this drone a route; an unassigned drone just hovers. */
    public boolean isDispatched() {
        return this.dispatched;
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    //?} else {
    /*@Override
    protected void defineSynchedData() {
    *///?}
        // No synced state: the client renders from the tracked position only.
    }

    @Override
    //? if >=1.21.2 {
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*public boolean hurt(DamageSource source, float amount) {
    *///?}
        // A delivery drone is an inert courier — it ignores all damage.
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (++this.age > MAX_AGE_TICKS) {
            dropCargo();
            notifyHomePort();
            discard();
            return;
        }
        if (!this.dispatched) {
            return; // unassigned (e.g. /summon'ed) — hover in place until the failsafe age
        }
        Vec3 target = Vec3.atCenterOf(this.targetPos);
        Vec3 here = position();
        Vec3 diff = target.subtract(here);
        double dist = diff.length();
        if (dist < ARRIVE_DISTANCE) {
            deliver();
            notifyHomePort();
            discard();
            return;
        }
        Vec3 step = diff.scale(Math.min(SPEED, dist) / dist);
        setPos(here.x + step.x, here.y + step.y, here.z + step.z);
    }

    private void deliver() {
        if (this.cargo.isEmpty()) {
            return;
        }
        Container dest = InventoryTransfer.containerAt(level(), this.targetPos);
        if (dest != null) {
            int moved = InventoryTransfer.insert(dest, Direction.DOWN, this.cargo, this.cargo.getCount());
            this.cargo.shrink(moved);
        }
        dropCargo();
    }

    /**
     * Tell the origin drone port its lane is free again (in-flight counter decrement). Skipped
     * gracefully when the port's chunk is unloaded or the block is gone — the port's counter
     * self-heals from such drift after a stale window. Drone-hub drones pass through unaffected
     * (their home is a {@code DroneHubBlockEntity}, which still counts live entities).
     */
    private void notifyHomePort() {
        if (!this.dispatched || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverLevel.isLoaded(this.homePos)) {
            return; // port not loaded — skip; the port re-zeroes stale counts on its own
        }
        if (serverLevel.getBlockEntity(this.homePos) instanceof DronePortBlockEntity port) {
            port.onDroneGone();
        }
    }

    private void dropCargo() {
        if (!this.cargo.isEmpty()) {
            Containers.dropItemStack(level(), this.targetPos.getX() + 0.5D, this.targetPos.getY() + 0.5D,
                    this.targetPos.getZ() + 0.5D, this.cargo);
            this.cargo = ItemStack.EMPTY;
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        ValueInput input = ValueInput.of(tag, this.registryAccess());
    *///?}
        this.homePos = new BlockPos(input.getIntOr("HomeX", 0), input.getIntOr("HomeY", 0),
                input.getIntOr("HomeZ", 0));
        this.targetPos = new BlockPos(input.getIntOr("TgtX", 0), input.getIntOr("TgtY", 0),
                input.getIntOr("TgtZ", 0));
        this.cargo = input.read("Cargo", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.age = input.getIntOr("Age", 0);
        this.dispatched = input.getIntOr("Dispatched", 0) != 0;
    }

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    //?} else {
    /*@Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        ValueOutput output = ValueOutput.of(tag, this.registryAccess());
    *///?}
        output.putInt("HomeX", this.homePos.getX());
        output.putInt("HomeY", this.homePos.getY());
        output.putInt("HomeZ", this.homePos.getZ());
        output.putInt("TgtX", this.targetPos.getX());
        output.putInt("TgtY", this.targetPos.getY());
        output.putInt("TgtZ", this.targetPos.getZ());
        output.store("Cargo", ItemStack.OPTIONAL_CODEC, this.cargo);
        output.putInt("Age", this.age);
        output.putInt("Dispatched", this.dispatched ? 1 : 0);
    }
}
