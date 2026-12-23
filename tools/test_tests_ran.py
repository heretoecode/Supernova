"""0.161 (R327): a test that is written and never run fails the build."""
import tempfile
import unittest
from pathlib import Path

try:
    import tests_ran
except ImportError:
    from tools import tests_ran

ROOT = Path(__file__).resolve().parent.parent
SOURCE = """package made.up;
/** Not one: {@code @Test public void inAComment()}. */
@RunWith(RobolectricTestRunner.class)
public class HomeTest
{
    @Test
    @Config(sdk = {28, 30})
    public void opens() throws Exception { open("smb://nas"); }
    // @Test public void crossedOut() {}
    @Test(expected = IOException.class) public void restarts() { }
    @Test public void closes() { }
}
"""
RESULT = """<testsuite name="made.up.HomeTest"><testcase name="opens[28]" classname="made.up.HomeTest"/>
<testcase name="opens[30]" classname="made.up.HomeTest"/>{rest}</testsuite>"""


class TestsRanTest(unittest.TestCase):
    def setUp(self):
        folder = Path(tempfile.mkdtemp())
        self.source = folder / "source"
        self.results = folder / "results"
        self.source.mkdir()
        self.results.mkdir()
        (self.source / "HomeTest.java").write_text(SOURCE)

    def gone(self, rest):
        (self.results / "TEST-made.up.HomeTest.xml").write_text(RESULT.replace("{rest}", rest))
        return tests_ran.missing(*tests_ran.written(self.source), tests_ran.ran(self.results))

    def test_all_of_them_ran(self):
        self.assertEqual([], self.gone('<testcase name="restarts" classname="made.up.HomeTest"/>'
                                       '<testcase name="closes" classname="made.up.HomeTest"/>'))

    def test_one_that_ended_the_program_and_the_one_after_it_are_named(self):
        self.assertEqual(["HomeTest.closes: in no result", "HomeTest.restarts: skipped"],
                         self.gone('<testcase name="restarts" classname="made.up.HomeTest"><skipped/></testcase>'))

    def test_a_shared_test_counts_where_it_ran(self):
        (self.source / "HomeTest.java").write_text(SOURCE.replace("public class", "public abstract class"))
        (self.results / "TEST-made.up.TvHomeTest.xml").write_text(
            '<testsuite><testcase name="opens" classname="made.up.TvHomeTest"/>'
            '<testcase name="restarts" classname="made.up.TvHomeTest"/></testsuite>')
        self.assertEqual(["HomeTest.closes: in no result"],
                         tests_ran.missing(*tests_ran.written(self.source), tests_ran.ran(self.results)))

    def test_every_skip_is_a_test_with_its_reason(self):
        tests, _ = tests_ran.written(ROOT / "src/test/java")
        for name, reason in tests_ran.SKIPS.items():
            self.assertIn(name.split(".")[1], tests[name.split(".")[0]])
            self.assertGreater(len(reason), 20)

    def test_conformance_checks_it(self):
        steps = (ROOT / ".github/workflows/supernova-0157-conformance.yml").read_text()
        self.assertIn("python3 tools/tests_ran.py", steps)


if __name__ == "__main__":
    unittest.main()
