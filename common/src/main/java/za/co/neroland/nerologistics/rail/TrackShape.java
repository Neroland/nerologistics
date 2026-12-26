package za.co.neroland.nerologistics.rail;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import org.jetbrains.annotations.Nullable;

/**
 * How one block of track lies: which of its four sides a train can leave by, and which of them climbs. Pure.
 *
 * <p>The ordinal is part of the saved track map ({@link RailGraph#encode()}): add new shapes at the end only.
 */
public enum TrackShape implements StringRepresentable {
    NORTH_SOUTH("north_south", Direction.NORTH, Direction.SOUTH, false),
    EAST_WEST("east_west", Direction.EAST, Direction.WEST, false),
    NORTH_EAST("north_east", Direction.NORTH, Direction.EAST, false),
    NORTH_WEST("north_west", Direction.NORTH, Direction.WEST, false),
    SOUTH_EAST("south_east", Direction.SOUTH, Direction.EAST, false),
    SOUTH_WEST("south_west", Direction.SOUTH, Direction.WEST, false),
    ASCENDING_NORTH("ascending_north", Direction.NORTH, Direction.SOUTH, true),
    ASCENDING_SOUTH("ascending_south", Direction.SOUTH, Direction.NORTH, true),
    ASCENDING_EAST("ascending_east", Direction.EAST, Direction.WEST, true),
    ASCENDING_WEST("ascending_west", Direction.WEST, Direction.EAST, true),
    /** A Track Junction: level, and open on all four sides. */
    CROSS("cross", null, null, false);

    private static final TrackShape[] VALUES = values();

    private final String name;
    @Nullable
    private final Direction first;
    @Nullable
    private final Direction second;
    /** Whether the {@link #first} side is one block higher. */
    private final boolean climbs;

    TrackShape(String name, @Nullable Direction first, @Nullable Direction second, boolean climbs) {
        this.name = name;
        this.first = first;
        this.second = second;
        this.climbs = climbs;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /** Whether a train can leave by {@code side}. */
    public boolean opens(Direction side) {
        return this == CROSS ? side.getAxis().isHorizontal() : side == this.first || side == this.second;
    }

    /** Whether leaving by {@code side} leads one block up. */
    public boolean climbs(Direction side) {
        return this.climbs && side == this.first;
    }

    /** Whether this piece is a slope. */
    public boolean slope() {
        return this.climbs;
    }

    /** The shape saved under {@code ordinal}, or {@code null} when there is none. */
    @Nullable
    public static TrackShape byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
    }

    /** The level or climbing straight that leaves by {@code side}. */
    public static TrackShape straight(Direction side, boolean climbs) {
        if (climbs) {
            return switch (side) {
                case NORTH -> ASCENDING_NORTH;
                case SOUTH -> ASCENDING_SOUTH;
                case EAST -> ASCENDING_EAST;
                default -> ASCENDING_WEST;
            };
        }
        return side.getAxis() == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
    }

    /**
     * The one shape that joins two different sides, or {@code null} when no piece of track can: a curve is always
     * level, and a slope climbs on one side only.
     */
    @Nullable
    public static TrackShape joining(Direction a, boolean aClimbs, Direction b, boolean bClimbs) {
        if (a == b) {
            return null;
        }
        if (a == b.getOpposite()) {
            if (aClimbs && bClimbs) {
                return null;
            }
            return bClimbs ? straight(b, true) : straight(a, aClimbs);
        }
        if (aClimbs || bClimbs) {
            return null;
        }
        for (TrackShape shape : VALUES) {
            if (shape != CROSS && shape.opens(a) && shape.opens(b)) {
                return shape;
            }
        }
        return null;
    }

    public TrackShape rotate(Rotation rotation) {
        if (this.first == null || this.second == null) {
            return this;
        }
        TrackShape turned = joining(rotation.rotate(this.first), this.climbs, rotation.rotate(this.second), false);
        return turned == null ? this : turned;
    }

    public TrackShape mirror(Mirror mirror) {
        if (this.first == null || this.second == null) {
            return this;
        }
        TrackShape flipped = joining(mirror.mirror(this.first), this.climbs, mirror.mirror(this.second), false);
        return flipped == null ? this : flipped;
    }
}
