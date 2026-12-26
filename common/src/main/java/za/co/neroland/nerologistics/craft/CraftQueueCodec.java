package za.co.neroland.nerologistics.craft;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** How a Network Controller saves its crafting orders. */
public final class CraftQueueCodec {

    private static final Codec<CraftJob.StepState<CraftPattern>> STEP = RecordCodecBuilder.create(inst -> inst.group(
            CraftPattern.CODEC.fieldOf("pattern").forGetter(CraftJob.StepState::recipe),
            Codec.LONG.fieldOf("runs").forGetter(CraftJob.StepState::toStart),
            Codec.LONG.optionalFieldOf("owed", 0L).forGetter(CraftJob.StepState::owed)
    ).apply(inst, CraftJob.StepState::new));

    private static final Codec<CraftJob<CraftPattern>> JOB = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("id").forGetter(CraftJob::id),
            CraftPattern.CODEC.fieldOf("target").forGetter(CraftJob::target),
            Codec.LONG.fieldOf("amount").forGetter(CraftJob::amount),
            Codec.LONG.fieldOf("total").forGetter(CraftJob::totalRuns),
            STEP.listOf().fieldOf("steps").forGetter(CraftJob::steps),
            Codec.INT.optionalFieldOf("waited", 0).forGetter(CraftJob::waited)
    ).apply(inst, CraftJob::new));

    /** An order that no longer reads, such as one for an item of a removed mod, is left out; the others stay. */
    public static final Codec<List<CraftJob<CraftPattern>>> JOBS = LenientListCodec.of(JOB);

    private CraftQueueCodec() {
    }
}
