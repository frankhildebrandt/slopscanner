import unittest

from shapely.geometry import box, mapping

from areas import sources, with_strip


def extract(name, area, parent=None):
    urls = {"pbf": f"https://example.org/{name}.osm.pbf"}
    return {"properties": {"id": name, "parent": parent, "urls": urls}, "geometry": mapping(area)}


class AreasTest(unittest.TestCase):
    def test_strip_is_equally_wide_in_all_directions(self):
        west, south, _, _ = with_strip(box(8, 59.9, 9, 60.1)).bounds
        self.assertAlmostEqual(15 / 111.2, 59.9 - south, places=3)
        self.assertAlmostEqual(2 * 15 / 111.2, 8 - west, places=3)

    def test_neighbors_are_taken_only_if_they_are_near(self):
        extracts = [extract("here", box(8, 46, 9, 47)), extract("near", box(9.1, 46, 10, 47)), extract("far", box(9.5, 46, 10, 47))]
        self.assertEqual(["https://example.org/here.osm.pbf", "https://example.org/near.osm.pbf"], sources(extracts, with_strip(box(8, 46, 9, 47))))

    def test_parts_are_taken_instead_of_the_whole(self):
        extracts = [extract("land", box(8, 46, 10, 47)), extract("part", box(8, 46, 9, 47), "land"), extract("dach", box(0, 40, 20, 60))]
        self.assertEqual(["https://example.org/part.osm.pbf"], sources(extracts, with_strip(box(8, 46, 9, 47))))


if __name__ == "__main__":
    unittest.main()
