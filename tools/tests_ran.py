#!/usr/bin/env python3
"""Every test that is written was run (0.161, R327; the deep audit's check 21).

    python3 tools/tests_ran.py            after the tests (conformance): the app's and both libraries' sources
                                          against their results

A test may end the whole test program: one pressed "Restart now", and the app did. Gradle then calls the test skipped,
leaves out whatever was still to come in its class, and the build stays green. So the build fails when a test in the
source is in no result, or was skipped without its reason in SKIPS.
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
# Each module's test sources and its results. A library that isn't beside the app (a local run) is left out.
MODULES = {
    "app": (ROOT / "src/test/java", ROOT / "build/test-results/testNoamazonReleaseUnitTest"),
    "MediaLib": (ROOT.parent / "MediaLib/test/java", ROOT.parent / "MediaLib/build/test-results/testReleaseUnitTest"),
    "FileCore": (ROOT.parent / "FileCoreLibrary/test/java",
                 ROOT.parent / "FileCoreLibrary/build/test-results/testReleaseUnitTest"),
}
BY_HAND = "a measurement of real servers, given by hand"
REAL_LIBRARY = "needs a real library, given by hand"
SKIPS = {
    "app": {
        "NextListingChildMain.realBlockingListing": "does its work in a program of its own, started by another test",
    },
    "MediaLib": {
        "RealDatabasePruningTest.realDatabaseUpgradesCleanlyAndPassesIntegrityCheck": REAL_LIBRARY,
        "RealDatabasePruningTest.syntheticUsbBacklogIsPrunedAndLeavesDatabaseConsistent": REAL_LIBRARY,
    },
    "FileCore": {
        "SpeedTestTransferTest.compareTransferRates": BY_HAND,
        "WebdavPropfindBenchmarkTest.compareMinimalPropertiesWithAllprop": BY_HAND,
    },
}
TEST = re.compile(r"@Test\b.*?\bvoid\s+(\w+)\s*\(", re.S)
COMMENT = re.compile(r"/\*.*?\*/|^\s*//[^\n]*", re.S | re.M)


def written(source):
    """{class: its tests} from the Java sources; {class} of those only other classes run (abstract ones)."""
    tests, shared = {}, set()
    for file in sorted(source.rglob("*.java")):
        text = COMMENT.sub("", file.read_text(encoding="utf-8"))
        names = set(TEST.findall(text))
        if not names or re.search(r"@Ignore\b[^;{]*\bclass\s+" + file.stem, text):
            continue
        tests[file.stem] = names
        if re.search(r"\babstract\s+class\s+" + file.stem, text):
            shared.add(file.stem)
    return tests, shared


def ran(results):
    """{class: {test: whether it ran}}; a class within a class counts with the outer one."""
    found = {}
    for file in results.rglob("*.xml"):
        for case in ET.parse(file).getroot().iter("testcase"):
            name = case.get("classname").rsplit(".", 1)[-1].split("$")[0]
            test = re.sub(r"\[.*$", "", case.get("name"))
            tests = found.setdefault(name, {})
            tests[test] = tests.get(test, False) or case.find("skipped") is None
    return found


def missing(tests, shared, found, skips=()):
    """The written tests nobody ran, each with what became of it; `skips` are the ones that may be left out."""
    everywhere = {test for tests_of in found.values() for test, did in tests_of.items() if did}
    gone = []
    for name, wanted in tests.items():
        for test in sorted(wanted):
            did = (test in everywhere or None) if name in shared else found.get(name, {}).get(test)
            if not did and f"{name}.{test}" not in skips:
                gone.append(f"{name}.{test}: " + ("skipped" if did is False else "in no result"))
    return gone


def main():
    gone = []
    for module, (source, results) in MODULES.items():
        if module != "app" and not source.is_dir():
            continue
        tests, shared = written(source)
        lost = missing(tests, shared, ran(results), SKIPS[module])
        print(f"TESTS RUN {module}: {sum(map(len, tests.values())) - len(lost)} of {sum(map(len, tests.values()))}")
        gone += [f"{module} {one}" for one in lost]
    for one in gone:
        print("NEVER RAN", one)
    if gone:
        print("A test that ends the test program takes the rest of its class with it: give it a way out of its own.")
    return 1 if gone else 0


if __name__ == "__main__":
    sys.exit(main())
