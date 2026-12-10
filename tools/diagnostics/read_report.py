#!/usr/bin/env python3
"""Claude's weekly read of a Supernova diagnostics export, findings first (step 4 item 14, owner 6 Dec 2026).

Usage: python3 tools/diagnostics/read_report.py <export.zip or folder> [--version-code N]

Prints, in this order: crashes (with the last actions before each), memory climbs, frustration signals, jobs that
ran twice, slow start-ups, look issues, playback trouble, marked moments, the Home hero; then counts of everything
else. One routine for every report, so a week's read costs one run instead of a search through the log.
"""
import argparse
import collections
import json
from pathlib import Path
import re
import sys
import zipfile

STREAM = re.compile(r"\.jsonl(?:\.[0-9]+)?$")
MB = 1024 * 1024
CLIMB_MB = 300
REPEAT_MS = 2000


def lines(source):
    """Every JSON line in the export (a zip or a folder), each record once."""
    path = Path(source)
    seen = set()
    if path.is_dir():
        texts = [p.read_text(encoding="utf-8", errors="replace") for p in sorted(path.rglob("*")) if
                 p.is_file() and STREAM.search(p.name)]
    else:
        with zipfile.ZipFile(path) as archive:
            texts = [archive.read(n).decode("utf-8", errors="replace") for n in archive.namelist() if STREAM.search(n)]
    records = []
    for text in texts:
        for line in text.splitlines():
            try:
                record = json.loads(line)
            except ValueError:
                continue
            if not isinstance(record, dict):
                continue
            key = (record.get("process"), record.get("sequence")) if "sequence" in record else line
            if key in seen:
                continue
            seen.add(key)
            records.append(record)
    records.sort(key=lambda r: r.get("utc_ms", 0))
    return records


def findings(records, version_code=None):
    """The findings, as a list of lines, most serious first."""
    if version_code is not None:
        records = [r for r in records if r.get("app_version") == version_code]
    out = []
    crashes = [r for r in records if r.get("event") in ("uncaught_exception", "previous_session_unclean_exit")]
    for crash in reversed(crashes):
        out.append("CRASH %s %s · before it: %s" % (crash.get("utc_ms"), crash.get("event"),
                                                     crash.get("last_actions", "not recorded")))
    first = peak = None
    for sample in records:
        if sample.get("event") != "memory_sample" or sample.get("foreground") is False:
            continue
        used = sample.get("native_heap", 0)
        first = used if first is None else first
        peak = used if peak is None or used > peak else peak
    if first is not None and peak - first > CLIMB_MB * MB:
        out.append("MEMORY native climbed %d MB (from %d to %d MB)" % ((peak - first) // MB, first // MB, peak // MB))
    signals = collections.Counter(
        (r.get("kind"), r.get("screen")) for r in records if r.get("event") == "frustration_signal")
    for (kind, screen), count in signals.most_common():
        out.append("FRUSTRATION %s on %s ×%d" % (kind, screen, count))
    last = {}
    repeats = collections.Counter()
    jobs = {"indexed_library_counts": "Library read", "backup_auto_done": "Backup", "search_results": "Search",
            "scan_started": "Scan"}
    for record in records:
        job = jobs.get(record.get("event"))
        if job is None:
            continue
        at = record.get("utc_ms", 0)
        if job in last and at - last[job] < REPEAT_MS:
            repeats[job] += 1
        last[job] = at
    for overlap in (r for r in records if r.get("event") == "job_overlap"):
        repeats[overlap.get("job", "?") + " (twice at once)"] += 1
    for job, count in repeats.most_common():
        out.append("REPEAT %s ran again straight after itself ×%d" % (job, count))
    starts = [r for r in records if r.get("event") == "startup_ready"]
    slow = [r for r in starts if r.get("first_frame_ms", 0) > 5000]
    if slow:
        out.append("STARTUP %d of %d start-ups over 5 s" % (len(slow), len(starts)))
    looks = collections.Counter(
        (r.get("screen"), r.get("kind"), r.get("item")) for r in records if r.get("event") == "look_issue")
    for (screen, kind, item), count in looks.most_common():
        out.append("LOOK %s · %s · %s ×%d" % (screen, kind, item, count))
    stalls = [r.get("duration_ms", 0) for r in records if r.get("event") == "playback_buffering_end"]
    if stalls and max(stalls) > 5000:
        out.append("PLAYBACK %d stalls, the longest %d s" % (len(stalls), max(stalls) // 1000))
    for mark in (r for r in records if r.get("event") == "manual_problem_marker"):
        out.append("MARKED %s %s %s" % (mark.get("utc_ms"), mark.get("category", ""), mark.get("screen", "")))
    held = collections.Counter(
        r.get("held_by") for r in records if r.get("event") == "home_hero_minute" and r.get("held_by"))
    for reason, count in held.most_common():
        out.append("HERO held by %s for %d min" % (reason, count))
    return out


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("export")
    parser.add_argument("--version-code", type=int)
    args = parser.parse_args(argv)
    records = lines(args.export)
    found = findings(records, args.version_code)
    print("Findings (%d)" % len(found))
    for line in found or ["none"]:
        print("  " + line)
    print("\nEvents (%d records)" % len(records))
    for event, count in collections.Counter(r.get("event") for r in records).most_common(40):
        print("  %-40s %d" % (event, count))
    return 0


if __name__ == "__main__":
    sys.exit(main())
