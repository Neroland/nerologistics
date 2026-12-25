package za.co.neroland.nerologistics.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Saved orders: one that no longer reads must not take the others with it. */
class LenientListCodecTest {

    private static final Codec<List<Integer>> NUMBERS = LenientListCodec.of(Codec.INT);

    @Test
    @DisplayName("an unreadable entry is skipped and the order of the rest is kept")
    void skipsWhatItCannotRead() {
        assertEquals(List.of(3, 1), NUMBERS.parse(JsonOps.INSTANCE, JsonParser.parseString("[3, \"gone\", {}, 1]"))
                .result().orElseThrow());
    }

    @Test
    @DisplayName("what is written reads back the same")
    void roundTrip() {
        var saved = NUMBERS.encodeStart(JsonOps.INSTANCE, List.of(5, 6, 7)).result().orElseThrow();
        assertEquals(List.of(5, 6, 7), NUMBERS.parse(JsonOps.INSTANCE, saved).result().orElseThrow());
    }
}
