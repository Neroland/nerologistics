#!/usr/bin/env python3
"""Writes the textures, models and block states of Freight Track, the Train Station and the Freight Train.

    python3 tools/gen_train_art.py           write the files
    python3 tools/gen_train_art.py --check   fail if a file differs

Needs Pillow. Edit this file, never the images or models it writes. The cube layout of the train sheet mirrors
client/FreightTrainModel.java: change both together.
"""
import json
import sys
from pathlib import Path

from PIL import Image

from gen_crafting_art import (ASSETS, BRASS, BRASS_D, BRASS_L, CARD, CARD_D, CARD_L, DARK, EDGE, GLOW, GLOW_L, HULL,
                              LINE, PLATE, TEAL, TEAL_D, Sheet, around, element, grain, model, strip)

TEAL_L = "#c4fff4"
WHITE_D, WHITE, WHITE_L = "#8f9bb0", "#c3ccdb", "#eef2f8"
RED_D, RED, RED_L = "#7a1f1b", "#e0483a", "#ffb09a"


# --- track ------------------------------------------------------------------

def track_metal():
    s = Sheet(fill=HULL)
    s.box(0, 0, 15, 0, EDGE).box(0, 15, 15, 15, LINE)
    for x in range(1, 16, 5):
        s.box(x, 7, x, 8, DARK)
    return grain(s, PLATE, 5)


def track_tie():
    s = Sheet(fill=PLATE)
    s.box(0, 0, 15, 15, PLATE)
    for y in range(0, 16, 4):
        s.box(0, y, 15, y, EDGE).box(0, y + 3, 15, y + 3, HULL)
    for x in (3, 12):
        for y in range(1, 16, 4):
            s.box(x, y, x, y, BRASS)
    return s


def track_glow(frame):
    core = ("#35b3a9", TEAL, "#86ece0", TEAL)[frame]
    return Sheet(fill=TEAL_D).box(0, 0, 15, 15, core).box(7, 0, 8, 15, TEAL_L)


def junction_plate():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15).plate(2, 2, 13, 13, DARK, LINE, PLATE)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        s.box(x, y, x, y, BRASS)
    return grain(s, PLATE, 11)


def junction_cap():
    s = Sheet(fill=BRASS_D).box(5, 5, 10, 10, BRASS).box(5, 5, 10, 5, BRASS_L).box(5, 5, 5, 10, BRASS_L)
    s.box(6, 6, 9, 9, DARK).box(7, 6, 8, 9, TEAL).box(6, 7, 9, 8, TEAL).box(7, 7, 8, 8, TEAL_L)
    return s


def turned(part, angle, axis="y", origin=(8, 8, 8), rescale=False):
    part["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle, **({"rescale": True} if rescale else {})}
    return part


def lit(part):
    part.update(shade=False, light_emission=12)
    return part


def tie(x0, z0, x1, z1):
    return element([x0, 0, z0], [x1, 1, z1], {side: ("tie",) for side in ("north", "east", "south", "west", "up")})


def rail(x0, z0, x1, z1):
    """The dark beam and the glowing strip on it, along z."""
    return [element([x0, 0, z0], [x1, 2, z1], {side: ("metal",) for side in ("north", "east", "south", "west", "up")}),
            lit(element([x0 + 1, 2, z0], [x1 - 1, 3, z1], {
                "north": ("glow", [7, 0, 9, 1]), "south": ("glow", [7, 0, 9, 1]), "east": ("glow", [0, 0, 2, 16]),
                "west": ("glow", [0, 0, 2, 16]), "up": ("glow", [6, z0, 10, z1])}))]


TRACK = {"particle": "track_metal", "metal": "track_metal", "tie": "track_tie", "glow": "track_glow"}


def straight_model():
    return model(TRACK, [tie(2, z, 14, z + 2) for z in (1, 5, 9, 13)] + rail(6, 0, 10, 16))


def curve_model():
    """Joins the north and the east side."""
    parts = [tie(2, 0.5, 14, 2.5), tie(13.5, 2, 15.5, 14), turned(tie(5, 5, 15, 7), 45, origin=(10, 0, 6))]
    parts += rail(6, 0, 10, 2.5)
    for part in rail(8, 1.5, 12, 10.5):
        parts.append(turned(part, 45, origin=(10, 0, 6)))
    # The piece on the east side runs along x.
    parts.append(element([13.5, 0, 6], [16, 2, 10], {side: ("metal",) for side in ("east", "north", "south", "up")}))
    parts.append(lit(element([13.5, 2, 7], [16, 3, 9], {
        "east": ("glow", [7, 0, 9, 1]), "north": ("glow", [0, 0, 1, 2.5]), "south": ("glow", [0, 0, 1, 2.5]),
        "up": ("glow", [6, 0, 10, 2.5])})))
    # The strips meet under the curve; a hair of height keeps them from flickering.
    for part in parts:
        if part.get("rotation"):
            part["to"][1] += 0.02
    return model(TRACK, parts)


def slope_model():
    """Climbs towards the north."""
    def climb(x0, y0, x1, y1, z0, z1, name, **uv):
        faces = {side: (name, *([uv[side]] if side in uv else [])) for side in
                 ("north", "east", "south", "west", "up", "down")}
        return turned(element([x0, y0, z0], [x1, y1, z1], faces), 45, "x", rescale=True)

    parts = [climb(2, 8, 14, 8.5, z, z + 2, "tie") for z in (1, 5, 9, 13)]
    parts.append(climb(6, 8, 10, 9, 0, 16, "metal"))
    parts.append(lit(climb(7, 9, 9, 9.5, 0, 16, "glow", up=[6, 0, 10, 16], east=[0, 0, 2, 16], west=[0, 0, 2, 16])))
    parts.append(element([6.5, 0, 6.5], [9.5, 7, 9.5], around("metal", "up")))
    parts.append(element([6.5, 0, 1.5], [9.5, 12, 4.5], around("metal", "up")))
    return model(TRACK, parts)


def junction_model():
    parts = [element([2, 0, 2], [14, 1, 14], {side: ("plate",) for side in ("north", "east", "south", "west", "up")})]
    for z0, z1 in ((0, 5), (11, 16)):
        parts += rail(6, z0, 10, z1)
        parts.append(element([z0, 0, 6], [z1, 2, 10], {s: ("metal",) for s in ("north", "east", "south", "west", "up")}))
        parts.append(lit(element([z0, 2, 7], [z1, 3, 9], {
            "east": ("glow", [7, 0, 9, 1]), "west": ("glow", [7, 0, 9, 1]), "north": ("glow", [0, z0, 1, z1]),
            "south": ("glow", [0, z0, 1, z1]), "up": ("glow", [6, z0, 10, z1])})))
    parts.append(element([5, 0, 5], [11, 3, 11], {**around("cap", "down")}))
    return model({**TRACK, "particle": "track_junction_plate", "plate": "track_junction_plate",
                  "cap": "track_junction_cap"}, parts)


# --- station ----------------------------------------------------------------

def station_side():
    s = Sheet(fill=LINE).plate(0, 0, 15, 9).plate(0, 10, 15, 15).box(1, 12, 14, 12, DARK).box(1, 13, 14, 13, PLATE)
    for x in range(1, 15, 4):
        s.box(x, 11, x + 1, 11, BRASS)
    return grain(s, PLATE, 31)


def station_deck():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15, PLATE)
    for x in range(1, 15):
        for y in range(1, 15):
            if (x + y) % 4 == 0:
                s.box(x, y, x, y, HULL)
    # A brass and black edge where the cargo crosses.
    for x in range(16):
        s.box(x, 0, x, 1, BRASS if x // 2 % 2 == 0 else LINE)
    return s


def station_screen(frame):
    """The route board on the tower: a line with the train's light running along it."""
    s = Sheet(fill=LINE).plate(0, 0, 15, 15).box(2, 2, 13, 7, "#0d1118").box(3, 5, 12, 5, TEAL_D)
    s.box(3, 4, 3, 6, TEAL).box(12, 4, 12, 6, TEAL)
    s.box(4 + frame, 5, 4 + frame, 5, TEAL_L).box(3, 3, 7, 3, TEAL_D)
    return s.box(3, 9, 5, 9, BRASS).box(7, 9, 12, 9, EDGE)


def station_roof():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15).plate(4, 0, 11, 15, DARK, LINE, PLATE)
    return grain(s.box(7, 1, 8, 14, BRASS_D), PLATE, 47)


def station_crate():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15, CARD, CARD_L, CARD_D)
    s.box(0, 6, 15, 9, BRASS_D).box(0, 6, 15, 6, BRASS).box(6, 5, 9, 10, DARK).box(7, 7, 8, 8, TEAL)
    return s


def station_lamp(colour, light):
    return Sheet(fill=DARK).box(0, 0, 15, 15, colour).box(0, 5, 15, 9, light)


def station_model(active):
    drop = 2 if active else 0
    base = {side: ("side", [0, 10, 16, 16], side) for side in ("north", "east", "south", "west")}
    base["down"] = ("roof", [0, 0, 16, 16], "down")
    base["up"] = ("deck", [0, 0, 16, 16])
    tower = {"north": ("screen", [0, 0, 16, 8]), "south": ("side", [0, 2, 16, 10], "south"),
             "east": ("side", [0, 2, 5, 10], "east"), "west": ("side", [11, 2, 16, 10], "west")}
    top = {side: ("metal", [0, 0, 16, 2], side) for side in ("north", "east", "south", "west")}
    top["up"] = ("roof", [0, 0, 16, 16], "up")
    top["down"] = ("roof", [0, 0, 16, 16])
    crate = around("crate")
    parts = [
        element([0, 0, 0], [16, 6, 16], base),
        element([0, 6, 11], [16, 14, 16], tower),
        element([0, 14, 0], [16, 16, 16], top),
        # The lamp strip over the loading side.
        lit(element([3, 14.5, -0.05], [13, 15.5, 0], {"north": ("lamp", [0, 5, 10, 6])})),
        # The hoist: two rods, a bar, and the crate it holds.
        element([4, 12 - drop, 4.5], [5, 14, 5.5], around("jaw", "up", "down")),
        element([11, 12 - drop, 4.5], [12, 14, 5.5], around("jaw", "up", "down")),
        element([3, 11 - drop, 3.5], [13, 12 - drop, 6.5], around("jaw")),
        element([5, 8 - drop, 2.5], [11, 11 - drop, 7.5], crate),
    ]
    if not active:
        parts.append(element([1, 6, 7], [5, 9, 10.5], crate))
    return model({"particle": "train_station_side", "side": "train_station_side", "deck": "train_station_deck",
                  "screen": "train_station_screen", "roof": "train_station_roof", "metal": "track_metal",
                  "crate": "train_station_crate", "jaw": "machine_link_jaw",
                  "lamp": "train_station_lamp_on" if active else "train_station_lamp"}, parts)


# --- items ------------------------------------------------------------------

def track_item(junction):
    s = Sheet()
    for y in (1, 5, 9, 13):
        s.box(2, y, 13, y + 1, PLATE).box(2, y, 13, y, EDGE).box(2, y + 1, 13, y + 1, HULL)
        s.box(3, y, 3, y, BRASS).box(12, y, 12, y, BRASS)
    if junction:
        s = Sheet().plate(2, 2, 13, 13)
        s.box(0, 6, 15, 9, LINE).box(0, 7, 15, 8, TEAL).box(0, 7, 15, 7, TEAL_L)
    s.box(6, 0, 9, 15, LINE).box(7, 0, 8, 15, TEAL).box(7, 0, 7, 15, TEAL_L)
    if junction:
        s.box(5, 5, 10, 10, BRASS_D).box(5, 5, 10, 5, BRASS_L).box(5, 5, 5, 10, BRASS_L).box(6, 6, 9, 9, DARK)
        s.box(7, 6, 8, 9, TEAL).box(6, 7, 9, 8, TEAL).box(7, 7, 8, 8, TEAL_L)
    return s


def gauge():
    """A round brass dial on a clamp that fits over the rail."""
    s = Sheet()
    rows = ((5, 10), (3, 12), (2, 13), (2, 13), (1, 14), (1, 14), (1, 14), (2, 13), (2, 13), (3, 12), (5, 10))
    for y, (x0, x1) in enumerate(rows):
        s.box(x0, y, x1, y, LINE)
        if 0 < y < len(rows) - 1:
            s.box(x0 + 1, y, x1 - 1, y, BRASS)
    s.box(5, 1, 10, 1, BRASS_L).box(3, 2, 4, 3, BRASS_L)
    s.box(5, 2, 10, 2, CARD_L).box(4, 3, 11, 7, CARD).box(5, 8, 10, 8, CARD_D).box(11, 4, 11, 7, CARD_D)
    for x, y in ((4, 5), (5, 3), (7, 2), (10, 3), (11, 5)):
        s.box(x, y, x, y, LINE)
    s.box(7, 6, 8, 7, BRASS_D).box(8, 5, 8, 5, RED).box(9, 4, 9, 4, RED).box(10, 5, 10, 6, TEAL_D)
    s.box(4, 11, 11, 12, LINE).box(5, 11, 10, 11, EDGE).box(5, 12, 10, 12, PLATE)
    s.box(3, 12, 5, 15, LINE).box(10, 12, 12, 15, LINE).box(4, 13, 4, 14, EDGE).box(11, 13, 11, 14, EDGE)
    return s.box(7, 14, 8, 15, TEAL).box(7, 14, 7, 14, TEAL_L)


# --- the train's sheet ------------------------------------------------------

class Cube:
    """Where the six faces of one model cube lie on the sheet."""

    def __init__(self, sheet, u, v, w, h, d):
        self.sheet = sheet
        self.faces = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h),
                      "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h),
                      "south": (u + 2 * d + w, v + d, w, h)}

    def plates(self, face, light, shade):
        for x, y, w, h in self.faces.values():
            self.sheet.box(x, y, x + w - 1, y + h - 1, shade)
            if w > 1 and h > 1:
                self.sheet.box(x, y, x + w - 2, y + h - 2, light)
            if w > 2 and h > 2:
                self.sheet.box(x + 1, y + 1, x + w - 2, y + h - 2, face)
        return self

    def box(self, name, x0, y0, x1, y1, colour):
        x, y, w, h = self.faces[name]
        assert 0 <= x0 <= x1 < w and 0 <= y0 <= y1 < h, (name, x0, y0, x1, y1, w, h)
        self.sheet.box(x + x0, y + y0, x + x1, y + y1, colour)
        return self

    def sides(self, x0, y0, x1, y1, colour):
        return self.box("west", x0, y0, x1, y1, colour).box("east", x0, y0, x1, y1, colour)


def train_sheet():
    s = Sheet(128, 64)
    body = Cube(s, 0, 0, 12, 9, 15).plates(WHITE, WHITE_L, WHITE_D)
    body.sides(0, 6, 14, 8, HULL).sides(0, 5, 14, 5, TEAL).box("south", 0, 6, 11, 8, HULL)
    body.box("south", 2, 2, 9, 4, DARK).box("north", 0, 6, 11, 8, HULL).box("up", 1, 1, 10, 3, HULL)
    for x in range(3, 9, 2):
        body.box("south", x, 2, x, 4, PLATE)
    cab = Cube(s, 54, 0, 10, 5, 9).plates(WHITE, WHITE_L, WHITE_D)
    glass, shine = "#123a44", "#2f8f93"
    cab.box("north", 1, 1, 8, 3, glass).box("north", 1, 1, 3, 1, shine).box("north", 1, 2, 1, 2, shine)
    cab.sides(1, 1, 7, 2, glass).sides(1, 1, 2, 1, shine).box("south", 3, 1, 6, 3, HULL)
    cab.box("up", 2, 2, 7, 6, HULL).box("up", 4, 0, 5, 8, BRASS_D)
    nose = Cube(s, 54, 14, 10, 6, 2).plates(BRASS, BRASS_L, BRASS_D)
    nose.box("north", 0, 4, 9, 5, HULL).box("north", 1, 4, 2, 4, TEAL).box("north", 7, 4, 8, 4, TEAL)
    shoe = Cube(s, 0, 24, 8, 2, 16).plates(DARK, HULL, LINE)
    shoe.sides(1, 1, 14, 1, TEAL).box("north", 1, 1, 6, 1, TEAL).box("south", 1, 1, 6, 1, TEAL)
    shoe.box("down", 2, 1, 5, 14, TEAL).box("down", 3, 1, 4, 14, TEAL_L)
    Cube(s, 78, 14, 2, 2, 6).plates(TEAL, TEAL_L, TEAL_D).box("up", 0, 0, 1, 5, TEAL)
    coil = Cube(s, 94, 0, 1, 4, 11).plates(BRASS, BRASS_L, BRASS_D)
    for x in range(1, 10, 2):
        coil.sides(x, 1, x, 2, BRASS_D)
    for u, dark, mid, light in ((94, TEAL_D, TEAL, TEAL_L), (106, RED_D, RED, RED_L)):
        lamp = Cube(s, u, 15, 4, 2, 1).plates(mid, mid, dark)
        lamp.box("north", 0, 0, 3, 1, mid).box("north", 1, 0, 2, 0, light)
    Cube(s, 94, 18, 2, 2, 3).plates(PLATE, EDGE, DARK)
    bed = Cube(s, 48, 24, 12, 3, 16).plates(HULL, EDGE, DARK)
    bed.sides(1, 1, 14, 1, BRASS)
    for x in range(1, 15, 4):
        bed.sides(x, 1, x + 1, 1, LINE)
    for y in range(2, 15, 3):
        bed.box("up", 1, y, 10, y, DARK)
    wall = Cube(s, 0, 43, 12, 5, 1).plates(WHITE, WHITE_L, WHITE_D)
    for name in ("north", "south"):
        wall.box(name, 2, 1, 9, 3, HULL).box(name, 3, 2, 8, 2, TEAL)
    for u, face, light, shade, strap in ((26, CARD, CARD_L, CARD_D, BRASS_D), (44, "#4a6f86", "#7fb0c8", "#2c4557", TEAL)):
        crate = Cube(s, u, 43, 5, 5, 4).plates(face, light, shade)
        for name in ("north", "south"):
            crate.box(name, 0, 2, 4, 2, strap)
        crate.sides(0, 2, 3, 2, strap).box("up", 2, 0, 2, 3, strap)
    return s


# --- files ------------------------------------------------------------------

def track_states():
    turns = {"north_south": ("straight", 0), "east_west": ("straight", 90), "north_east": ("curve", 0),
             "south_east": ("curve", 90), "south_west": ("curve", 180), "north_west": ("curve", 270),
             "ascending_north": ("slope", 0), "ascending_east": ("slope", 90), "ascending_south": ("slope", 180),
             "ascending_west": ("slope", 270)}
    return {"variants": {"shape=" + shape: {"model": "nerologistics:block/freight_track_" + part,
                                            **({"y": turn} if turn else {})}
                         for shape, (part, turn) in turns.items()}}


def station_states():
    return {"variants": {
        "active=%s,facing=%s" % (str(active).lower(), side): {
            "model": "nerologistics:block/train_station" + ("_active" if active else ""), **({"y": turn} if turn else {})}
        for active in (False, True) for side, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}


def main():
    check = "--check" in sys.argv[1:]
    block = {"track_metal": track_metal(), "track_tie": track_tie(), "track_junction_plate": junction_plate(),
             "track_junction_cap": junction_cap(), "train_station_side": station_side(),
             "train_station_deck": station_deck(), "train_station_roof": station_roof(),
             "train_station_crate": station_crate(), "train_station_lamp": station_lamp(TEAL, TEAL_L),
             "train_station_lamp_on": station_lamp(GLOW, GLOW_L)}
    images = {"block/" + name: sheet.image for name, sheet in block.items()}
    images["block/track_glow"] = strip([track_glow(i) for i in range(4)])
    images["block/train_station_screen"] = strip([station_screen(i) for i in range(8)])
    images["entity/freight_train"] = train_sheet().image
    images.update({"item/freight_track": track_item(False).image, "item/track_junction": track_item(True).image,
                   "item/track_gauge": gauge().image})
    texts = {"textures/block/track_glow.png.mcmeta": {"animation": {"frametime": 8, "interpolate": True}},
             "textures/block/train_station_screen.png.mcmeta": {"animation": {"frametime": 5}},
             "models/block/freight_track_straight.json": straight_model(),
             "models/block/freight_track_curve.json": curve_model(),
             "models/block/freight_track_slope.json": slope_model(),
             "models/block/track_junction.json": junction_model(),
             "models/block/train_station.json": station_model(False),
             "models/block/train_station_active.json": station_model(True),
             "blockstates/freight_track.json": track_states(),
             "blockstates/track_junction.json": {"variants": {"": {"model": "nerologistics:block/track_junction"}}},
             "blockstates/train_station.json": station_states()}
    for name in ("freight_track", "track_junction", "track_gauge"):
        texts["models/item/%s.json" % name] = {"parent": "minecraft:item/generated",
                                               "textures": {"layer0": "nerologistics:item/" + name}}
        texts["items/%s.json" % name] = {"model": {"type": "minecraft:model", "model": "nerologistics:item/" + name}}
    stale = []
    for name, image in images.items():
        path = ASSETS / "textures" / (name + ".png")
        if check:
            if not path.exists() or Image.open(path).convert("RGBA").tobytes() != image.tobytes():
                stale.append(path.name)
        else:
            image.save(path)
    for name, data in texts.items():
        path = ASSETS / name
        text = json.dumps(data, indent=2) + "\n"
        if check:
            if not path.exists() or path.read_text(encoding="utf-8") != text:
                stale.append(path.name)
        else:
            path.write_text(text, encoding="utf-8", newline="\n")
    if stale:
        sys.exit("Out of date: " + ", ".join(stale))


if __name__ == "__main__":
    main()
