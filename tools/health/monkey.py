#!/usr/bin/env python3
"""The random-button stress test (0.160.3 item 2): Android's monkey with the remote's keys only.

Each run is a script made from a seed, so the presses that led to a crash or freeze can be replayed exactly:
monkey.py --seeds 7 --presses 3000. Crashes and freezes are read from the monkey's own words and from logcat.
"""
import argparse
import json
import random
import re
import tempfile
import threading
import time
from pathlib import Path

import remote
from remote import adb, memory, shell

# How often each key is pressed: mostly moving about, often OK and Back, now and then Menu and Play.
WEIGHTS = {"down": 24, "right": 24, "left": 14, "up": 12, "ok": 14, "back": 8, "menu": 1, "play": 3}


def script(seed, presses, between_ms):
    """The monkey's own script format, one key press a line with a pause after it."""
    chance = random.Random(seed)
    names = list(WEIGHTS)
    lines = ["type= raw events", f"count= {presses * 2}", "speed= 1.0", "start data >>",
             f"LaunchActivity({remote.APP},{remote.MAIN.split('/')[1]})", "UserWait(8000)"]
    for name in chance.choices(names, [WEIGHTS[name] for name in names], k=presses):
        lines += [f"DispatchPress(KEYCODE_{remote.KEYS[name]})",
                  f"UserWait({chance.choice([between_ms // 3, between_ms, between_ms * 3])})"]
    return "\n".join(lines) + "\n"


def faults(log):
    """Each crash or freeze in logcat: what, and the app's first frame. Pure, for its test."""
    found = []
    for block in re.split(r"(?=FATAL EXCEPTION|ANR in )", log)[1:]:
        lines = [re.sub(r"^.*?AndroidRuntime: |^.*?ActivityManager: ", "", line) for line in block.splitlines()[:60]]
        freeze = lines[0].startswith("ANR in")
        if remote.APP not in " ".join(lines[:4]):
            continue
        what = lines[0] if freeze else next((line for line in lines[1:] if "Exception" in line or "Error" in line),
                                            lines[0])
        reason = next((line for line in lines if line.startswith("Reason:")), "") if freeze else ""
        frame = next((line.strip() for line in lines if re.search(r"at (com\.archos|app\.supernova)", line)), "")
        if freeze and found and found[-1]["kind"] == "freeze" and not frame:
            continue  # Android writes one freeze down up to three times, in a row
        found.append({"kind": "freeze" if freeze else "crash", "what": (what + " " + reason).strip(), "frame": frame,
                      "log": "\n".join(lines[:40])})
    return found


def standing(record):
    """
    Where the app stood in each freeze: how busy the machine was, and the stacks of the main thread and of the thread
    that draws (the main one often waits for it), from Android's own record of it (dropbox). Pure, for its test.
    """
    found = []
    for block in re.split(r"(?m)^={10,}$", record):
        if "Cmd line: " + remote.APP not in block and "Process: " + remote.APP not in block:
            continue
        load = re.search(r"Load: [^\n]*", block)
        found.append({"load": load.group(0) if load else "", "main": stack(block, "main"),
                      "drawing": stack(block, "RenderThread")})
    return found


def stack(block, thread):
    """One thread's lines in Android's record, the first 45."""
    held = re.search(r'"' + thread + r'" (?:prio=|daemon prio=|sysTid=).*?(?=\n\n|\Z)', block, re.S)
    lines = held.group(0).splitlines() if held else [f"The {thread} thread is not in the record"]
    return [line.strip() for line in lines[:45]]


def before_it(log, seconds=12):
    """What Android and the app wrote in the seconds before the first freeze. Pure, for its test."""
    lines = log.splitlines()
    at = next((i for i, line in enumerate(lines) if "ANR in " + remote.APP in line), None)
    if at is None:
        return []

    def clock(line):
        found = re.match(r"\d\d-\d\d (\d\d):(\d\d):(\d\d)", line)
        return int(found[1]) * 3600 + int(found[2]) * 60 + int(found[3]) if found else None

    end = clock(lines[at])
    told = re.compile(r"ActivityTaskManager|WindowManager|ActivityManager|InputDispatcher|Choreographer|supernova", re.I)
    close = [line for line in lines[:at] if told.search(line) and clock(line) is not None
             and 0 <= end - clock(line) <= seconds]
    return close[-60:]


def watch(stop, seen):
    """
    What is in front, every second or two: proof that the presses reached the app, and which pages they opened. Back on
    Home leaves the app, as it should: it is opened again, or the rest would only press buttons at the launcher.
    """
    while not stop.wait(1):
        front = shell("dumpsys activity activities | grep -m1 topResumedActivity")
        found = re.search(r" (\S+)/\S*?\.(\w+) ", front)
        page = found.group(2) if found and found.group(1) == remote.APP else "outside"
        seen[page] = seen.get(page, 0) + 1
        if page == "outside":
            shell("am start -n " + remote.MAIN)


def run(seed, presses, between_ms, out):
    with tempfile.NamedTemporaryFile("w", suffix=".txt") as keys:
        keys.write(script(seed, presses, between_ms))
        keys.flush()
        adb("push", keys.name, "/data/local/tmp/keys.txt")
    shell("am force-stop " + remote.APP)
    adb("logcat", "-c")
    shell("logcat -G 16M")
    earlier = len(standing(shell("dumpsys dropbox --print data_app_anr", timeout=120)))
    before = time.time()
    stop, seen = threading.Event(), {}
    watcher = threading.Thread(target=watch, args=(stop, seen))
    watcher.start()
    words = shell("monkey -p " + remote.APP + " --ignore-crashes --ignore-timeouts --ignore-security-exceptions "
                  "-v -f /data/local/tmp/keys.txt 1", timeout=presses * between_ms // 250 + 600)
    stop.set()
    watcher.join()
    remote.still_there()
    log = adb("logcat", "-d", "-v", "threadtime", timeout=120)
    (out / f"monkey-{seed}.txt").write_text(words)
    (out / f"logcat-{seed}.txt").write_text(log)
    result = {"seed": seed, "presses": presses, "seconds": round(time.time() - before), "faults": faults(log),
              "pages": seen, "memory": memory(), "alive": bool(remote.alive())}
    if any(fault["kind"] == "freeze" for fault in result["faults"]):
        result["standing"] = standing(shell("dumpsys dropbox --print data_app_anr", timeout=120))[earlier:]
        result["before"] = before_it(log)
    print(json.dumps({**result, "faults": [fault["what"] for fault in result["faults"]]}), flush=True)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--seeds", type=int, nargs="+", default=[1, 2, 3])
    parser.add_argument("--presses", type=int, default=2000)
    parser.add_argument("--between", type=int, default=120, help="The usual pause between presses, in ms")
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    runs = [run(seed, arguments.presses, arguments.between, arguments.out) for seed in arguments.seeds]
    (arguments.out / "monkey.json").write_text(json.dumps(runs, indent=1) + "\n")


if __name__ == "__main__":
    main()
