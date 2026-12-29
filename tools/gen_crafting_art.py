#!/usr/bin/env python3
"""Writes the textures and models of the crafting-on-request blocks and cards.

    python3 tools/gen_crafting_art.py           write the files
    python3 tools/gen_crafting_art.py --check   fail if a file differs

Needs Pillow. Edit this file, never the images or models it writes.
"""
import json
import sys
from pathlib import Path

from PIL import Image

import neroland_style

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/nerologistics"

LINE, DARK, HULL, PLATE, EDGE = "#14171e", "#1b1f28", "#2a303c", "#3a4252", "#566178"
BRASS_D, BRASS, BRASS_L = "#7d5a22", "#c08f3c", "#f0c96a"
GLOW, GLOW_L = "#ffb43c", "#ffe9a8"
CARD_D, CARD, CARD_L = "#a89a78", "#d8cba4", "#efe6c8"
TEAL_D, TEAL = "#1d5b5c", "#4fd0c4"


def is_block(path):
    return path.parent == ASSETS / "textures/block"


def write_image(image, path):
    """Block textures get the Neroland block style on the way out; everything else is saved as drawn."""
    if is_block(path):
        neroland_style.save_block(image, str(path))
    else:
        image.save(path)


def image_matches(image, path):
    """Whether the file holds what write_image would write."""
    if not path.exists():
        return False
    if is_block(path):
        image = neroland_style.finish(image, path.stem, ASSETS.name)
    with Image.open(path) as current:
        if is_block(path) and not neroland_style.is_finished(current):
            return False
        return current.size == image.size and current.convert("RGBA").tobytes() == image.tobytes()


class Sheet:
    def __init__(self, width=16, height=16, fill=None):
        self.image = Image.new("RGBA", (width, height), fill or (0, 0, 0, 0))

    def box(self, x0, y0, x1, y1, colour):
        """Fills x0..x1 by y0..y1, both ends included."""
        self.image.paste(Image.new("RGBA", (x1 - x0 + 1, y1 - y0 + 1), colour), (x0, y0))
        return self

    def plate(self, x0, y0, x1, y1, face=HULL, light=EDGE, shade=DARK):
        """A raised plate: lit along the top and left, dark along the bottom and right."""
        self.box(x0, y0, x1, y1, shade).box(x0, y0, x1 - 1, y1 - 1, light)
        return self.box(x0 + 1, y0 + 1, x1 - 1, y1 - 1, face)


def strip(frames):
    sheet = Image.new("RGBA", (16, 16 * len(frames)))
    for index, frame in enumerate(frames):
        sheet.paste(frame.image, (0, 16 * index))
    return sheet


def grain(sheet, colour, seed):
    """A few worn pixels, the same on every run."""
    for _ in range(14):
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        x, y = 1 + (seed >> 8) % 14, 1 + (seed >> 16) % 14
        if sheet.image.getpixel((x, y))[:3] == Image.new("RGB", (1, 1), HULL).getpixel((0, 0)):
            sheet.box(x, y, x, y, colour)
    return sheet


def encoder_side():
    s = Sheet(fill=LINE).plate(0, 7, 15, 15).box(2, 10, 13, 12, DARK).box(2, 12, 13, 12, PLATE)
    for x in (3, 6, 9, 12):
        s.box(x, 10, x, 11, BRASS_D)
    return grain(s, PLATE, 7)


def encoder_front():
    s = Sheet(fill=LINE).plate(0, 7, 15, 15).box(3, 9, 12, 13, DARK).box(3, 13, 12, 13, EDGE)
    # A card on its way out of the tray.
    s.box(4, 10, 11, 12, CARD).box(4, 10, 11, 10, CARD_L).box(4, 12, 11, 12, CARD_D)
    s.box(5, 11, 5, 11, LINE).box(7, 11, 7, 11, LINE).box(10, 11, 10, 11, LINE)
    return s.box(14, 9, 14, 9, GLOW).box(1, 9, 1, 9, TEAL)


# Where the stylus stands in each frame: across, a dwell at each end, and back.
TRAVEL = [2, 3, 5, 6, 8, 9, 11, 12, 12, 11, 9, 8, 6, 5, 3, 2]


def encoder_bed(frame):
    s = Sheet(fill=LINE).plate(0, 0, 15, 15, HULL).box(2, 2, 13, 13, BRASS_D).box(3, 3, 12, 12, CARD)
    s.box(3, 3, 12, 3, CARD_L).box(3, 12, 12, 12, CARD_D)
    head = TRAVEL[frame]
    for column in range(3):
        for row in range(3):
            x, y = 4 + 3 * column, 4 + 3 * row
            written = row == 0 or row == 1 and (head >= x if frame < 8 else True)
            s.box(x, y, x + 1, y + 1, LINE if written else CARD_D)
    if TRAVEL[frame] in (5, 8, 11):
        s.box(head, 7, min(head + 1, 12), 8, GLOW_L)
    return s


def encoder_gantry(frame):
    """The glass box over the bed; only x 2..13 and y 2..5 of the sheet show on it."""
    s = Sheet(fill=LINE).box(2, 2, 13, 5, "#0d1118").box(2, 2, 13, 2, BRASS).box(2, 5, 13, 5, "#3a2c14")
    x = max(3, min(12, TRAVEL[frame]))
    s.box(x - 1, 2, x + 1, 3, BRASS_L).box(x, 4, x, 4, GLOW).box(x, 5, x, 5, GLOW_L)
    return s


def frame_metal():
    s = Sheet(fill=HULL)
    for i in range(0, 16, 4):
        s.box(i, 0, i, 15, EDGE).box(i + 3, 0, i + 3, 15, DARK)
    return s


def link_body():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15).plate(3, 3, 12, 12, DARK, LINE, PLATE)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        s.box(x, y, x, y, BRASS)
    s.box(5, 7, 10, 8, BRASS_D)
    return grain(s, PLATE, 21)


def link_back():
    s = Sheet(fill=LINE).plate(0, 0, 15, 15).plate(3, 3, 12, 12, DARK, LINE, PLATE)
    return s.box(6, 6, 9, 9, TEAL_D).box(7, 7, 8, 8, TEAL)


def link_jaw():
    s = Sheet(fill=BRASS).box(0, 0, 15, 1, BRASS_L).box(0, 14, 15, 15, BRASS_D)
    for x in range(1, 16, 4):
        s.box(x, 5, x + 1, 10, BRASS_D).box(x, 10, x + 1, 10, BRASS_L)
    return s


def link_tip():
    s = Sheet(fill=DARK)
    for y in range(0, 16, 2):
        s.box(0, y, 15, y, PLATE)
    return s


def link_eye(frame):
    level = (0, 1, 2, 1)[frame]
    ring, core = ((BRASS_D, "#8a5c18"), (BRASS, GLOW), (GLOW, GLOW_L))[level]
    return Sheet(fill=LINE).box(2, 2, 13, 13, HULL).box(4, 4, 11, 11, ring).box(6, 6, 9, 9, core)


def card(punched):
    s = Sheet().box(2, 1, 12, 14, LINE).box(13, 4, 13, 14, LINE)
    s.box(3, 2, 11, 13, CARD).box(12, 5, 12, 13, CARD).box(3, 2, 11, 2, CARD_L).box(3, 13, 12, 13, CARD_D)
    s.box(12, 4, 12, 4, LINE).box(11, 2, 11, 3, CARD_D)
    s.box(4, 3, 8, 3, BRASS if punched else CARD_D)
    holes = {(0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (1, 2)}
    for column in range(3):
        for row in range(3):
            x, y = 4 + 3 * column, 5 + 3 * row
            if punched and (column, row) in holes:
                s.box(x, y, x + 1, y + 1, LINE).box(x, y, x, y, GLOW).box(x + 1, y + 1, x + 1, y + 1, BRASS_D)
            else:
                s.box(x, y, x + 1, y + 1, CARD_D)
    return s


def element(start, end, faces):
    return {"from": start, "to": end, "faces": {
        name: {"texture": "#" + face[0], **({"uv": face[1]} if len(face) > 1 else {}),
               **({"cullface": face[2]} if len(face) > 2 else {})}
        for name, face in faces.items()}}


def around(texture, *skip):
    return {side: (texture,) for side in ("north", "east", "south", "west", "up", "down") if side not in skip}


def model(textures, elements):
    return {"parent": "minecraft:block/block",
            "textures": {name: "nerologistics:block/" + path for name, path in textures.items()},
            "elements": elements}


def encoder_model():
    desk = {side: ("side", [0, 7, 16, 16], side) for side in ("east", "south", "west")}
    desk["north"] = ("front", [0, 7, 16, 16], "north")
    desk["down"] = ("side", [0, 7, 16, 16], "down")
    desk["up"] = ("bed", [0, 0, 16, 16])
    glass = {"north": ("gantry", [2, 2, 14, 6]), "south": ("gantry", [14, 2, 2, 6]), "down": ("frame",)}
    return model({"particle": "pattern_encoder_side", "side": "pattern_encoder_side",
                  "front": "pattern_encoder_front", "bed": "pattern_encoder_bed",
                  "gantry": "pattern_encoder_gantry", "frame": "crafting_frame"}, [
        element([0, 0, 0], [16, 9, 16], desk),
        element([0, 9, 6], [2, 15, 10], around("frame", "down")),
        element([14, 9, 6], [16, 15, 10], around("frame", "down")),
        element([2, 14, 6.5], [14, 15, 9.5], around("frame", "east", "west")),
        element([2, 10, 7], [14, 14, 9], glass)])


def link_model():
    jaws = []
    for low, high, tip_low, tip_high in (
            ([5, 13, 1], [11, 15, 10], [5, 11, 0], [11, 15, 2]), ([5, 1, 1], [11, 3, 10], [5, 1, 0], [11, 5, 2]),
            ([1, 5, 1], [3, 11, 10], [1, 5, 0], [5, 11, 2]), ([13, 5, 1], [15, 11, 10], [11, 5, 0], [15, 11, 2])):
        jaws += [element(low, high, around("jaw")), element(tip_low, tip_high, around("tip"))]
    body = around("body")
    body["south"] = ("back", [0, 0, 16, 16], "south")
    neck = around("tip", "south")
    neck["north"] = ("eye", [0, 0, 16, 16])
    return model({"particle": "machine_link_body", "body": "machine_link_body", "back": "machine_link_back",
                  "jaw": "machine_link_jaw", "tip": "machine_link_tip", "eye": "machine_link_eye"},
                 [element([3, 3, 7], [13, 13, 16], body), element([5, 5, 4], [11, 11, 7], neck)] + jaws)


def main():
    check = "--check" in sys.argv[1:]
    images = {"block/pattern_encoder_side": encoder_side().image, "block/pattern_encoder_front": encoder_front().image,
              "block/pattern_encoder_bed": strip([encoder_bed(i) for i in range(16)]),
              "block/pattern_encoder_gantry": strip([encoder_gantry(i) for i in range(16)]),
              "block/crafting_frame": frame_metal().image, "block/machine_link_body": link_body().image,
              "block/machine_link_back": link_back().image, "block/machine_link_jaw": link_jaw().image,
              "block/machine_link_tip": link_tip().image,
              "block/machine_link_eye": strip([link_eye(i) for i in range(4)]),
              "item/blank_pattern_card": card(False).image, "item/pattern_card": card(True).image}
    texts = {"textures/block/pattern_encoder_bed.png.mcmeta": {"animation": {"frametime": 3}},
             "textures/block/pattern_encoder_gantry.png.mcmeta": {"animation": {"frametime": 3}},
             "textures/block/machine_link_eye.png.mcmeta": {"animation": {"frametime": 10, "interpolate": True}},
             "models/block/pattern_encoder.json": encoder_model(), "models/block/machine_link.json": link_model()}
    stale = []
    for name, image in images.items():
        path = ASSETS / "textures" / (name + ".png")
        if check:
            if not image_matches(image, path):
                stale.append(path.name)
        else:
            write_image(image, path)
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
