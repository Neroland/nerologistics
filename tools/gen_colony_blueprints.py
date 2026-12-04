#!/usr/bin/env python3
"""Generate NeroLogistics' colony building for NeroColonies: the Sorting Depot (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0+) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroLogistics ships one chain there, the Sorting Depot, levels I to III. It is data only: NeroLogistics never
depends on NeroColonies, and nothing here gates a NeroLogistics block, recipe or item.

What it is: a NeroLogistics storage network laid into a colony building and joined to colony storage. A spine of
Universal Ducts runs under the floor along one row; every fitting in that row stands on the spine. The colony
boxes in the row (a Colony Depot from level I, Storage Crates from level II) are windows onto the colony's one
stock, and a duct reads a box like any other inventory, so the Storage Terminals in the row show and move the
colony's goods. The Network Controller manages the line; Network Modules beside it raise its throughput while it
is powered (a colony Power House feeds it through colony power sharing; without power it still manages the line
at base speed). Drive Bays from level II are room for storage cells. There is no tending file: nothing here
needs feeding and nothing is a power source.

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``nerologistics:``,
``nerolandcore:`` and ``nerocolonies:`` blocks plus air, only those namespaces as materials, at least one
material, never ``"stage": "founding"``, ``upgrade_to`` only inside ``nerologistics``); every block a registered
NeroLogistics block with an item; NeroColonies' default size limits; a full floor; a south entrance; a walkable
way to every colony block and every fitting; block light of at least 1 on every roofed cell a mob could stand on
(reachable or not); no floating block; upgrades never shrink; the fitted cells of a level (ducts, boxes,
machines, modules) standing on the same plot cell, in the same state, in every higher level (an upgrade never
replaces a block entity); per level one connected duct spine, every networked fitting standing on it, exactly one
controller, every module joined to it, and more colony boxes, modules and drive bays than the level below; a
bill that rises per level; stage settled or growing; display names in ``en_us``. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of a chain is its top level's footprint; a lower level stands
centred on X and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
OUT_DIR = os.path.join(RES, "data", "nerologistics", "nerocolonies", "blueprints")
LANG = os.path.join(RES, "assets", "nerologistics", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "nerologistics", "blockstates")
ITEMS = os.path.join(RES, "assets", "nerologistics", "items")

OWN = "nerologistics"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)


def nl(s):
    return "nerologistics:" + s


def core(s):
    return "nerolandcore:" + s


def nc(s):
    return "nerocolonies:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


# --------------------------------------------------------------------------- blocks

# Building blocks: plain full cubes with no block entity, nothing that moves, spreads or ticks.
FLOOR = core("nero_alloy_block")
WALL = core("nero_alloy_block")
TRIM = core("starsteel_block")
WINDOW = core("plasma_glass_block")     # a steady block light of 4
ROOF = core("nero_alloy_block")
LIGHT = core("void_crystal_block")      # a steady block light of 6

# The network. Ducts run in the floor under the fitted row; every fitting stands on one.
DUCT = nl("universal_duct")
CONTROLLER = nl("network_controller[facing=south]")
TERMINAL = nl("storage_terminal[facing=south]")
DRIVE = nl("drive_bay[facing=south]")
MODULE = nl("network_module")
DEPOT = nc("colony_depot")
CRATE = nc("storage_crate")

COLONY_BOXES = {nc("colony_depot"), nc("storage_crate")}
NETWORKED = {nl("network_controller"), nl("storage_terminal"), nl("drive_bay")} | COLONY_BOXES
BLOCK_ENTITIES = NETWORKED | {DUCT}
FIXTURES = BLOCK_ENTITIES | {MODULE}       # priced one for one, and never move between levels
REACHABLE = NETWORKED | {MODULE}           # a walker must be able to stand beside each

# --------------------------------------------------------------------------- the chain

H = 5                          # floor, three layers of room, roof
PLOT = (13, 11)
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge (z = 10).
FOOTPRINTS = {1: (2, 4, 10, 10), 2: (1, 2, 11, 10), 3: (0, 0, 12, 10)}
DOOR = (5, 7)                  # plot x range of the south doorway, every level
ROW = 5                        # plot z of the fitted row, against level I's north wall

# (level first placed, plot x, layer, plot z, state). The fitted row runs west to east along z = ROW, each
# fitting on a duct in the floor below it. Modules cluster west of and above the controller, never on the spine.
FITTINGS = [
    # level I: the controller, a terminal and one window onto colony storage
    (1, 3, 0, ROW, DUCT), (1, 4, 0, ROW, DUCT), (1, 5, 0, ROW, DUCT),
    (1, 3, 1, ROW, CONTROLLER), (1, 4, 1, ROW, TERMINAL), (1, 5, 1, ROW, DEPOT),
    # level II: two Storage Crates (more windows and more colony storage), a Drive Bay, two modules
    (2, 6, 0, ROW, DUCT), (2, 7, 0, ROW, DUCT), (2, 8, 0, ROW, DUCT),
    (2, 6, 1, ROW, CRATE), (2, 7, 1, ROW, CRATE), (2, 8, 1, ROW, DRIVE),
    (2, 2, 1, ROW, MODULE), (2, 3, 2, ROW, MODULE),
    # level III: a third crate, a second Drive Bay, a second terminal at the east end, two more modules
    (3, 9, 0, ROW, DUCT), (3, 10, 0, ROW, DUCT), (3, 11, 0, ROW, DUCT),
    (3, 9, 1, ROW, CRATE), (3, 10, 1, ROW, DRIVE), (3, 11, 1, ROW, TERMINAL),
    (3, 1, 1, ROW, MODULE), (3, 2, 2, ROW, MODULE),
]

NAMES = {1: "Sorting Depot I", 2: "Sorting Depot II", 3: "Sorting Depot III"}
STAGE = {1: "settled", 2: "growing", 3: "growing"}
DEPOT_SLOTS, CRATE_SLOTS = 18, 27   # what each box adds to colony storage (NeroColonies' ColonyStorageBlocks)


def bid_of(level):
    return "sorting_depot_%d" % level


class B:
    """A voxel grid of a fixed footprint. Unset cells at or below CLEAR_UP_TO are air, above are holes."""

    def __init__(self, w, d):
        self.w = w
        self.d = d
        self.c = {}

    def inside(self, x, z):
        return 0 <= x < self.w and 0 <= z < self.d

    def set(self, x, y, z, s):
        if not self.inside(x, z) or y < 0 or y >= H:
            raise SystemExit("cell (%d,%d,%d) outside %dx%dx%d" % (x, y, z, self.w, H, self.d))
        self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))

    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    self.set(x, y, z, s)


def y_window(x, z, w, d):
    """A window every other wall cell, never beside a corner and never in the south wall (the doorway's)."""
    if z == d - 1:
        return False
    if z == 0:
        return 2 <= x <= w - 3 and x % 2 == 0
    return 2 <= z <= d - 3 and z % 2 == 0


def depot(level):
    """One level of the Sorting Depot, in its own coordinates."""
    x0, z0, x1, z1 = FOOTPRINTS[level]
    w, d = x1 - x0 + 1, z1 - z0 + 1
    b = B(w, d)
    b.fill(0, 0, 0, w - 1, 0, d - 1, FLOOR)
    b.fill(0, 1, 0, w - 1, 3, d - 1, AIR)
    for x in range(w):
        for z in range(d):
            if x in (0, w - 1) or z in (0, d - 1):
                corner = x in (0, w - 1) and z in (0, d - 1)
                for y in (1, 2, 3):
                    b.set(x, y, z, TRIM if corner else WALL)
                if not corner and y_window(x, z, w, d):
                    b.set(x, 2, z, WINDOW)
            b.set(x, 4, z, ROOF)
    for x in range(w):
        b.set(x, 4, 0, TRIM)
        b.set(x, 4, d - 1, TRIM)
    for z in range(d):
        b.set(0, 4, z, TRIM)
        b.set(w - 1, 4, z, TRIM)
    for px in rng(*DOOR):
        for y in (1, 2):
            b.set(px - x0, y, d - 1, AIR)
    for tier, px, y, pz, state in FITTINGS:
        if tier <= level:
            if not (x0 < px < x1 and z0 < pz < z1):
                raise SystemExit("level %d: fitting %s at plot %d,%d is not inside the room" % (level, state, px, pz))
            b.set(px - x0, y, pz - z0, state)
    return b


# --------------------------------------------------------------------------- materials

def materials_for(level, states, lower_states):
    """The bill. Fittings (ducts, boxes, machines, modules) are priced for what this level adds over the level
    below, one for one: the standing ones are kept, never re-laid. Lights and windows one for one; bulk building
    blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid != AIR:
            counts[bid] = counts.get(bid, 0) + 1
    before = {}
    for s in lower_states:
        bid = block_id(s)
        if bid in FIXTURES:
            before[bid] = before.get(bid, 0) + 1
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in (LIGHT, WINDOW):
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def storage_slots(level):
    """What this level's boxes add to colony storage (descriptive, like every blueprint's capacity)."""
    total = 0
    for tier, _x, _y, _z, state in FITTINGS:
        if tier <= level and state == DEPOT:
            total += DEPOT_SLOTS
        elif tier <= level and state == CRATE:
            total += CRATE_SLOTS
    return total


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerologistics.%s" % bid_of(level), "category": "storage", "stage": STAGE[level],
           "priority": 50 + level, "max": 1, "level": level}
    if level < 3:
        doc["upgrade_to"] = "nerologistics:%s" % bid_of(level + 1)
    doc["capacity"] = {"housing": 0, "storage": storage_slots(level), "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(level, grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block"}
COLONY_BLOCKS = {"colony_depot", "storage_crate"}
LIGHTS = {core("void_crystal_block"): 6, core("plasma_glass_block"): 4}
STAGES = ("settled", "growing")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def walk(doc):
    """Cells a walker reaches from the south edge: standing cells with ground below and two clear cells, stepping
    up or down one block."""
    g = grid_of(doc)
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; the rooms
    here are open)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light (hostile mobs
    spawn only at block light 0). Stricter than the walkable cells alone: the floor behind the fitted row is
    closed off once the row is full, and must not become a spawner."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        # Into the floor under the nearest open cell (never under a fitting, and never in place of a duct).
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.get(fx, 1, fz) == AIR and b.get(fx, 0, fz) == FLOOR]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled or growing; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN and not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                                 and os.path.exists(os.path.join(ITEMS, name + ".json"))):
            problems.append("unknown NeroLogistics block or block without an item: %s" % b)
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies" and name not in COLONY_BLOCKS:
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    for (x, y, z), s in g.items():
        if block_id(s) not in REACHABLE:
            continue
        near = any((x + dx, y + dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   for dy in (-1, 0, 1))
        if not near:
            problems.append("%s at %d,%d,%d cannot be reached on foot" % (block_id(s), x, y, z))
    problems.extend(check_network(g))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def check_network(g):
    """One connected duct spine; every networked fitting directly on a duct; exactly one controller; every
    module joined to it through modules (the controller counts modules by flood fill)."""
    problems = []
    ducts = {p for p, s in g.items() if block_id(s) == DUCT}
    if not ducts:
        return ["no Universal Duct"]
    start = min(ducts)
    seen = {start}
    q = deque([start])
    while q:
        x, y, z = q.popleft()
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (x + d[0], y + d[1], z + d[2])
            if n in ducts and n not in seen:
                seen.add(n)
                q.append(n)
    if seen != ducts:
        problems.append("the ducts are not one connected spine")
    for (x, y, z), s in g.items():
        if block_id(s) in NETWORKED and (x, y - 1, z) not in ducts:
            problems.append("%s at %d,%d,%d does not stand on a duct" % (block_id(s), x, y, z))
    controllers = [p for p, s in g.items() if block_id(s) == nl("network_controller")]
    if len(controllers) != 1:
        problems.append("%d network controllers (one per network)" % len(controllers))
        return problems
    modules = {p for p, s in g.items() if block_id(s) == MODULE}
    joined = set()
    q = deque([controllers[0]])
    while q:
        x, y, z = q.popleft()
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (x + d[0], y + d[1], z + d[2])
            if n in modules and n not in joined:
                joined.add(n)
                q.append(n)
    if joined != modules:
        problems.append("%d network modules not joined to the controller" % len(modules - joined))
    return problems


def fitted_cells(doc, plot_w, plot_d):
    """Every fitted cell as (state, plot x, y, plot z): the level centred on X, flush with the south edge."""
    W, D, _ = dims(doc)
    x0, z0 = (plot_w - W) // 2, plot_d - D
    return {(s, x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def check_chain(docs):
    """A lower level's fitted cells stand, in the same state, in every higher level; each level adds colony
    boxes, modules and drive bays; the bill rises."""
    problems = []
    top = docs[bid_of(3)]
    pw, pd, _ = dims(top)
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for lower in LEVELS:
        for upper in LEVELS:
            if upper <= lower:
                continue
            a = fitted_cells(docs[bid_of(lower)], pw, pd)
            b = fitted_cells(docs[bid_of(upper)], pw, pd)
            if not a <= b:
                problems.append("%s: fittings move in %s: %s" % (bid_of(lower), bid_of(upper), sorted(a - b)))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        for what, blocks in (("colony boxes", COLONY_BOXES), ("network modules", {MODULE}),
                             ("drive bays", {nl("drive_bay")})):
            if count(doc, blocks) <= count(below, blocks):
                problems.append("%s: no more %s than the level below" % (bid_of(level), what))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    for level in LEVELS:
        if count(docs[bid_of(level)], COLONY_BOXES) < 1:
            problems.append("%s: no window onto colony storage" % bid_of(level))
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-16s %-8s %-8s %-7s %5s %s" % ("id", "category", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        parts = []
        for label, blocks in (("boxes", COLONY_BOXES), ("terminals", {nl("storage_terminal")}),
                              ("drive bays", {nl("drive_bay")}), ("modules", {MODULE}), ("ducts", {DUCT})):
            parts.append("%d %s" % (count(d, blocks), label))
        print("%-16s %-8s %-8s %-7s %5d %s" % (bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh),
                                               sum(x["count"] for x in d["materials"]), ", ".join(parts)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, depot(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    drift = 0
    if check_only:
        for path, text in sorted(texts.items()):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in texts.items():
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints" % len(docs))
    for path in texts:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.nerologistics.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s" % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
