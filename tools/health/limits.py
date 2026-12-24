#!/usr/bin/env python3
"""0.160.4 item 6: the diagnostics report's own limits, held against the emulator's walk.

    python3 tools/health/limits.py health

The app writes its report at the end of the walk exactly as it would for the owner; its health summary marks each line
that is over a limit. The ones that matter here (cold start, page times, freezes, memory) fail the job once
limits.json says "enforcing": true. An emulator draws without a graphics chip, so a limit it can't meet for that
reason alone may have an allowance there, each with its reason. Crashes fail the job whatever limits.json says.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

STORE = Path(__file__).with_name("limits.json")
WATCHED = ("Cold start to Home", "Slowest page switch", "Files tab", "Freezes", "Memory on")


def over(summary):
    """The watched lines the app's own summary marks as over their limit."""
    lines = [line[6:].strip() for line in summary.splitlines() if line.startswith("OVER  ")]
    return [line for line in lines if line.startswith(WATCHED)]


def measured(line):
    """The figure a line is judged by: its milliseconds or megabytes, or for freezes how many there were."""
    if line.startswith("Freezes"):
        return int(re.search(r": (\d+)", line).group(1))
    return int(re.search(r"(\d+) (?:ms|MB)", line).group(1))


def judged(lines, allowances):
    """(what fails, what an allowance lets through)."""
    failing = []
    allowed = []
    for line in lines:
        most = [entry for entry in allowances if line.startswith(entry["line"])]
        fine = most and measured(line) <= most[0]["up_to"]
        (allowed if fine else failing).append(line)
    return failing, allowed


def crashes(summary):
    return [line.strip() for line in summary.splitlines() if re.match(r"Crashes \(newest first\): \d+", line)]


def froze(packed):
    """Where the screen's thread was at each freeze, the most frequent first: (times, longest ms, page, steps)."""
    places = {}
    for name in packed.namelist():
        for line in packed.read(name).decode(errors="replace").splitlines():
            if '"main_thread_freeze"' not in line:
                continue
            try:
                freeze = json.loads(line)
            except ValueError:
                continue
            steps = str(freeze.get("trace", "")).split("\n")
            ours = [step.strip() for step in steps if "archos" in step][:4] or [step.strip() for step in steps[:4]]
            page = str(freeze.get("page", freeze.get("screen", "")))
            known = places.setdefault((page, tuple(ours)), [0, 0])
            known[0] += 1
            known[1] = max(known[1], int(freeze.get("waited_ms", 0)))
    return sorted(((n, worst, page, steps) for (page, steps), (n, worst) in places.items()), reverse=True)


def main(folder):
    store = json.loads(STORE.read_text())
    if not (folder / "report.zip").exists():
        sys.exit("The app never gave its report: it was gone, or too busy to answer.")
    with zipfile.ZipFile(folder / "report.zip") as packed:
        summary = packed.read("summary.txt").decode()
        freezes = froze(packed)
    failing, allowed = judged(over(summary), store["allowances"])
    crashed = crashes(summary)
    print("## The report's own limits")
    for line in failing:
        print("- OVER:", line)
    for line in allowed:
        print("- Over, but allowed on an emulator:", line)
    for line in crashed:
        print("- CRASHED:", line)
    for times, worst, page, steps in freezes[:12]:
        print("- Froze %d times, %d ms at most, on %s: %s" % (times, worst, page or "no page", " < ".join(steps)))
    if not failing and not crashed:
        print("- Everything within its limits.")
    if crashed or failing and store["enforcing"]:
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(Path(sys.argv[1])))
