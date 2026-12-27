package za.co.neroland.nerologistics.freight;

//? if <1.20.5 {
/*import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.freight.FreightConformance;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerologistics.rail.RailGraph;

/^ The train provider on real items; the older lines are where a plain JVM has them ready. ^/
class LegacyTrainFreightTest {

    private static final BlockPos HERE = FreightPlanTest.at(0, 0);
    private static final BlockPos THERE = FreightPlanTest.at(200, 0);
    private static final FreightPlace FROM = new FreightPlace(Level.OVERWORLD, new BlockPos(-20, 80, 9), 32);
    private static final FreightPlace TO = new FreightPlace(Level.OVERWORLD, new BlockPos(210, 50, 0), 32);
    private static final FreightPlace NOWHERE = new FreightPlace(Level.OVERWORLD, new BlockPos(5_000, 64, 0), 32);
    /^ One tick for each block of track. ^/
    private static final long TRIP = 198L;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /^ A world without a game: a clock, a track map and the stations that were taken away unseen. ^/
    private static final class FakeWorld implements TrainFreight.World {
        private FreightDesk desk = new FreightDesk();
        private final RailGraph graph = new RailGraph();
        private final Set<BlockPos> missing = new HashSet<>();
        private long now = 1_000L;

        FakeWorld() {
            this.desk.station(Level.OVERWORLD, HERE, "");
            this.desk.station(Level.OVERWORLD, THERE, "");
            FreightPlanTest.lay(this.graph, 1, 199, 0);
        }

        @Override
        public FreightDesk desk(MinecraftServer server) {
            return this.desk;
        }

        @Override
        public long now(MinecraftServer server) {
            return this.now;
        }

        @Override
        public long runId(MinecraftServer server) {
            return 7L;
        }

        @Override
        public boolean stands(MinecraftServer server, GlobalPos station) {
            return !this.missing.contains(station.pos());
        }

        @Override
        public FreightPlan.Track track(MinecraftServer server, ResourceKey<Level> dimension) {
            return FreightPlanTest.track(this.graph);
        }

        @Override
        public void handled(MinecraftServer server, GlobalPos station) {
        }

        void reload() {
            JsonElement saved = FreightDesk.codec().encodeStart(JsonOps.INSTANCE, this.desk).result().orElseThrow();
            this.desk = FreightDesk.codec().parse(JsonOps.INSTANCE, saved).result().orElseThrow();
            assertEquals(saved, FreightDesk.codec().encodeStart(JsonOps.INSTANCE, this.desk).result().orElseThrow());
        }
    }

    private final FakeWorld world = new FakeWorld();
    private final TrainFreight trains = new TrainFreight(this.world);

    private static List<ItemStack> goods() {
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamageValue(7);
        return List.of(new ItemStack(Items.BREAD, 64), pick);
    }

    private long ship() {
        return this.trains.accept(null, FROM, TO, goods()).orElseThrow();
    }

    private FreightState state(long number) {
        return this.trains.status(null, number).state();
    }

    private void pass(long ticks) {
        this.world.now += ticks;
        this.trains.settle(null, this.world.now);
    }

    private void goodsAreWhole(long number) {
        List<ItemStack> got = this.trains.collect(null, number);
        assertEquals(2, got.size());
        for (int i = 0; i < got.size(); i++) {
            assertTrue(ItemStack.matches(goods().get(i), got.get(i)));
        }
        assertTrue(this.trains.collect(null, number).isEmpty());
    }

    @Test
    void itKeepsCoresContractWithAndWithoutTrack() {
        new FreightConformance(this.trains, null, FROM, TO, NOWHERE, LegacyTrainFreightTest::goods)
                .verify(number -> pass(TRIP));
        for (int x = 1; x < 200; x++) {
            this.world.graph.remove(FreightPlanTest.at(x, 0));
        }
        new FreightConformance(this.trains, null, FROM, TO, NOWHERE, LegacyTrainFreightTest::goods)
                .verify(number -> pass(400L));
    }

    @Test
    void aStationThatIsGoneSendsTheGoodsBack() {
        long first = ship();
        this.world.desk.stationGone(Level.OVERWORLD, THERE);
        pass(TRIP - 1);
        assertEquals(FreightState.MOVING, state(first));
        pass(1);
        assertEquals(FreightState.RETURNED, state(first));
        goodsAreWhole(first);
        assertTrue(this.trains.quote(null, FROM, TO).isEmpty());

        this.world.desk.station(Level.OVERWORLD, THERE, "");
        long second = ship();
        this.world.missing.add(HERE);
        pass(TRIP);
        assertEquals(FreightState.RETURNED, state(second));
        assertFalse(this.world.desk.stands(GlobalPos.of(Level.OVERWORLD, HERE)), "the record is put right");
        goodsAreWhole(second);
    }

    @Test
    void aTripSurvivesASave() {
        long number = ship();
        pass(50);
        this.world.reload();
        assertEquals(1, this.world.desk.hauls().size());
        assertEquals(1, this.world.desk.underWay(Level.OVERWORLD, THERE));
        assertTrue(this.world.desk.hauls().get(0).run().isPresent());
        assertEquals(FreightState.MOVING, state(number));
        pass(TRIP - 50);
        assertEquals(FreightState.ARRIVED, state(number));
        assertTrue(this.world.desk.hauls().isEmpty());
        this.world.reload();
        goodsAreWhole(number);
        assertTrue(number < ship(), "a number is never used again");
    }

    @Test
    void aBreakInTheTrackDelaysTheGoodsAndARepairSendsThemOn() {
        long number = ship();
        BlockPos gap = FreightPlanTest.at(150, 0);
        pass(50);
        this.world.graph.remove(gap);
        this.world.desk.trackChanged(Level.OVERWORLD, gap, this.world.graph, this.world.now, 2_400L, 2L);
        assertTrue(this.trains.status(null, number).arrives() > 1_000L + 2_400L);
        pass(TRIP);
        assertEquals(FreightState.MOVING, state(number), "it waits at the gap");
        FreightPlanTest.lay(this.world.graph, 150, 150, 0);
        this.world.desk.trackChanged(Level.OVERWORLD, gap, this.world.graph, this.world.now, 2_400L, 2L);
        pass(60);
        assertEquals(FreightState.ARRIVED, state(number));
        goodsAreWhole(number);
    }

    @Test
    void placesInAnotherDimensionOrOnTheSameGroundGetNoQuote() {
        assertEquals(TRIP, this.trains.quote(null, FROM, TO).orElseThrow().ticks());
        assertTrue(this.trains.quote(null, FROM, new FreightPlace(Level.NETHER, TO.centre(), 32)).isEmpty());
        assertTrue(this.trains.quote(null, new FreightPlace(Level.OVERWORLD, HERE, 300), TO).isEmpty());
    }
}
*///?}
