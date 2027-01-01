"""Check 59: wobbly tests: every test run again and again, and the ones that pass one time and fail another.

Nothing changes between the rounds but the machine's other work: every second round the processor is kept busy by
others, as on a day when GitHub is. A test that failed in some rounds and passed in others is a finding with what it
said; one that fails in every round isn't wobbly, and conformance says so already.
"""
import multiprocessing
import os
import time
import xml.etree.ElementTree as xml
from pathlib import Path

import javatests

TASKS = ["testNoamazonReleaseUnitTest", ":MediaLib:testReleaseUnitTest", ":FileCoreLibrary:testReleaseUnitTest"]
#: Seconds for all the rounds.
LONG = 5 * 3600
FEWEST = 3


def results(folders):
    """{test: what it said when it failed, or ""}."""
    told = {}
    for folder in folders:
        for file in sorted(Path(folder).rglob("TEST-*.xml")):
            for case in xml.parse(file).getroot().iter("testcase"):
                if case.find("skipped") is not None:
                    continue
                failed = case.find("failure") if case.find("failure") is not None else case.find("error")
                what = "" if failed is None else (failed.get("message") or failed.text or "it failed")[:600]
                told[f"{case.get('classname')}.{case.get('name')}"] = what
    return told


def wobbled(rounds):
    """{test: [what it said in each round]} of those with both a pass and a failure. Pure."""
    every = {name for one in rounds for name in one}
    told = {name: [one.get(name) for one in rounds if name in one] for name in sorted(every)}
    return {name: said for name, said in told.items() if any(said) and not all(said)}


def busy():
    while True:
        sum(range(100_000))


def one_round(report, number):
    others = []
    if number % 2 == 0:
        others = [multiprocessing.Process(target=busy, daemon=True) for _ in range(os.cpu_count() or 2)]
    for one in others:
        one.start()
    asked = [word for task in TASKS for word in (task, "--rerun")]
    try:
        javatests.gradle(*asked, "--continue", timeout=4 * 3600, log=report.folder / f"round{number}.log")
    finally:
        for one in others:
            one.terminate()
    root = javatests.APP
    return results([root / "build/test-results", root.parent / "MediaLib/build/test-results",
                    root.parent / "FileCoreLibrary/build/test-results"])


def run(report):
    began, rounds, longest = time.monotonic(), [], 0
    while len(rounds) < FEWEST or time.monotonic() - began + longest < LONG:
        start = time.monotonic()
        rounds.append(one_round(report, len(rounds) + 1))
        longest = max(longest, time.monotonic() - start)
        if not rounds[-1]:
            raise SystemExit("The tests didn't run: see round1.log")
        if len(rounds) >= FEWEST and time.monotonic() - began > LONG:
            break
    for name in rounds[0]:
        report.did(name)
    report.measured["rounds"] = len(rounds)
    report.measured["minutes a round"] = round(longest / 60)
    report.measured["failed in every round"] = [name for name in rounds[0] if all(one.get(name) for one in rounds)]
    for name, said in wobbled(rounds).items():
        failed = [number for number, what in enumerate(said, 1) if what]
        report.find(f"The test {name}", f"failed in {len(failed)} of {len(said)} rounds of the same code: "
                    f"{next(filter(None, said)).splitlines()[0][:200]}", area="engine", key=f"wobbly|{name}",
                    evidence={"rounds it failed in": failed,
                              "with the processor busy": all(one % 2 == 0 for one in failed)})


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    return [mock.patch.object(here, "LONG", 0),
            mock.patch.object(here, "one_round", lambda _,
                              number: {"a.Test.same": "", "a.Test.wobbles": "x" * (number % 2)})]
