"""Step 4 item 14: the weekly reading script finds the faults, most serious first."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "diagnostics"))
import read_report  # noqa: E402


def write(folder, records):
    text = "\n".join(json.dumps(r) for r in records) + "\n"
    (Path(folder) / "events.jsonl").write_text(text)


class ReadReportTest(unittest.TestCase):
    def test_findings_come_first_and_name_each_fault(self):
        mb = 1024 * 1024
        records = [
            {"process": "p", "sequence": 1, "utc_ms": 1000, "event": "memory_sample", "native_heap": 300 * mb},
            {"process": "p", "sequence": 2, "utc_ms": 2000, "event": "indexed_library_counts"},
            {"process": "p", "sequence": 3, "utc_ms": 2500, "event": "indexed_library_counts"},
            {"process": "p", "sequence": 4, "utc_ms": 3000, "event": "frustration_signal", "kind": "back_repeated",
             "screen": "Movies"},
            {"process": "p", "sequence": 5, "utc_ms": 4000, "event": "memory_sample", "native_heap": 900 * mb},
            {"process": "p", "sequence": 6, "utc_ms": 5000, "event": "uncaught_exception",
             "last_actions": "opened TV Shows · long press"},
            {"process": "p", "sequence": 6, "utc_ms": 5000, "event": "uncaught_exception",
             "last_actions": "opened TV Shows · long press"},
        ]
        with tempfile.TemporaryDirectory() as folder:
            write(folder, records)
            found = read_report.findings(read_report.lines(folder))
        self.assertTrue(found[0].startswith("CRASH"), found)
        self.assertEqual(1, sum(1 for f in found if f.startswith("CRASH")), "a record kept twice is one crash")
        self.assertIn("opened TV Shows", found[0])
        self.assertTrue(any(f.startswith("MEMORY native climbed 600 MB") for f in found), found)
        self.assertTrue(any("back_repeated on Movies" in f for f in found), found)
        self.assertTrue(any(f.startswith("REPEAT Library read") for f in found), found)

    def test_a_quiet_week_has_no_findings(self):
        with tempfile.TemporaryDirectory() as folder:
            write(folder, [{"process": "p", "sequence": 1, "utc_ms": 1, "event": "page_switch"}])
            self.assertEqual([], read_report.findings(read_report.lines(folder)))


if __name__ == "__main__":
    unittest.main()
