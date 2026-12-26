import tempfile
import unittest
import zipfile
from pathlib import Path

from build import main, varint

MAP = """<osm version="0.6">
  <node id="1" version="1" lat="46.00000" lon="8.04000"/>
  <node id="2" version="1" lat="46.00000" lon="8.04500"/>
  <node id="3" version="1" lat="46.00000" lon="8.06000"/>
  <node id="4" version="1" lat="46.01000" lon="8.02000"><tag k="name" v="Oberdorf/Dessus"/><tag k="place" v="village"/></node>
  <node id="5" version="1" lat="46.01100" lon="8.02000"><tag k="name" v="Oberdorf"/><tag k="railway" v="station"/></node>
  <node id="6" version="1" lat="46.02000" lon="8.02000"><tag k="name" v="Bakery"/><tag k="shop" v="bakery"/></node>
  <way id="1" version="1"><nd ref="1"/><nd ref="2"/><nd ref="3"/><tag k="highway" v="path"/></way>
  <way id="2" version="1"><nd ref="1"/><nd ref="4"/><tag k="highway" v="motorway"/></way>
</osm>"""


class BuildTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with tempfile.TemporaryDirectory() as folder:
            extract, package = Path(folder, "map.osm"), Path(folder, "map.zip")
            extract.write_text(MAP)
            main(str(extract), str(package))
            with zipfile.ZipFile(package) as file:
                cls.files = {name: file.read(name) for name in file.namelist()}

    def test_names_have_their_places_and_a_station_is_no_second_one(self):
        self.assertEqual("Dessus\t4601000\t802000\nOberdorf\t4601000\t802000\n", self.files["names.txt"].decode())

    def test_straight_trail_keeps_only_its_ends_and_lies_in_the_cell_where_it_starts(self):
        trail = varint(2) + varint(4000) + varint(0) + varint(2000) + varint(0)
        self.assertEqual(bytes(trail), self.files["trails/160_920"])
        self.assertEqual({"LICENSE.txt", "names.txt", "trails/160_920"}, set(self.files))

    def test_license_is_named(self):
        self.assertIn("Open Database License", self.files["LICENSE.txt"].decode())


if __name__ == "__main__":
    unittest.main()
