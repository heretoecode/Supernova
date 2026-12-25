#!/usr/bin/env python3
"""Hours of use, and hours of nothing (0.161.1, checks 7, 11 and 19).

    soak.py --out health --hours 4        pages, plays, scans, reports and user changes, round after round
    soak.py --out health --idle 60        that many minutes on Home, then as many with a film paused

After each round the app is asked what it still holds: memory after a clean-up, threads, open files, folders. What
grows from the first settled rounds to the last ones is named; standing still, processor, network and drawing are
counted per minute.
"""
import argparse
import json
import re
import time
from pathlib import Path

import remote
import walk as walking
from remote import ask, focus, memory, press, settled, shell

SETTLE = 3
#: What may grow between the first settled rounds and the last ones before it is a finding.
MAY_GROW = {"java_kb": 12_000, "native_kb": 20_000, "tasks": 6, "files": 12, "total_mb": 40, "folders_mb": 30}
#: The diagnostics diary grows with use, by design (R171: four weeks of it), up to the app's own limit: on its own.
DIARY = "files/supernova-diagnostics"
DIARY_MOST_MB = 340


def held():
    """What the app holds, in one flat line and in full."""
    use = remote.job("use", limit=60)
    weight = memory()
    folders = use.get("folders", {})
    diary = folders.get(DIARY, 0)
    flat = {"java_kb": use.get("java_kb", -1), "native_kb": use.get("native_kb", -1), "tasks": use.get("tasks", -1),
            "files": sum(use.get("open", {}).values()), "total_mb": weight.get("total", -1),
            "folders_mb": round((sum(folders.values()) - diary) / 1e6, 1), "diary_mb": round(diary / 1e6, 1),
            "views": weight.get("views", -1),
            "activities": weight.get("activities", -1)}
    return flat, use


def grown(rounds, settle=SETTLE):
    """What grew: the mean of the last three rounds against the first three settled ones. Pure, for its test."""
    if len(rounds) < settle + 6:
        return {}
    first, last = rounds[settle:settle + 3], rounds[-3:]
    more = {}
    for name in MAY_GROW:
        difference = sum(one[name] for one in last) / 3 - sum(one[name] for one in first) / 3
        more[name] = round(difference, 1)
    return more


def names_that_grew(before, after):
    """Which threads and open files there are more of. Pure, for its test."""
    more = []
    for kind in ("threads", "open", "folders"):
        for name, count in after.get(kind, {}).items():
            was = before.get(kind, {}).get(name, 0)
            least = 1_000_000 if kind == "folders" else 1
            if count - was > least:
                more.append(f"{kind}: {name} {was} → {count}")
    return more


def one_round(walk, number, roots):
    """Five minutes or so of an ordinary evening."""
    for place in ("home", "movies", "tv", "custom", "search"):
        if walk.place(place):
            settled()
            walk.wander(walking.NAMES[place], walking.WANDER)
    walk.film()
    walk.show()
    if walk.place("network"):
        settled()
        press("down", "right", "right", "left", "down", "down")
    if walk.place("settings"):
        settled()
        press("down", "right", "right", "right", "down", "down")
    if number % 3 == 0:
        ask("setup", roots=roots)
    if number % 4 == 0:
        remote.job("report", limit=120)
    if number % 5 == 0:
        ask("backup")
    if number % 2 == 0:
        press("home", pause=4)
        remote.open_again()
        time.sleep(2)
    walk.place("home")
    settled()
    time.sleep(6)


def soak(out, hours, roots):
    walk = walking.Walk(out, False)
    rounds, details = [], []
    until = time.time() + hours * 3600
    number = 0
    while time.time() < until:
        number += 1
        began = time.time()
        one_round(walk, number, roots)
        flat, use = held()
        flat["minutes"] = round((time.time() - began) / 60, 1)
        rounds.append(flat)
        details.append(use)
        print("round", number, json.dumps(flat), flush=True)
    more = grown(rounds)
    print("\nGrew from the first settled rounds to the last:", json.dumps(more), flush=True)
    over = {name: difference for name, difference in more.items() if difference > MAY_GROW[name]}
    if rounds and rounds[-1]["diary_mb"] > DIARY_MOST_MB:
        over["diary_mb"] = rounds[-1]["diary_mb"]
    print("Over what may grow:", over or "nothing", flush=True)
    if len(details) > SETTLE + 1:
        for line in names_that_grew(details[SETTLE], details[-1]):
            print("  more", line, flush=True)
    for problem in walk.problems:
        print("PROBLEM", problem["where"], "-", problem["what"], flush=True)
    return {"rounds": rounds, "grew": more, "over": over, "problems": walk.problems, "last": details[-1:]}


def written(events, most=8):
    """What fills the diagnostics diary: its events by the room they take, in KB. Pure, for its test."""
    room, times = {}, {}
    for line in events.splitlines():
        found = re.search(r'"event":\s*"([^"]+)"', line)
        name = found.group(1) if found else "not an event"
        room[name] = room.get(name, 0) + len(line)
        times[name] = times.get(name, 0) + 1
    return [(name, times[name], round(room[name] / 1024)) for name in sorted(room, key=room.get, reverse=True)[:most]]


def drawn():
    found = re.search(r"Total frames rendered: (\d+)", shell("dumpsys gfxinfo " + remote.APP))
    return int(found.group(1)) if found else -1


def sit(where, minutes, step=5):
    """Nothing pressed: what each few minutes cost."""
    print(f"\nSitting on {where} for {minutes} minutes", flush=True)
    rows = []
    _, before = held()
    frames, at = drawn(), time.time()
    for _ in range(max(1, minutes // step)):
        time.sleep(step * 60)
        flat, now = held()
        frames_now, passed = drawn(), (time.time() - at) / 60
        row = {"cpu_s_a_minute": round((now.get("cpu_ms", 0) - before.get("cpu_ms", 0)) / 1000 / passed, 2),
               "kb_in": (now.get("received", 0) - before.get("received", 0)) // 1024,
               "kb_out": (now.get("sent", 0) - before.get("sent", 0)) // 1024,
               "frames_a_minute": round((frames_now - frames) / passed), **flat}
        rows.append(row)
        print(json.dumps(row), flush=True)
        before, frames, at = now, frames_now, time.time()
    return rows


def idle(out, minutes):
    walk = walking.Walk(out, False)
    walk.place("home")
    press("down", pause=2)
    result = {"home": sit("Home", minutes)}
    ask("open", words="Lighthouse")
    time.sleep(4)
    if focus() == walking.PLAY:
        press("ok", pause=15)
        press("play", pause=2)
        print("paused:", remote.playing(), flush=True)
        result["paused"] = sit("a paused film", minutes)
        print("still paused:", remote.playing(), remote.front(), flush=True)
    else:
        print("PROBLEM Play was not reached:", focus(), flush=True)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--roots", default="file:///storage/emulated/0/Movies/Supernova")
    parser.add_argument("--hours", type=float, default=0)
    parser.add_argument("--idle", type=int, default=0)
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    remote.open_app()
    time.sleep(8)
    result = {}
    if arguments.hours:
        result["soak"] = soak(arguments.out, arguments.hours, arguments.roots)
    if arguments.idle:
        result["idle"] = idle(arguments.out, arguments.idle)
    diary = walking.diary(arguments.out / "report.zip")
    for name, times, kb in written(diary):
        print(f"diary: {name} ×{times}, {kb} KB", flush=True)
    result["failures"] = walking.failures(diary)
    for failure in result["failures"]:
        print("FAILED", failure)
    (arguments.out / "soak.json").write_text(json.dumps(result, indent=1) + "\n")


if __name__ == "__main__":
    main()
