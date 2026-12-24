"""The pretend Androids are fetched before the tests, patiently, and every one the tests ask for is on the list."""
import hashlib
import importlib.util
import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / ".github" / "build"
SPEC = importlib.util.spec_from_file_location("fetch_pretend_android", BUILD / "fetch-pretend-android.py")
FETCH = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(FETCH)


class PretendAndroidTest(unittest.TestCase):
    def test_a_refusal_is_asked_again_elsewhere_and_later(self):
        good = b"android"
        answers = iter([OSError("429"), b"half of it", OSError("429"), good])
        asked = []

        def reading(address):
            asked.append(address)
            answer = next(answers)
            if isinstance(answer, OSError):
                raise answer
            return answer

        data = FETCH.fetched("a.jar", hashlib.sha512(good).hexdigest(), ("one", "two"), (0, 0), reading)
        self.assertEqual(good, data)
        self.assertEqual(["one/a.jar", "two/a.jar", "one/a.jar", "two/a.jar"], asked)

    def test_the_wrong_file_is_never_taken(self):
        with self.assertRaises(SystemExit) as stopped:
            FETCH.fetched("a.jar", "0" * 128, ("one",), (0, 0), lambda address: b"something else")
        self.assertIn("not the file it should be", str(stopped.exception))

    def test_every_version_the_tests_run_on_is_on_the_list(self):
        known = {int(version) for version in json.loads((BUILD / "pretend-android.json").read_text())}
        used = set()
        for test in (ROOT / "src" / "test" / "java").rglob("*.java"):
            for one in re.findall(r"\bsdk ?= ?(\{[^}]*\}|\d+)", test.read_text()):
                used.update(int(number) for number in re.findall(r"\d+", one))
        self.assertTrue(used)
        self.assertLessEqual(used, known)

    def test_the_conformance_run_fetches_them_before_the_tests(self):
        run = (ROOT / ".github" / "workflows" / "supernova-0157-conformance.yml").read_text()
        self.assertLess(run.index("fetch-pretend-android.py"), run.index("testNoamazonReleaseUnitTest"))


if __name__ == "__main__":
    unittest.main()
