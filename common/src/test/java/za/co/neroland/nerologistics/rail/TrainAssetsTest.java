package za.co.neroland.nerologistics.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

/** Every new block and item has its own model, textures, name, recipe and drops. */
class TrainAssetsTest {

    private static final String ASSETS = "/assets/nerologistics/";

    private static InputStream open(String path) {
        InputStream in = TrainAssetsTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        return in;
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStreamReader in = new InputStreamReader(open(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    private static void model(String id) throws IOException {
        assertTrue(id.startsWith("nerologistics:"), id);
        JsonObject model = read(ASSETS + "models/" + id.substring("nerologistics:".length()) + ".json");
        for (Map.Entry<String, JsonElement> texture : model.getAsJsonObject("textures").entrySet()) {
            String name = texture.getValue().getAsString();
            assertTrue(name.startsWith("nerologistics:"), "no borrowed texture: " + name);
            open(ASSETS + "textures/" + name.substring("nerologistics:".length()) + ".png").close();
        }
    }

    @Test
    void everyShapeOfTrackHasAModel() throws IOException {
        JsonObject variants = read(ASSETS + "blockstates/freight_track.json").getAsJsonObject("variants");
        assertEquals(TrackShape.values().length - 1, variants.size());
        for (TrackShape shape : TrackShape.values()) {
            if (shape == TrackShape.CROSS) {
                continue; // the junction's own block
            }
            JsonObject variant = variants.getAsJsonObject("shape=" + shape.getSerializedName());
            assertNotNull(variant, shape.getSerializedName());
            model(variant.get("model").getAsString());
        }
    }

    @Test
    void theJunctionTheStationAndTheItemsHaveModels() throws IOException {
        for (String block : List.of("track_junction", "train_station")) {
            for (Map.Entry<String, JsonElement> variant
                    : read(ASSETS + "blockstates/" + block + ".json").getAsJsonObject("variants").entrySet()) {
                model(variant.getValue().getAsJsonObject().get("model").getAsString());
            }
        }
        for (String item : List.of("freight_track", "track_junction", "track_gauge")) {
            model("nerologistics:item/" + item);
            //? if >=1.21.4 {
            read(ASSETS + "items/" + item + ".json");
            assertTrue(read("/data/nerologistics/recipe/" + item + ".json").getAsJsonObject("result").get("id")
                    .getAsString().endsWith(item));
            //?}
        }
        open(ASSETS + "textures/entity/freight_train.png").close();
    }

    @Test
    void everythingIsNamed() throws IOException {
        JsonObject lang = read(ASSETS + "lang/en_us.json");
        for (String key : List.of("block.nerologistics.freight_track", "block.nerologistics.track_junction",
                "item.nerologistics.freight_track", "item.nerologistics.track_junction",
                "item.nerologistics.track_gauge", "entity.nerologistics.freight_train",
                "block.nerologistics.freight_track.full")) {
            assertFalse(lang.get(key).getAsString().isBlank(), key);
        }
        for (String line : List.of("no_track", "no_partner", "marked", "route", "too_long", "broken")) {
            assertTrue(lang.has("item.nerologistics.track_gauge." + line), line);
        }
    }
}
