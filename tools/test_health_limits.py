"""0.160.4 item 6: the emulator is held to the limits the diagnostics report uses."""
import contextlib
import io
import json
import re
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools/health"))
import limits  # noqa: E402

SUMMARY = """Health summary (over the limit first)
OVER  Memory on home: peak 610 MB, average 300 MB (limit 450 MB)
OVER  Slowest page switch: home → movies, 900 ms (limit 400 ms)
OVER  Slow frames on MainActivity: 40.0 % (limit 2.0 %)
OVER  Freezes of a second or more: 2, longest seen 1800 ms (limit 0)
ok    Cold start to Home: slowest 2100 ms (limit 4000 ms)
"""


class LimitsTest(unittest.TestCase):
    def result(self, summary, store):
        with tempfile.TemporaryDirectory() as folder:
            with zipfile.ZipFile(Path(folder) / "report.zip", "w") as packed:
                packed.writestr("summary.txt", summary)
            stored = Path(folder) / "limits.json"
            stored.write_text(json.dumps(store))
            with mock.patch.object(limits, "STORE", stored), contextlib.redirect_stdout(io.StringIO()) as said:
                return limits.main(Path(folder)), said.getvalue()

    def test_only_the_watched_lines_count(self):
        self.assertEqual(3, len(limits.over(SUMMARY)))
        self.assertEqual([610, 900, 2], [limits.measured(line) for line in limits.over(SUMMARY)])

    def test_reports_first_then_enforces(self):
        self.assertEqual(0, self.result(SUMMARY, {"enforcing": False, "allowances": []})[0])
        self.assertEqual(1, self.result(SUMMARY, {"enforcing": True, "allowances": []})[0])

    def test_an_allowance_has_an_end(self):
        store = {"enforcing": True, "allowances": [
            {"line": "Slowest page switch", "up_to": 1000, "why": "made up"},
            {"line": "Memory on", "up_to": 600, "why": "made up"}]}
        code, said = self.result(SUMMARY, store)
        self.assertEqual(1, code)
        self.assertIn("allowed on an emulator: Slowest page switch", said)
        self.assertIn("OVER: Memory on home", said)

    def test_a_crash_always_fails(self):
        crashed = "Crashes (newest first): 1\n  22 Dec 01:00  Crashed: made up\n"
        self.assertEqual(1, self.result(crashed, {"enforcing": False, "allowances": []})[0])

    def test_the_lines_are_the_apps_own(self):
        summary = (ROOT / "src/main/java/com/archos/mediacenter/video/diagnostics/DiagnosticHealthSummary.java")
        words = summary.read_text()
        for line in limits.WATCHED:
            self.assertTrue(re.search('"' + line, words), line + " is no longer what the app writes")

    def test_every_allowance_says_why(self):
        for allowance in json.loads((ROOT / "tools/health/limits.json").read_text())["allowances"]:
            self.assertTrue(allowance["why"])
            self.assertTrue(allowance["line"].startswith(limits.WATCHED))


if __name__ == "__main__":
    unittest.main()
