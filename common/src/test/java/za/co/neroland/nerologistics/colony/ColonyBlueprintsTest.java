package za.co.neroland.nerologistics.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The Sorting Depot NeroLogistics ships for NeroColonies (0.11.0) under {@code data/nerologistics/nerocolonies/}:
 * three blueprint levels of a storage network joined to colony storage. They are data only (NeroLogistics never
 * depends on NeroColonies), so this test checks the contract NeroColonies applies when it loads them: only
 * {@code nerologistics:}, {@code nerolandcore:} and {@code nerocolonies:} blocks (or air), only those namespaces as
 * materials, at least one material, never a Starter Works, {@code upgrade_to} only inside {@code nerologistics};
 * plus what the generator promises: one connected duct spine with every networked fitting standing on it, one
 * controller with its modules joined to it, more colony boxes, modules and drive bays per level, and a lower
 * level's fittings on the same plot cells in the levels above. {@code tools/gen_colony_blueprints.py --check} is
 * the fuller structural check.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("nerologistics", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final List<String> LEVELS = List.of("sorting_depot_1", "sorting_depot_2", "sorting_depot_3");
    private static final String DUCT = "nerologistics:universal_duct";
    private static final String CONTROLLER = "nerologistics:network_controller";
    private static final String TERMINAL = "nerologistics:storage_terminal";
    private static final String DRIVE = "nerologistics:drive_bay";
    private static final String MODULE = "nerologistics:network_module";
    private static final Set<String> BOXES = Set.of("nerocolonies:colony_depot", "nerocolonies:storage_crate");
    private static final Set<String> NETWORKED = Set.of(CONTROLLER, TERMINAL, DRIVE,
            "nerocolonies:colony_depot", "nerocolonies:storage_crate");
    private static final Set<String> FIXTURES = Set.of(DUCT, CONTROLLER, TERMINAL, DRIVE, MODULE,
            "nerocolonies:colony_depot", "nerocolonies:storage_crate");

    /** Per level: colony boxes, terminals, drive bays, modules, ducts (counted from the shipped files). */
    private static final int[][] COUNTS = {
        {1, 1, 0, 0, 3},
        {3, 1, 1, 2, 6},
        {4, 2, 2, 4, 9},
    };

    private static Path resources() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            Path candidate = p.resolve("common/src/main/resources");
            if (Files.isDirectory(candidate.resolve("data/nerologistics"))) {
                return candidate;
            }
        }
        throw new IllegalStateException("resources not found above " + dir);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = resources().resolve("data/nerologistics/nerocolonies/blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files;
        try (Stream<Path> list = Files.list(folder)) {
            files = new ArrayList<>(list.filter(p -> p.toString().endsWith(".json")).toList());
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5), read(file));
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static int width(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().get(0).getAsString().length();
    }

    private static int depth(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().size();
    }

    /** Every placed cell as "x,y,z" to its full state. */
    private static Map<String, String> grid(JsonObject blueprint) {
        JsonObject palette = blueprint.getAsJsonObject("palette");
        JsonArray layers = blueprint.getAsJsonArray("layers");
        Map<String, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (palette.has(key)) {
                        out.put(x + "," + y + "," + z, palette.get(key).getAsString());
                    }
                }
            }
        }
        return out;
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    private static int[] coords(String key) {
        String[] parts = key.split(",");
        return new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
    }

    private static Set<String> cellsOf(Map<String, String> grid, Set<String> blocks) {
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid.entrySet()) {
            if (blocks.contains(blockId(cell.getValue()))) {
                out.add(cell.getKey());
            }
        }
        return out;
    }

    /** The cells of {@code within} reachable from {@code start} by face steps. */
    private static Set<String> flood(String start, Set<String> within) {
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(start);
        int[][] steps = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!queue.isEmpty()) {
            int[] c = coords(queue.poll());
            for (int[] d : steps) {
                String next = key(c[0] + d[0], c[1] + d[1], c[2] + d[2]);
                if (within.contains(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    /** Every fitted cell as "state@x,y,z" in plot cells: centred on X, flush with the plot's south edge. */
    private static Set<String> fittedCells(JsonObject blueprint, int plotWidth, int plotDepth) {
        int x0 = (plotWidth - width(blueprint)) / 2;
        int z0 = plotDepth - depth(blueprint);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid(blueprint).entrySet()) {
            if (FIXTURES.contains(blockId(cell.getValue()))) {
                int[] c = coords(cell.getKey());
                out.add(cell.getValue() + "@" + (c[0] + x0) + "," + c[1] + "," + (c[2] + z0));
            }
        }
        return out;
    }

    private static int count(JsonObject blueprint, Set<String> blocks) {
        return cellsOf(grid(blueprint), blocks).size();
    }

    @Test
    @DisplayName("three Sorting Depot levels, each keeping NeroColonies' mod-building rules")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(new TreeSet<>(LEVELS), all.keySet());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            String stage = json.get("stage").getAsString();
            assertTrue("settled".equals(stage) || "growing".equals(stage), id + " stage " + stage);
            assertEquals("storage", json.get("category").getAsString(), id + " category");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String block = blockId(palette.getValue().getAsString());
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                assertTrue(ALLOWED.contains(namespace(m.get("item").getAsString())), id + " material " + m);
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            int level = LEVELS.indexOf(id) + 1;
            assertEquals(level, json.get("level").getAsInt(), id + " level");
            if (level < LEVELS.size()) {
                assertEquals("nerologistics:" + LEVELS.get(level), json.get("upgrade_to").getAsString(), id);
            } else {
                assertFalse(json.has("upgrade_to"), id + " is the top level");
            }
        }
        assertFalse(Files.exists(resources().resolve("data/nerologistics/nerocolonies/tending")),
                "the Sorting Depot needs no tending file: nothing in it is fed or shares power");
    }

    @Test
    @DisplayName("every level has a full floor, fits NeroColonies' default limits, never shrinks and has a name")
    void shapeAndNames() throws IOException {
        JsonObject lang = read(resources().resolve("assets/nerologistics/lang/en_us.json"));
        Map<String, JsonObject> all = blueprints();
        int width = 0;
        int depth = 0;
        int bill = 0;
        for (String id : LEVELS) {
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            String name = json.get("name").getAsString();
            assertEquals("blueprint.nerologistics." + id, name);
            assertTrue(lang.has(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String key = String.valueOf(c);
                    assertTrue(palette.has(key) && !AIR.contains(blockId(palette.get(key).getAsString())),
                            id + " has a hole in its floor");
                }
            }
            assertTrue(width(json) >= width && depth(json) >= depth, id + " shrinks");
            width = width(json);
            depth = depth(json);
            int total = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                total += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(total > bill, id + "'s bill does not rise");
            bill = total;
        }
    }

    @Test
    @DisplayName("one duct spine under every networked fitting, one controller, its modules joined to it")
    void network() throws IOException {
        Map<String, JsonObject> all = blueprints();
        for (String id : LEVELS) {
            Map<String, String> grid = grid(all.get(id));
            Set<String> ducts = cellsOf(grid, Set.of(DUCT));
            assertFalse(ducts.isEmpty(), id + " has no duct");
            String first = ducts.iterator().next();
            Set<String> spine = flood(first, ducts);
            spine.add(first);
            assertEquals(ducts, spine, id + "'s ducts are not one spine");
            for (String cell : cellsOf(grid, NETWORKED)) {
                int[] c = coords(cell);
                assertTrue(ducts.contains(key(c[0], c[1] - 1, c[2])), id + ": " + grid.get(cell) + " at " + cell
                        + " does not stand on a duct");
            }
            Set<String> controllers = cellsOf(grid, Set.of(CONTROLLER));
            assertEquals(1, controllers.size(), id + " controllers");
            Set<String> modules = cellsOf(grid, Set.of(MODULE));
            Set<String> cluster = new HashSet<>(modules);
            String controller = controllers.iterator().next();
            cluster.add(controller);
            Set<String> joined = flood(controller, cluster);
            joined.remove(controller);
            assertEquals(modules, joined, id + ": a network module is not joined to the controller");
        }
    }

    @Test
    @DisplayName("each level adds colony boxes, modules and drive bays, and keeps the fittings below in place")
    void fittingsGrowAndStay() throws IOException {
        Map<String, JsonObject> all = blueprints();
        JsonObject top = all.get(LEVELS.get(LEVELS.size() - 1));
        int plotWidth = width(top);
        int plotDepth = depth(top);
        for (int i = 0; i < LEVELS.size(); i++) {
            JsonObject level = all.get(LEVELS.get(i));
            String id = LEVELS.get(i);
            assertEquals(COUNTS[i][0], count(level, BOXES), id + " colony boxes");
            assertEquals(COUNTS[i][1], count(level, Set.of(TERMINAL)), id + " terminals");
            assertEquals(COUNTS[i][2], count(level, Set.of(DRIVE)), id + " drive bays");
            assertEquals(COUNTS[i][3], count(level, Set.of(MODULE)), id + " network modules");
            assertEquals(COUNTS[i][4], count(level, Set.of(DUCT)), id + " ducts");
            assertEquals(1, count(level, Set.of("nerocolonies:colony_depot")), id + " has one Colony Depot");
            if (i > 0) {
                JsonObject below = all.get(LEVELS.get(i - 1));
                assertTrue(count(level, BOXES) > count(below, BOXES), id + " adds no colony box");
                assertTrue(count(level, Set.of(MODULE)) > count(below, Set.of(MODULE)), id + " adds no module");
                assertTrue(count(level, Set.of(DRIVE)) > count(below, Set.of(DRIVE)), id + " adds no drive bay");
            }
            for (int j = i + 1; j < LEVELS.size(); j++) {
                Set<String> lower = fittedCells(level, plotWidth, plotDepth);
                Set<String> upper = fittedCells(all.get(LEVELS.get(j)), plotWidth, plotDepth);
                assertTrue(upper.containsAll(lower), id + "'s fittings move in " + LEVELS.get(j));
            }
        }
    }
}
