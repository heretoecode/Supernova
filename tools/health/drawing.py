#!/usr/bin/env python3
"""Who is to blame for a freeze (#340): the page, drawing without end, or the emulator, stuck inside one drawing.

at_rest() counts the frames a page draws while nobody presses anything; a page at rest should draw next to none.
caught() looks at an app that has stopped answering: whether its two drawing threads still move, how often it asks the
emulator's pretend graphics chip for an answer, and where the drawing thread spends its time.
"""
import json
import re
import time

from remote import APP, alive, ask, shell

FRAMES = re.compile(r"Total frames rendered: (\d+)")
COUNTS = re.compile(r"^(\w+)[: ]+(\d+)$", re.M)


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


def thread(process, name):
    """The number of the app's thread of this name; the screen's own has the process's number."""
    if name == "main":
        return process
    listed = shell(f"ps -T -p {process} -o TID,CMD").splitlines()
    return next((line.split()[0] for line in listed if line.strip().endswith(name)), "")


def moved(before, after):
    """What each count grew by. Pure, for its test."""
    first, last = dict(COUNTS.findall(before)), dict(COUNTS.findall(after))
    return {name: int(last[name]) - int(first[name]) for name in last if name in first}


def counts(process, one):
    """A thread's turns on the processor and the times it asked anything of Android, as Android counts them."""
    where = f"/proc/{process}/task/{one}"
    told = shell(f"run-as {APP} grep -h ctxt_switches {where}/status; run-as {APP} grep -h sysc {where}/io")
    return re.sub(r":\s+", " ", told)


def caught(seconds=6):
    """Twice over, some seconds apart: what moved. Then the drawing thread's own time, by where it was spent."""
    process = (alive() or [""])[0]
    if not process:
        return
    threads = {name: thread(process, name) for name in ("main", "RenderThread")}
    before = {name: counts(process, one) for name, one in threads.items()}
    time.sleep(seconds)
    for name, one in threads.items():
        print(f"  caught: {name} in {seconds} s: {moved(before[name], counts(process, one))}", flush=True)
    kept = "/data/local/tmp/caught.data"
    print(shell(f"simpleperf record --app {APP} -e cpu-clock --call-graph fp --duration {seconds} -o {kept} 2>&1"
                " | tail -3", timeout=90)[:600], flush=True)
    print(shell(f"simpleperf report -i {kept} --sort comm,tid | head -24", timeout=90)[:2500], flush=True)
    print(shell(f"simpleperf report -i {kept} --comms RenderThread --children --sort symbol | head -50",
                timeout=90)[:6000], flush=True)
