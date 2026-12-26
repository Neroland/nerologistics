package za.co.neroland.nerologistics.rail;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerologistics.NeroLogisticsCommon;

/**
 * The saved track map of one dimension ({@link RailGraph}). World data only: positions and shapes, never who laid
 * them.
 */
public final class RailData extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "freight_track");

    public static final SavedDataType<RailData> TYPE = SavedDataCompat.type(ID, RailData::new, codec());

    /** The maps in use, so laying a long line does not run the guarded load for every block. */
    private static final Map<ResourceKey<Level>, RailData> OPEN = new HashMap<>();

    private final RailGraph graph;

    public RailData() {
        this(new RailGraph());
    }

    private RailData(RailGraph graph) {
        this.graph = graph;
    }

    public static RailData get(ServerLevel level) {
        RailData open = OPEN.get(level.dimension());
        return open != null ? open : refresh(level);
    }

    /** The guarded load, which also keeps Core's recovery copy fresh. */
    static RailData refresh(ServerLevel level) {
        RailData data = SavedDataRecovery.get(level, TYPE, RailData::new, ID.toString());
        OPEN.put(level.dimension(), data);
        return data;
    }

    static List<ResourceKey<Level>> open() {
        return List.copyOf(OPEN.keySet());
    }

    /** Forget the open maps (server-stopped reset). */
    public static void clearCache() {
        OPEN.clear();
    }

    public RailGraph graph() {
        return this.graph;
    }

    private static Codec<RailData> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                Codec.LONG_STREAM.fieldOf("runs").forGetter(data -> Arrays.stream(data.graph.encode()))
        ).apply(inst, runs -> new RailData(RailGraph.decode(runs.toArray()))));
    }
}
