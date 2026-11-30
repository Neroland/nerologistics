package za.co.neroland.nerologistics.item;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Every conduit's tooltip says what it carries and what it does not, in short lines. */
class ConduitBlockItemTest {
    @Test void everyConduitTooltipIsTranslatedAndShort() {
        var stream = getClass().getClassLoader().getResourceAsStream("assets/nerologistics/lang/en_us.json");
        assertNotNull(stream);
        JsonObject lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String conduit : new String[] {"universal_duct", "item_duct", "fluid_duct", "energy_cable"}) {
            for (String line : new String[] {".carries", ".not"}) {
                // Spelled out rather than calling ConduitBlockItem.keyPrefix: loading an Item subclass needs a bootstrapped game.
                String key = "tooltip.nerologistics." + conduit + line;
                assertTrue(lang.has(key), key);
                assertTrue(lang.get(key).getAsString().length() <= 40, key);
            }
        }
        assertTrue(lang.has("tooltip.nerologistics.conduit.faces"));
    }
}
