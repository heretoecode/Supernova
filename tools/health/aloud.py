#!/usr/bin/env python3
"""
Says a health run's results aloud in the job's own log, and writes them down again from there.

Whoever looks into a run can always read its log, but not always fetch its artifacts. `aloud.py --say summary reports`
prints summary.json, issues.json and small pictures of the first findings, packed, in lines that begin with @@.
`aloud.py --job health` does so for one job's own report, as soon as it ends.
`aloud.py --hear log.txt --to folder` makes the files again. All of it is made-up test media, so it may be public.
"""
import argparse
import base64
import io
import json
import re
import zlib
from pathlib import Path

LINE = 6000
PICTURES = 60
JOB_PICTURES = 40
SMALL = (640, 360)


def packed(name, data):
    """The lines that say one file. Pure."""
    told = base64.b64encode(zlib.compress(data, 9)).decode()
    parts = [told[at:at + LINE] for at in range(0, len(told), LINE)] or [""]
    return [f"@@{name}|{number}|{len(parts)}|{part}" for number, part in enumerate(parts, 1)]


def heard(log):
    """{name: bytes} of every file a log says whole. Pure."""
    parts = {}
    for name, number, of, part in re.findall(r"@@([\w./-]+)\|(\d+)\|(\d+)\|([A-Za-z0-9+/=]*)", log):
        parts.setdefault(name, {})[int(number)] = (int(of), part)
    return {name: zlib.decompress(base64.b64decode("".join(told[at][1] for at in sorted(told))))
            for name, told in parts.items() if len(told) == next(iter(told.values()))[0]}


def small(file):
    from PIL import Image
    made = io.BytesIO()
    Image.open(file).convert("RGB").resize(SMALL).save(made, "JPEG", quality=60)
    return made.getvalue()


def say(summary, reports):
    for name in ("summary.json", "issues.json"):
        print("\n".join(packed(name, (summary / name).read_bytes())))
    told = json.loads((summary / "summary.json").read_text())
    found = [finding for check in told["checks"] for finding in check["findings"] if finding.get("picture")]
    found.sort(key=lambda one: (bool(one["emulator"]), not one.get("new"), not one["serious"]))
    for one in found[:PICTURES]:
        file = next(iter(reports.glob(f"**/{one['job']}/{one['picture']}")), None)
        if file is None:
            continue
        try:
            print("\n".join(packed(f"{one['job']}/{one['picture']}.jpg", small(file))))
        except OSError as failure:
            print("No picture of", one["picture"], failure)


def say_job(folder):
    """One job's reports and its first pictures: those of findings, and those a check keeps for eyes."""
    for file in sorted(folder.glob("report-*.json")):
        print("\n".join(packed(file.name, file.read_bytes())))
    for file in sorted(folder.glob("[0-9]*/*.json"))[:JOB_PICTURES]:
        print("\n".join(packed(f"{file.parent.name}/{file.name}", file.read_bytes())))
    for file in sorted(folder.glob("[0-9]*/*.png"))[:JOB_PICTURES]:
        try:
            print("\n".join(packed(f"{file.parent.name}/{file.name}.jpg", small(file))))
        except (OSError, ImportError) as failure:
            print("No picture of", file.name, failure)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--say", nargs=2, type=Path, metavar=("SUMMARY", "REPORTS"))
    parser.add_argument("--job", type=Path)
    parser.add_argument("--hear", type=Path)
    parser.add_argument("--to", type=Path)
    chosen = parser.parse_args()
    if chosen.say:
        say(*chosen.say)
        return
    if chosen.job:
        say_job(chosen.job)
        return
    for name, data in heard(chosen.hear.read_text(errors="replace")).items():
        if ".." in name or name.startswith("/"):
            continue
        file = chosen.to / name
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_bytes(data)
        print(name, len(data))


if __name__ == "__main__":
    main()
