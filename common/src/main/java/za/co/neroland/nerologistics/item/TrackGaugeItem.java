package za.co.neroland.nerologistics.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerologistics.conduit.TrainStationBlockEntity;
import za.co.neroland.nerologistics.freight.FreightDesk;
import za.co.neroland.nerologistics.rail.RailGraph;
import za.co.neroland.nerologistics.rail.RailNetwork;
import za.co.neroland.nerologistics.rail.TrackRoute;
import za.co.neroland.nerologistics.rail.TrainTimes;
import za.co.neroland.nerologistics.registry.ModDataComponents;

/**
 * Track Gauge: reads a line of Freight Track. Used on a Train Station it tells how long the track to the partner
 * station is, or where it is broken. Used on track it marks a start, and the next piece it is used on is measured from
 * there. It also puts the saved track map right wherever it looks. The mark is a block position on the item, never an
 * identity.
 */
public class TrackGaugeItem extends Item {

    /** How far from the player the route is lit up, and the most lights shown. */
    private static final double SHOW_RANGE = 48.0D;
    private static final int MAX_LIGHTS = 160;

    public TrackGaugeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean station = level.getBlockEntity(pos) instanceof TrainStationBlockEntity;
        if (!station && RailNetwork.shapeOf(level.getBlockState(pos)) == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && context.getPlayer() instanceof ServerPlayer player) {
            if (level.getBlockEntity(pos) instanceof TrainStationBlockEntity from) {
                readStation(server, player, from);
            } else {
                readTrack(server, player, context.getItemInHand(), pos.immutable());
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void readStation(ServerLevel level, ServerPlayer player, TrainStationBlockEntity station) {
        if (TrainStationItem.carriesTrade()) {
            tell(player, "colony", FreightDesk.cached(level.getServer())
                    .underWay(level.dimension(), station.getBlockPos()));
        }
        List<BlockPos> starts = RailNetwork.beside(level, station.getBlockPos());
        if (starts.isEmpty()) {
            tell(player, "no_track");
            return;
        }
        starts.forEach(start -> RailNetwork.survey(level, start));
        List<BlockPos> goals = new ArrayList<>();
        for (TrainStationBlockEntity partner : station.partners(level, station.mode().other())) {
            List<BlockPos> beside = RailNetwork.beside(level, partner.getBlockPos());
            beside.forEach(goal -> RailNetwork.survey(level, goal));
            goals.addAll(beside);
        }
        if (goals.isEmpty()) {
            tell(player, "no_partner", RailNetwork.graph(level).reachable(starts).size());
            return;
        }
        report(level, player, starts, goals);
    }

    private static void readTrack(ServerLevel level, ServerPlayer player, ItemStack gauge, BlockPos pos) {
        RailNetwork.survey(level, pos);
        GlobalPos mark = ModDataComponents.TRACK_MARK.get(gauge);
        if (mark == null || !mark.dimension().equals(level.dimension()) || mark.pos().equals(pos)) {
            ModDataComponents.TRACK_MARK.set(gauge, GlobalPos.of(level.dimension(), pos));
            tell(player, "marked", RailNetwork.graph(level).reachable(List.of(pos)).size());
            return;
        }
        ModDataComponents.TRACK_MARK.remove(gauge);
        report(level, player, List.of(mark.pos()), List.of(pos));
    }

    private static void report(ServerLevel level, ServerPlayer player, List<BlockPos> starts, List<BlockPos> goals) {
        TrackRoute route = RailNetwork.route(level, starts, goals);
        if (route != null) {
            tell(player, "route", route.length(),
                    String.format(Locale.ROOT, "%.1f", TrainTimes.byTrack(route) / 20.0D));
            light(level, player, route);
            return;
        }
        BlockPos end = RailNetwork.graph(level).brokenAt(starts, goals);
        if (end == null) {
            tell(player, "too_long", RailGraph.MAX_ROUTE);
            return;
        }
        tell(player, "broken", end.getX(), end.getY(), end.getZ());
        show(level, player, ParticleTypes.FLAME, Vec3.atCenterOf(end), 12, 0.25D);
    }

    private static void light(ServerLevel level, ServerPlayer player, TrackRoute route) {
        int shown = 0;
        for (int i = 0; i <= route.end() && shown < MAX_LIGHTS; i++) {
            Vec3 point = route.point(i).add(0.0D, 0.3D, 0.0D);
            if (player.distanceToSqr(point) <= SHOW_RANGE * SHOW_RANGE) {
                show(level, player, ParticleTypes.END_ROD, point, 1, 0.0D);
                shown++;
            }
        }
    }

    /** Particles that only {@code player} sees. */
    private static void show(ServerLevel level, ServerPlayer player, ParticleOptions particle, Vec3 at, int count,
            double spread) {
        //? if >=1.21.4 {
        level.sendParticles(player, particle, true, false, at.x, at.y, at.z, count, spread, spread, spread, 0.0D);
        //?} else {
        /*level.sendParticles(player, particle, true, at.x, at.y, at.z, count, spread, spread, spread, 0.0D);
        *///?}
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("item.nerologistics.track_gauge." + key, args));
    }
}
