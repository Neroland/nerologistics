package za.co.neroland.nerologistics.link;

//? if <1.20.5 {
/*import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrainRun;
import za.co.neroland.nerologistics.ship.CargoManifest;

/^ How a haul on track is saved, and what the companion app is told; the older lines can run it without a game. ^/
class LegacyTrackedHaulTest {

    private static final TrackRoute ROUTE = TrackRoute.of(List.of(new BlockPos(1, 64, 0), new BlockPos(2, 64, 0),
            new BlockPos(3, 64, 0), new BlockPos(4, 64, 0), new BlockPos(5, 64, 0)));

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CargoManifest haul(Optional<TrainRun> run) {
        return new CargoManifest(List.of(), Level.OVERWORLD, new BlockPos(0, 64, 0), Level.OVERWORLD,
                new BlockPos(6, 64, 0), 1_000L, 1_100L, run);
    }

    private static JsonObject save(CargoManifest manifest) {
        return CargoManifest.CODEC.encodeStart(JsonOps.INSTANCE, manifest).result().orElseThrow().getAsJsonObject();
    }

    private static CargoManifest load(JsonObject saved) {
        return CargoManifest.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow();
    }

    @Test
    void aTrainSurvivesASaveAndAnOlderHaulStillLoads() {
        JsonObject tracked = save(haul(Optional.of(TrainRun.depart(7L, ROUTE, 1_000L, 100L))));
        TrainRun back = load(tracked).run().orElseThrow();
        assertEquals(7L, back.id());
        assertEquals(ROUTE.length(), back.route().length());
        assertEquals(tracked, save(load(tracked)));

        JsonObject plain = save(haul(Optional.empty()));
        assertFalse(plain.has("train"), "a haul without track is saved the way 0.18.0 saved it");
        assertEquals(haul(Optional.empty()), load(plain));
    }

    @Test
    void theAppGetsLengthsAndTimesAndNeverAPosition() {
        TrainRun run = TrainRun.depart(7L, ROUTE, 1_000L, 100L);
        JsonObject row = NeroLogisticsLinkTrains.row(haul(Optional.of(run)), run, 1_050L, 2_400);
        assertEquals(Set.of("id", "track_blocks", "progress", "stacks", "items", "state", "eta_ticks", "eta_seconds"),
                row.keySet());
        assertEquals(5, row.get("track_blocks").getAsInt());
        assertEquals(0.5D, row.get("progress").getAsDouble(), 1.0E-6D);
        assertEquals("RUNNING", row.get("state").getAsString());
        assertEquals(50L, row.get("eta_ticks").getAsLong());
    }
}
*///?}
