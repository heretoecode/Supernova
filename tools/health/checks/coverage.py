"""Check 60: which code no test touches, by area.

Every conformance run already measures it while it runs the tests (tools/coverage_figures.py), and keeps the whole
report for a while. This reads the newest one instead of running two hours of tests again, and lists what nobody runs,
area by area: whole classes first, then the ones with the most lines left out. Untested code is not a fault, so this
makes no findings; an area that fell since the last health run is one.
"""
import json
import re
import sys
from pathlib import Path

import kept

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import coverage_figures as figures  # noqa: E402

ROOT = "com/archos/mediacenter/video/"
#: The first that fits. What is left over is told under its own folder.
AREAS = [("Player", r"video/(player|cast)/|/avos/|Subtitle|Playback"), ("Transfers", r"/transfers/"),
         ("Settings", r"/settings/"), ("Files and connections", r"filecore|/files/|/browser/|smb|sftp|upnp|Network"),
         ("Search", r"Search|/search"), ("Details", r"/details/|Details|FixMatch|Artwork"),
         ("Home", r"/Home|Hero|/leanback/Preview"), ("Library", r"/Library|CustomLibrary|/leanback/"),
         ("Scanning and matching", r"scrape|mediascraper|scann?ing|mediaprovider"),
         ("Trakt, Seerr and other services", r"[Tt]rakt|[Ss]eerr|/metadata/|[Jj]ellyfin"),
         ("Diagnostics", r"/diagnostics/"), ("Backup and database", r"[Bb]ackup|[Dd]atabase|/db/")]
#: Fewer lines than this and a class is too small to list by name.
SMALL = 30
FELL = 1.0


def area(name):
    return next((called for called, names in AREAS if re.search(names, name)), "Everything else")


def by_area(classes):
    """{area: {share, lines, never: [whole classes], least: [the most lines left out]}}. Pure, for its test."""
    grouped = {}
    for one in classes:
        grouped.setdefault(area(one[0]), []).append(one)
    told = {}
    for called, members in sorted(grouped.items()):
        never = sorted((one for one in members if one[1] == 0 and one[2] >= SMALL), key=lambda one: -one[2])
        least = sorted((one for one in members if one[1] and one[2] >= SMALL), key=lambda one: -one[2])
        told[called] = {"share": figures.share(members), "lines": sum(one[1] + one[2] for one in members),
                        "never": [(short(one[0]), one[2]) for one in never],
                        "least": [(short(one[0]), one[2], one[1] + one[2]) for one in least[:25]]}
    return told


def short(name):
    return name.rpartition("/")[2]


def written(told, run):
    lines = ["# What no test touches", "", f"From the tests of conformance run {run}.", "",
             "| Area | Lines | Run by a test | Whole classes never run |", "| --- | --- | --- | --- |"]
    for called, one in sorted(told.items(), key=lambda pair: pair[1]["share"]):
        lines.append(f"| {called} | {one['lines']} | {one['share']} % | {len(one['never'])} |")
    for called, one in sorted(told.items(), key=lambda pair: pair[1]["share"]):
        lines += ["", f"## {called}", ""]
        lines += [f"- `{name}`: none of its {count} lines" for name, count in one["never"]]
        lines += [f"- `{name}`: {missed} of {every} lines never run" for name, missed, every in one["least"]]
    return "\n".join(lines) + "\n"


def before(folder):
    """Each area's share as the last health run told it."""
    last = kept.last_summary(kept.aside(folder) / "last")
    if last is None:
        return {}
    checks = json.loads(last.read_text()).get("checks", [])
    mine = next((one for one in checks if one.get("check") == 60), {})
    return mine.get("measured", {}).get("run by a test, %", {})


def run(report):
    newest = kept.artifacts(kept.EVIDENCE)
    if not newest:
        report.skip("the coverage report", "no conformance run's evidence is kept any more")
        return
    folder = kept.fetch(newest[0], kept.aside(report.folder) / "evidence")
    found = next(iter(folder.rglob("coverage.xml")), None)
    if found is None:
        report.skip("the coverage report", "the newest conformance run kept none")
        return
    classes = figures.classes(found)
    told = by_area(classes)
    (report.folder / "coverage.md").write_text(written(told, newest[0]["workflow_run"]["id"]))
    report.measured["run by a test, %"] = {called: one["share"] for called, one in told.items()}
    report.measured["whole classes never run"] = {called: len(one["never"]) for called, one in told.items()}
    for one in classes:
        report.did(short(one[0]))
    for called, share in before(report.folder).items():
        now = told.get(called, {"share": 0})["share"]
        if now < share - FELL:
            report.find(called, f"tests run {now} % of its lines, down from {share} %", area="diagnostics",
                        key="coverage|" + called)


def rehearsal(folder):
    """A report as conformance keeps it, without GitHub."""
    from unittest import mock
    classes = [(ROOT + "player/PlayerActivity", 40, 60), (ROOT + "transfers/CopyMove", 0, 90)]
    lines = "".join(f'<class name="{name}"><counter type="LINE" missed="{missed}" covered="{ran}"/></class>'
                    for name, ran, missed in classes)

    def fetch(artifact, into):
        Path(into).mkdir(parents=True, exist_ok=True)
        (Path(into) / "coverage.xml").write_text(f"<report>{lines}</report>")
        return Path(into)
    return [mock.patch.object(kept, "artifacts", return_value=[{"id": 1, "workflow_run": {"id": 2}}]),
            mock.patch.object(kept, "fetch", fetch), mock.patch.object(kept, "last_summary", return_value=None)]
