"""0.160.3 item 4: the code scanners' reports are read rightly and their counts may only go down."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools/health"))
import scan  # noqa: E402

SPOTBUGS = """<BugCollection>
  <BugInstance type="NP_NULL_ON_SOME_PATH" priority="1">
    <LongMessage>Possible null pointer dereference of film</LongMessage>
    <SourceLine sourcepath="com/archos/Example.java" start="12"/>
  </BugInstance>
  <BugInstance type="WA_NOT_IN_LOOP" priority="2">
    <LongMessage>Wait not in loop</LongMessage>
    <Class classname="Example"><SourceLine sourcepath="com/archos/Example.java" start="40"/></Class>
  </BugInstance>
  <BugInstance type="DM_DEFAULT_ENCODING" priority="1">
    <LongMessage>Not one we count</LongMessage>
    <SourceLine sourcepath="com/archos/Example.java" start="50"/>
  </BugInstance>
</BugCollection>"""
PMD = """[WARN] something about a type
/work/nova/Video/src/main/java/com/archos/Example.java:88:\tCloseResource:\tEnsure that resources like this Cursor \
object are closed after use
"""
LINT = """<issues><issue id="WrongThread" message="Must be called from the UI thread">
<location file="Example.java" line="7"/></issue>
<issue id="Other" message="no"><location file="Example.java" line="8"/></issue></issues>"""


class HealthScanTest(unittest.TestCase):
    def test_reads_all_three_reports(self):
        with tempfile.TemporaryDirectory() as folder:
            bugs = Path(folder) / "spotbugs.xml"
            bugs.write_text(SPOTBUGS)
            lint = Path(folder) / "lint-results.xml"
            lint.write_text(LINT)
            found = scan.spotbugs_findings(bugs) + scan.pmd_findings(PMD) + scan.thread_findings(str(lint))
        self.assertEqual({scan.MISSING: 1, scan.LEFT_OPEN: 1, scan.WAITS: 1, scan.WRONG_THREAD: 1},
                         scan.counts(found))
        self.assertIn((scan.LEFT_OPEN, "com/archos/Example.java", 88,
                       "Ensure that resources like this Cursor object are closed after use"), found)

    def test_a_count_that_goes_up_is_named(self):
        now = {scan.MISSING: 3, scan.LEFT_OPEN: 2}
        self.assertEqual([], scan.compare(now, {scan.MISSING: 3, scan.LEFT_OPEN: 5}))
        self.assertEqual([], scan.compare(now, {}))
        self.assertEqual([f"{scan.MISSING}: 3, stored 2"], scan.compare(now, {scan.MISSING: 2}))

    def test_the_stored_counts_and_the_conformance_step_exist(self):
        stored = json.loads((ROOT / scan.STORE).read_text())["counts"]
        self.assertEqual({scan.MISSING, scan.LEFT_OPEN, scan.WAITS, scan.WRONG_THREAD}, set(stored))
        workflow = (ROOT / ".github/workflows/supernova-0157-conformance.yml").read_text()
        self.assertIn("tools/health/scan.py", workflow)


if __name__ == "__main__":
    unittest.main()
