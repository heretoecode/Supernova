"""0.160.5 item 4: the coverage figures are read right, may only go up, and conformance checks them."""
import json
import re
import tempfile
import unittest
from pathlib import Path

try:
    import coverage_figures as figures
except ImportError:
    from tools import coverage_figures as figures

ROOT = Path(__file__).resolve().parent.parent
REPORT = """<?xml version="1.0"?><report name="made up">
<package name="com/archos/mediacenter/video/player">
 <class name="com/archos/mediacenter/video/player/PlayerService" sourcefilename="PlayerService.java">
  <method name="play" desc="()V" line="7"><counter type="LINE" missed="9" covered="9"/></method>
  <counter type="LINE" missed="30" covered="10"/><counter type="METHOD" missed="1" covered="1"/></class>
 <class name="com/archos/mediacenter/video/player/PlayerService$1" sourcefilename="PlayerService.java">
  <counter type="LINE" missed="0" covered="10"/></class>
</package>
<package name="com/archos/mediaprovider/video">
 <class name="com/archos/mediaprovider/video/VideoStore" sourcefilename="VideoStore.java">
  <counter type="LINE" missed="0" covered="50"/></class></package>
</report>"""


class CoverageTest(unittest.TestCase):
    def setUp(self):
        path = Path(tempfile.mkdtemp()) / "coverage.xml"
        path.write_text(REPORT)
        self.found = figures.classes(path)

    def test_each_area_counts_its_own_lines_once(self):
        self.assertEqual([("com/archos/mediacenter/video/player/PlayerService", 20, 30),
                          ("com/archos/mediaprovider/video/VideoStore", 50, 0)], self.found)
        shares = figures.areas(self.found)
        self.assertEqual(40.0, shares["Player control"])
        self.assertEqual(100.0, shares["Database"])
        self.assertEqual(70.0, shares["Everything"])

    def test_a_figure_may_only_go_up(self):
        now = {"Everything": 70.0, "Database": 99.9}
        self.assertEqual([], figures.slipped(now, {"Everything": 60.0, "Database": 100.0}))
        self.assertEqual(1, len(figures.slipped(now, {"Everything": 70.3, "Database": 99.9})))

    def test_every_area_has_its_figure_and_conformance_checks_it(self):
        kept = json.loads(figures.STORE.read_text())["areas"]
        self.assertEqual({figures.EVERYTHING, *figures.AREAS}, set(kept))
        steps = (ROOT / ".github" / "workflows" / "supernova-0157-conformance.yml").read_text()
        self.assertRegex(steps, re.compile(r"coverage\.gradle.*supernovaCoverage", re.S))
        self.assertIn("python3 tools/coverage_figures.py", steps)


if __name__ == "__main__":
    unittest.main()
