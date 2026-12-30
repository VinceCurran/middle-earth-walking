#!/usr/bin/env python3
"""Cuts Jean Tinland's map of Middle-earth into the tiles the app shows.

The map is GPL-3.0, from https://github.com/Jean-Tinland/middle-earth (commit 10ae96c42d903d0fb7e893d410d2588e8da1b606).
Needs Pillow. Run it from this repository, with the path to assets/images/map/map.jpg in a copy of that one:

    python3 tools/map-tiles.py ../middle-earth/assets/images/map/map.jpg

The crop leaves out the frame, the far south and east, and the compass rose, which is adapted from Freepik art with
its own terms. Everything else is only made smaller. Changed for this app in December 2026. MapTiles.kt and MapArt.kt know these numbers too.
"""
import shutil
import sys
from pathlib import Path

from PIL import Image

CROP = (144, 144, 20400, 12480)
SHRINK = (8, 4, 2)  # Level 0 is the coarsest.
TILE = 512
OUT = Path(__file__).parent.parent / "app/src/main/assets/map"

Image.MAX_IMAGE_PIXELS = None
source = Image.open(sys.argv[1]).convert("RGB")
if source.size != (22800, 15600):
    sys.exit(f"Expected a 22800 x 15600 map, but this one is {source.size[0]} x {source.size[1]}.")
land = source.crop(CROP)
shutil.rmtree(OUT, ignore_errors=True)
for level, shrink in enumerate(SHRINK):
    image = land.reduce(shrink)
    folder = OUT / str(level)
    folder.mkdir(parents=True)
    for top in range(0, image.height, TILE):
        for left in range(0, image.width, TILE):
            box = (left, top, min(left + TILE, image.width), min(top + TILE, image.height))
            image.crop(box).save(folder / f"{top // TILE}-{left // TILE}.webp", quality=82, method=4)
