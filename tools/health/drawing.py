#!/usr/bin/env python3
"""Who is to blame for a freeze (#340): the page, drawing without end, or the emulator, stuck inside one drawing.

at_rest() counts the frames a page draws while nobody presses anything; a page at rest should draw next to none.
caught() looks at an app that has stopped answering: what waits in the screen's own queue, whether pages are still
drawn, and where the drawing thread spends its time.
"""
import json
import re
import time

from remote import APP, alive, ask, shell

FRAMES = re.compile(r"Total frames rendered: (\d+)")


def frames(told):
    """How many frames Android says the app has drawn; None when it could not say. Pure, for its test."""
    found = FRAMES.search(told)
    return int(found.group(1)) if found else None


def counted():
    return frames(shell(f"dumpsys gfxinfo {APP} | grep -m1 'Total frames'", timeout=30))


def at_rest(seconds=5):
    """Frames drawn in this many seconds with nobody at the remote. The app then says which window drew, and what."""
    ask("drawn")
    before = counted()
    time.sleep(seconds)
    after = counted()
    print("  drawn:", json.dumps(ask("drawn")), flush=True)
    return None if before is None or after is None else after - before


def queue(lines=60):
    """What the app's own watch wrote down (QueueWatch): how long nothing was answered, and what waited."""
    return shell(f"run-as {APP} tail -{lines} files/health-queue.txt", timeout=60)


def silences(diary, most=5000):
    """How long, in ms, the screen's thread answered nothing: each time longer than Android allows a press to wait."""
    lasted = [int(ms) for ms in re.findall(r"answered again after (\d+) ms", diary)]
    lines = diary.strip().splitlines()
    last = re.search(r"no answer for (\d+) ms", lines[-1]) if lines else None
    if last:
        lasted.append(int(last.group(1)))
    return [ms for ms in lasted if ms > most]


def caught(seconds=6):
    """Its queue, whether pages are still drawn, and where the drawing thread spends its time."""
    process = (alive() or [""])[0]
    if not process:
        return
    print(f"  caught, process {process}:\n" + queue(), flush=True)
    kept = "/data/local/tmp/caught.data"
    print(shell(f"simpleperf record --app {APP} -e cpu-clock --call-graph fp --duration {seconds} -o {kept} 2>&1"
                " | tail -3", timeout=90)[:600], flush=True)
    print("  afterwards:\n" + queue(20), flush=True)
    print(shell(f"simpleperf report -i {kept} --sort comm,tid | head -24", timeout=90)[:2500], flush=True)
    print(shell(f"simpleperf report -i {kept} --comms RenderThread --children --sort symbol | head -50",
                timeout=90)[:6000], flush=True)
