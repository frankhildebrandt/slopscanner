"""Tells what a package needs, so that maps at its border still lie in it completely.

Usage: python areas.py <index-v1.json> <area> <border.geojson>
Needs `pip install shapely`. The index is https://download.geofabrik.de/index-v1.json, and an area is an id in it.

Writes the outline of the area with a strip of its neighbors around it, and prints the address of every extract that has
a part of it.
"""
import json
import sys
from math import cos, radians

import shapely
from shapely.geometry import mapping, shape

STRIP_KM = 15
KM_PER_DEGREE = 111.2

COMBINED = {"alps", "dach", "britain-and-ireland"}


def main(index, area, border_file):
    with open(index) as file:
        extracts = [extract for extract in json.load(file)["features"] if extract["geometry"]]
    border = with_strip(outline(next(extract for extract in extracts if extract["properties"]["id"] == area)))
    with open(border_file, "w") as file:
        json.dump({"type": "Feature", "properties": {}, "geometry": mapping(border)}, file)
    print("\n".join(sources(extracts, border)))


def outline(extract):
    return shape(extract["geometry"]).buffer(0)


def with_strip(area):
    """Widens the area by the same distance in all directions, although a degree of longitude is shorter."""
    scale = [KM_PER_DEGREE * cos(radians(area.centroid.y)), KM_PER_DEGREE]
    wide = shapely.transform(area, lambda points: points * scale).buffer(STRIP_KM)
    return shapely.transform(wide, lambda points: points / scale)


def sources(extracts, border):
    """The smallest extracts are enough. Those in COMBINED only repeat what others have."""
    divided = {extract["properties"].get("parent") for extract in extracts} | COMBINED
    smallest = [extract for extract in extracts if extract["properties"]["id"] not in divided]
    return [extract["properties"]["urls"]["pbf"] for extract in smallest if outline(extract).intersects(border)]


if __name__ == "__main__":
    main(*sys.argv[1:])
