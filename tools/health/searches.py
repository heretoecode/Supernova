#!/usr/bin/env python3
"""Search with a very big library, again and again (#340): how long the app doesn't answer, and what it was doing then.

    python3 tools/health/searches.py --out health --rounds 8

Every round starts the app afresh, so its first search prepares the whole library, as after a night's scan. With
--walked the app is never closed: each round plays a film and goes through Files first, as the big walk does, and
--weigh asks Android for the app's memory straight after the last key, as that walk does too. Android's own record of a
hang names every thread; the machine's list of busy threads is taken while the app is quiet.
"""
import argparse
import json
import re
import subprocess
import time
from pathlib import Path

import remote
import stopped
import walk as walking
from remote import press, shell

QUIET_S = 6
LETTERS = ["ok", "left", "ok", "down", "ok"]
TOLD = re.compile(r" GC |WaitForGc|Clamp target|Alloc|OutOfMemory|Choreographer|ANR in|OpenGLRenderer|HWUI|Davey", re.I)


def answers(limit=QUIET_S):
    """Seconds the app took to answer, or None when it didn't within the limit."""
    began = time.time()
    try:
        reply = shell(f"am broadcast --receiver-foreground -n {remote.PROBE} --es ask state", timeout=limit)
    except subprocess.TimeoutExpired:
        return None
    return round(time.time() - began, 1) if remote.answered(reply) else None


def busiest(process):
    """The app's threads by what they use of the machine, while it is quiet."""
    lines = shell(f"top -H -b -n 1 -m 14 -p {process}", timeout=30).splitlines()
    return [line[:120] for line in lines if re.match(r"\s*\d+ ", line)][:14]


def at_rest(process):
    """What each of the app's threads waits for in Android itself; a debug build may ask that of its own."""
    asked = "for t in /proc/%s/task/*; do echo $(cat $t/comm) $(cut -d' ' -f3 $t/stat) $(cat $t/wchan); done" % process
    lines = shell(f"run-as {remote.APP} sh -c \"{asked.replace('$', chr(92) + '$')}\"", timeout=30).splitlines()
    return [line[:90] for line in lines if re.search(r"player|Render|hwui|Heap|GPU|Binder|Supernova|pool", line)][:45]


def watched(number, seconds):
    """Asks after the app for a while: its slowest answer, and how often there was none."""
    slowest, quiet = 0, 0
    until = time.time() + seconds
    while time.time() < until:
        took = answers()
        if took is None:
            quiet += 1
            print(f"  round {number}: no answer in {QUIET_S} s at {shell('date +%T')}, {remote.alive()}", flush=True)
            if remote.alive() and quiet < 5:
                process = remote.alive()[0]
                print("    " + "\n    ".join(busiest(process) + at_rest(process)), flush=True)
            # A press that isn't taken makes Android write every thread down
            press("right")
        else:
            slowest = max(slowest, took)
            time.sleep(1)
    return slowest, quiet


def told(began):
    log = [line for line in remote.adb("logcat", "-d", "-v", "time", timeout=120).splitlines()
           if TOLD.search(line) and (not began or began[0] in line or "ANR" in line)]
    print("    " + "\n    ".join(line[:220] for line in log[:12] + log[12:][-28:]), flush=True)


def walked(number, walk, weigh):
    """One round of the big walk's own way to Search."""
    walk.evening(1)
    walk.tabbed("network")
    began = remote.alive()
    shell("logcat -c")
    if not walk.place("search"):
        print(f"  round {number}: Search was not reached", flush=True)
    remote.settled()
    walk.wander("Search", LETTERS + ["right"] * 6)
    weighed = remote.memory() if weigh else {}
    slowest, quiet = watched(number, 30)
    came = {"round": number, "weighed": weighed, "slowest_s": slowest, "quiet": quiet,
            "ended": remote.alive() != began}
    print(json.dumps(came), flush=True)
    if quiet:
        told(began)
    if came["ended"]:
        remote.open_again()
        time.sleep(15)
    walk.started = remote.alive()
    return came


def one(number, wander):
    remote.open_app()
    time.sleep(12)
    if wander:
        for _ in range(4):
            press("up", pause=0.6)
        for key in ("right", "right", "right", "left", "left", "left"):
            press(key, pause=2.5)
        press("down", "right", "down", pause=1)
    began = remote.alive()
    shell("logcat -c")
    shell(f"am start -n {remote.APP}/com.archos.mediacenter.video.leanback.search.VideoSearchActivity")
    time.sleep(3)
    press(*LETTERS, pause=1.2)
    slowest, quiet = watched(number, 45)
    came = {"round": number, "wander": wander, "slowest_s": slowest, "quiet": quiet, "ended": remote.alive() != began,
            "memory": remote.memory()}
    print(json.dumps(came), flush=True)
    told(began)
    return came


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--rounds", type=int, default=8)
    parser.add_argument("--walked", action="store_true", help="Play and go through Files before each search")
    parser.add_argument("--weigh", action="store_true", help="Ask for the memory straight after the last key")
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    remote.from_outside = True
    numbers = range(1, arguments.rounds + 1)
    if arguments.walked:
        remote.open_app()
        time.sleep(20)
        walk = walking.Walk(arguments.out, False)
        rounds = [walked(number, walk, arguments.weigh) for number in numbers]
    else:
        rounds = [one(number, number % 2 == 0) for number in numbers]
    (arguments.out / "searches.json").write_text(json.dumps(rounds, indent=1) + "\n")
    print("quiet in", sum(1 for came in rounds if came["quiet"]), "of", len(rounds), "rounds; ended in",
          sum(1 for came in rounds if came["ended"]), flush=True)
    kept = subprocess.run(["adb", "shell", "dumpsys", "dropbox", "--print", "data_app_anr"], capture_output=True,
                          text=True, errors="replace", timeout=120).stdout
    for block in stopped.screens(kept)[:60]:
        print("\n".join(line[:200] for line in block), "\n")


if __name__ == "__main__":
    main()
