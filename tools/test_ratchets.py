import json
import tempfile
import unittest
from pathlib import Path

import ratchets

ROOT = Path(__file__).resolve().parents[1]


class RatchetTest(unittest.TestCase):
    def test_giant_files_have_not_grown(self):
        self.assertEqual([], ratchets.giant_file_problems(ROOT))

    def test_every_giant_file_is_stored(self):
        stored = ratchets.load(ROOT)["giant_files"]
        names = {Path(name).name for name in stored}
        expected = {"PlayerActivity.java", "PlayerService.java", "PreviewPages.java", "PlayerController.java",
                    "FilesPage.java"}
        self.assertEqual(expected, names)

    def test_a_grown_file_is_caught(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / "docs/0.159").mkdir(parents=True)
            (root / "Big.java").write_text("a\nb\nc\n")
            store = {"giant_files": {"Big.java": 2}, "build_warnings": None, "lint_warnings": None}
            (root / "docs/0.159/RATCHETS.json").write_text(json.dumps(store))
            self.assertEqual(["Big.java grew: 3 lines, stored 2"], ratchets.giant_file_problems(root))

    def test_build_warnings_are_counted_once_each(self):
        log = "\n".join([
            "Foo.java:3: warning: [deprecation] old",
            "Foo.java:3: warning: [deprecation] old",
            "w: Bar.kt:1:1 unused",
            "BUILD SUCCESSFUL",
        ])
        self.assertEqual(2, ratchets.build_warnings(log))

    def test_counts_may_only_go_down(self):
        self.assertEqual([], ratchets.compare("Lint warnings", 5, 6))
        self.assertEqual([], ratchets.compare("Lint warnings", 5, None))
        self.assertEqual(["Lint warnings went up: 7, stored 6"], ratchets.compare("Lint warnings", 7, 6))


if __name__ == "__main__":
    unittest.main()
