#!/usr/bin/env python3
"""0.161 over 0.160 (0.161.1, check 9): the last build used for a while, then the new one installed on top.

    upgrade.py --out health --new new.apk     with the old one already installed and allowed what it needs
"""
import argparse
import json
import time
from pathlib import Path

import remote
import walk as walking
from remote import adb, ask, press, settled, shell

ROOTS = "file:///storage/emulated/0/Movies/Supernova"


def settings():
    """The app's settings by name, read from the debug build's own folder."""
    folder = f"run-as {remote.APP} ls shared_prefs"
    return {name: len(remote.adb("exec-out", f"run-as {remote.APP} cat 'shared_prefs/{name}'", raw=True))
            for name in shell(folder).splitlines()}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--new", required=True)
    parser.add_argument("--videos", type=int, default=75)
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    print("old:", shell(f"dumpsys package {remote.APP} | grep -m1 versionName"), flush=True)
    remote.open_app()
    time.sleep(8)
    ask("setup", roots=ROOTS)
    before = {"library": walking.wait_for_library(arguments.videos)}
    walk = walking.Walk(arguments.out, False)
    # An evening with the old version: films begun, a page made, settings opened
    walk.film()
    walk.show()
    walk.place("settings")
    settled()
    press("down", "right", "down", "ok", "back", pause=0.6)
    walk.place("home")
    time.sleep(3)
    before["words"] = remote.words() if ask("words") else []
    before["settings"] = settings()
    remote.screenshot(arguments.out / "pictures" / "home-before.png")
    shell("input keyevent KEYCODE_HOME")
    time.sleep(3)
    print(adb("install", "-r", "-g", arguments.new, timeout=300), flush=True)
    print("new:", shell(f"dumpsys package {remote.APP} | grep -m1 versionName"), flush=True)
    adb("logcat", "-c")
    after = {"start_ms": remote.open_app()}
    time.sleep(12)
    after["library"] = ask("library")
    after["words"], after["waiting"] = remote.words()
    after["settings"] = settings()
    after["databases"] = remote.job("check", limit=120)
    remote.screenshot(arguments.out / "pictures" / "home-after.png")
    if after["library"].get("videos") != before["library"].get("videos"):
        walk.problem("Upgrade", f"the library was {before['library']} and is {after['library']}")
    lost = sorted(set(before["settings"]) - set(after["settings"]))
    if lost:
        walk.problem("Upgrade", "settings files gone: " + ", ".join(lost))
    walk.started = remote.alive()
    walk.go()
    log = adb("logcat", "-d", "-v", "threadtime", timeout=120)
    crashed = [line for line in log.splitlines() if "FATAL EXCEPTION" in line or "ANR in" in line]
    report = {"before": before, "after": after, "problems": walk.problems, "crashed": crashed,
              "failures": walking.failures(walking.diary(arguments.out / "report.zip"))}
    (arguments.out / "upgrade.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
    print(json.dumps({"before": before, "after": after}, indent=1, ensure_ascii=False), flush=True)
    for problem in walk.problems:
        print("PROBLEM", problem["where"], "-", problem["what"], flush=True)
    for line in crashed + report["failures"]:
        print("FAILED", line, flush=True)


if __name__ == "__main__":
    main()
