#!/usr/bin/env python3
"""What the app was doing when it crashed or hung: its own report's words, then Android's.

    python3 tools/health/stopped.py health
"""
import re
import subprocess
import sys
import zipfile
from pathlib import Path

LINES = 60


def crashes(summary):
    """The report's crash section, to its next heading."""
    lines = summary.splitlines()
    first = [at for at, line in enumerate(lines) if line.startswith("Crashes (newest first)")]
    return lines[first[0]:first[0] + 2 * LINES] if first else []


def screens(dropbox, process="app.supernova.player"):
    """For every hang and crash Android kept: its heading and what the app's screen thread was doing."""
    told = []
    for entry in re.split(r"(?m)^={10,}\s*$", dropbox):
        if process not in entry:
            continue
        lines = entry.strip().splitlines()
        told.append(lines[0:14])
        main = [at for at, line in enumerate(lines) if line.startswith('"main"')]
        for at in main[:1]:
            end = next((to for to in range(at, len(lines)) if not lines[to].strip()), len(lines))
            told.append(lines[at:min(end, at + LINES)])
    return told


def main(folder):
    if (folder / "report.zip").exists():
        with zipfile.ZipFile(folder / "report.zip") as packed:
            print("\n".join(crashes(packed.read("summary.txt").decode())))
    for kind in ("data_app_anr", "data_app_crash", "data_app_native_crash"):
        kept = subprocess.run(["adb", "shell", "dumpsys", "dropbox", "--print", kind], capture_output=True,
                              text=True, errors="replace", timeout=120).stdout
        (folder / (kind + ".txt")).write_text(kept)
        print("==", kind)
        for block in screens(kept):
            print("\n".join(line[:200] for line in block), "\n")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
