#!/usr/bin/env python3
"""How much of Supernova's own code its tests run (0.160.5 item 4): the figures may only go up.

    python3 tools/coverage_figures.py                compares with docs/0.160/COVERAGE.json (conformance, after the tests)
    python3 tools/coverage_figures.py --record       keeps today's figures, where they are higher
    python3 tools/coverage_figures.py --least 30     the classes with the most lines no test runs, in the areas that matter

The report comes from `-I .github/build/coverage.gradle … supernovaCoverage`. A figure is the share of lines run, in
percent; an area may slip by a quarter of a point (which of two threads gets there first differs from run to run).
"""
import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPORT = ROOT / "build" / "reports" / "coverage" / "coverage.xml"
STORE = ROOT / "docs" / "0.160" / "COVERAGE.json"
SLIP = 0.25
EVERYTHING = "Everything"
# Where a fault costs the most: playing, reaching the files, the library's own records, and where you were.
AREAS = {
    "Player control": re.compile(r"^com/archos/mediacenter/video/player/"),
    "Network shares": re.compile(r"^com/archos/(filecorelibrary|mediacenter/filecoreextension)/"),
    "Database": re.compile(r"^com/archos/mediaprovider/"),
    "Continue Watching": re.compile(r"/(PreviewHomeRows|PreviewSeriesJourney|ViewingHistory|PreviewUpNext"
                                    r"|PlaybackResumePolicy|ExternalResumeIntent)$"),
}


def classes(report):
    """(name, lines run, lines not run) of each class; a class within a class counts with the outer one."""
    found = {}
    for _, element in ET.iterparse(report):
        if element.tag != "class":
            continue
        name = element.get("name").split("$")[0]
        for counter in element.findall("counter"):
            if counter.get("type") == "LINE":
                run, missed = found.get(name, (0, 0))
                found[name] = (run + int(counter.get("covered")), missed + int(counter.get("missed")))
        element.clear()
    return [(name, run, missed) for name, (run, missed) in sorted(found.items())]


def areas(found):
    figures = {EVERYTHING: share(found)}
    for area, names in AREAS.items():
        figures[area] = share([one for one in found if names.search(one[0])])
    return figures


def share(found):
    run = sum(one[1] for one in found)
    every = run + sum(one[2] for one in found)
    return round(100 * run / every, 2) if every else 0.0


def slipped(figures, stored):
    return [f"{area}: {figures.get(area, 0)} % of its lines are run by a test, down from {kept} %"
            for area, kept in stored.items() if figures.get(area, 0) < kept - SLIP]


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--report", type=Path, default=REPORT)
    options.add_argument("--record", action="store_true")
    options.add_argument("--least", type=int, default=0)
    chosen = options.parse_args()
    found = classes(chosen.report)
    figures = areas(found)
    kept = json.loads(STORE.read_text()) if STORE.exists() else {"areas": {}}
    for area, figure in figures.items():
        print(f"{area}: {figure} % (kept: {kept['areas'].get(area, 'not yet')})")
    for name, run, missed in sorted((one for one in found if any(area.search(one[0]) for area in AREAS.values())),
                                    key=lambda one: -one[2])[:chosen.least]:
        print(f"  {missed:5d} of {run + missed:5d} lines never run  {name}")
    if chosen.record:
        kept["areas"] = {area: max(figure, kept["areas"].get(area, 0)) for area, figure in figures.items()}
        STORE.write_text(json.dumps(kept, indent=1) + "\n")
        return 0
    wrong = slipped(figures, kept["areas"])
    for line in wrong:
        print("LOWER  " + line)
    return 1 if wrong else 0


if __name__ == "__main__":
    sys.exit(main())
