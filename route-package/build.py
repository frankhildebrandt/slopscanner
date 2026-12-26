"""Builds the package that lets the app find hiking routes without a network.

Usage: python build.py <extract.osm.pbf> <package.zip>
Needs `pip install osmium`. The app reads the package with PackedPlaces.kt and PackedTrails.kt.

names.txt      One name per line: name, then latitude and longitude of every place called so, separated by tabs.
trails/<x>_<y> The trails of one square cell. Each is its number of points, then the steps from point to point, longitude
               first. The first step starts at the south-west corner of the cell. All numbers are zigzag varints.

All positions are whole numbers, in parts of a degree.
"""
import sys
import zipfile
from collections import defaultdict
from math import cos, hypot, radians

import osmium
from osmium.index import IdSet

PARTS_PER_DEGREE = 100_000
OSM_PARTS = 10_000_000 // PARTS_PER_DEGREE
CELL = 5_000

METERS_PER_PART = 1.112
MAX_BEND = 1.0
SAME_PLACE = 300.0

WALKABLE = {
    "path", "footway", "track", "bridleway", "steps", "pedestrian", "cycleway", "unclassified", "service", "residential",
    "living_street", "tertiary", "secondary", "road", "via_ferrata",
}
KINDS = (
    "place", "natural", "water", "waterway", "tourism", "historic", "mountain_pass", "railway", "public_transport", "aerialway",
    "boundary",
)
NAME_KEYS = ("name", "alt_name", "loc_name", "name:de", "name:fr", "name:it", "name:rm")

LICENSE = """This database is made from OpenStreetMap data. © OpenStreetMap contributors, https://www.openstreetmap.org/copyright
It is available under the Open Database License (ODbL) 1.0: https://opendatacommons.org/licenses/odbl/1-0/
State of the data: {date}
"""


def main(extract, package):
    shared = shared_nodes(extract)
    places, cells = defaultdict(list), defaultdict(bytearray)
    collect(extract, shared, places, cells)
    with zipfile.ZipFile(package, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as file:
        file.writestr("LICENSE.txt", LICENSE.format(date=date_of(extract)))
        file.writestr("names.txt", "".join(f"{name}\t{positions(found)}\n" for name, found in sorted(places.items())))
        for (x, y), trails in sorted(cells.items()):
            file.writestr(f"trails/{x}_{y}", bytes(trails))


def date_of(extract):
    with osmium.io.Reader(extract) as reader:
        return reader.header().get("osmosis_replication_timestamp") or "unknown"


def shared_nodes(extract):
    """The places where trails meet. They have to stay, because that is how the app recognizes trails as connected."""
    seen, shared = IdSet(), IdSet()
    for way in osmium.FileProcessor(extract, osmium.osm.WAY):
        if way.tags.get("highway") in WALKABLE:
            for node in way.nodes:
                (shared if seen.get(node.ref) else seen).set(node.ref)
    return shared


def collect(extract, shared, places, cells):
    """Sorts everything in the extract into places by name and trails by cell."""
    for thing in osmium.FileProcessor(extract).with_locations().with_areas():
        if thing.is_way() and thing.tags.get("highway") in WALKABLE:
            add_trail(cells, thin(points_of(thing.nodes), shared))
        elif "name" in thing.tags and any(kind in thing.tags for kind in KINDS):
            if position := position_of(thing):
                for name in names_of(thing.tags):
                    add_place(places[name], position)


def points_of(nodes):
    return [(round(n.location.x / OSM_PARTS), round(n.location.y / OSM_PARTS), n.ref) for n in nodes if n.location.valid()]


def position_of(thing):
    """The middle of a thing as longitude and latitude. A closed way comes again as an area, so it is left out here."""
    if thing.is_node():
        return round(thing.location.x / OSM_PARTS), round(thing.location.y / OSM_PARTS)
    if thing.is_way() and not thing.is_closed():
        points = points_of(thing.nodes)
        return points[len(points) // 2][:2] if points else None
    if thing.is_area():
        points = [point for ring in thing.outer_rings() for point in points_of(ring)]
        xs, ys = [x for x, _, _ in points], [y for _, y, _ in points]
        return ((min(xs) + max(xs)) // 2, (min(ys) + max(ys)) // 2) if points else None
    return None


def names_of(tags):
    """Several languages or spellings can stand in one name, like in Biel/Bienne."""
    values = [tags[key] for key in NAME_KEYS if key in tags]
    return {" ".join(part.split()) for value in values for part in value.replace("/", ";").split(";")} - {""}


def add_place(found, position):
    """The platforms of a station or the parts of a stream are one place."""
    if all(distance(position, other) > SAME_PLACE for other in found):
        found.append(position)


def distance(a, b):
    return hypot((a[0] - b[0]) * width_at(a[1]), a[1] - b[1]) * METERS_PER_PART


def width_at(y):
    """How much shorter a step to the east is than one to the north."""
    return cos(radians(y / PARTS_PER_DEGREE))


def positions(found):
    return "\t".join(f"{y}\t{x}" for x, y in found)


def thin(points, shared):
    """Leaves out points that hardly bend a trail (Douglas-Peucker)."""
    if len(points) < 2:
        return []
    kept = {0, len(points) - 1} | {index for index, (_, _, ref) in enumerate(points) if shared.get(ref)}
    stops = sorted(kept)
    open_parts = list(zip(stops, stops[1:]))
    while open_parts:
        start, end = open_parts.pop()
        between = range(start + 1, end)
        if not between:
            continue
        furthest = max(between, key=lambda index: bend(points[index], points[start], points[end]))
        if bend(points[furthest], points[start], points[end]) > MAX_BEND:
            kept.add(furthest)
            open_parts += [(start, furthest), (furthest, end)]
    return [points[index][:2] for index in sorted(kept)]


def bend(point, start, end):
    """How many meters a point is away from the straight line between two others."""
    width = width_at(start[1])
    x, y = (point[0] - start[0]) * width, point[1] - start[1]
    to_x, to_y = (end[0] - start[0]) * width, end[1] - start[1]
    square = to_x * to_x + to_y * to_y
    share = min(max((x * to_x + y * to_y) / square, 0), 1) if square else 0
    return hypot(x - share * to_x, y - share * to_y) * METERS_PER_PART


def add_trail(cells, points):
    """Cuts a trail wherever it enters another cell. Both parts have the point there."""
    part = points[:1]
    for start, end in zip(points, points[1:]):
        if start == end:
            continue
        if cell_of(start) != cell_of(part[0]):
            write(cells, part)
            part = [start]
        part.append(end)
    if len(part) > 1:
        write(cells, part)


def cell_of(point):
    return point[0] // CELL, point[1] // CELL


def write(cells, points):
    cell = cell_of(points[0])
    out = cells[cell]
    out += varint(len(points))
    last_x, last_y = cell[0] * CELL, cell[1] * CELL
    for x, y in points:
        out += varint(x - last_x) + varint(y - last_y)
        last_x, last_y = x, y


def varint(value):
    """Small numbers take one byte, whatever their sign."""
    rest = value * 2 if value >= 0 else -value * 2 - 1
    out = bytearray()
    while rest > 127:
        out.append(rest & 127 | 128)
        rest >>= 7
    out.append(rest)
    return out


if __name__ == "__main__":
    main(*sys.argv[1:])
