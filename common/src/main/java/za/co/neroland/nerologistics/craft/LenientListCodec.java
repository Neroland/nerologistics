package za.co.neroland.nerologistics.craft;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;

/** A list that skips the entries it cannot read instead of failing as a whole. */
final class LenientListCodec {

    private LenientListCodec() {
    }

    static <T> Codec<List<T>> of(Codec<T> element) {
        return Codec.of(element.listOf(), new Decoder<List<T>>() {
            @Override
            public <D> DataResult<Pair<List<T>, D>> decode(DynamicOps<D> ops, D input) {
                return ops.getStream(input).map(entries -> {
                    List<T> read = new ArrayList<>();
                    entries.forEach(entry -> element.parse(ops, entry).result().ifPresent(read::add));
                    return Pair.of(List.copyOf(read), ops.empty());
                });
            }
        });
    }
}
