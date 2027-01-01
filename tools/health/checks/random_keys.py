"""Check 50: long random sessions.

The remote is pressed by chance, thousands of times, for hours, each session with a number that decides every press. A
crash or a freeze comes with that number and the command that presses the very same keys again. The app's memory is read
after each session: pressed about for hours, it must not keep growing.
"""
import os
import time

import monkey

#: Seconds of this part, presses in a session, and the pause between two presses in ms.
LONG = int(os.environ.get("SUPERNOVA_RANDOM_S", 125 * 60))
PRESSES = 2500
BETWEEN = (120, 60, 250)
MORE = 90


def run(bench):
    began, number, held = time.time(), 0, []
    part = bench.shard[0]
    while time.time() - began < LONG:
        seed = bench.seed * 1000 + part * 100 + number
        between = BETWEEN[number % len(BETWEEN)]
        number += 1
        told = monkey.run(seed, PRESSES, between, bench.folder)
        bench.did(f"session {seed}: {PRESSES} presses, {between} ms apart")
        again = f"python3 tools/health/monkey.py --out again --seeds {seed} --presses {PRESSES} --between {between}"
        for fault in told["faults"]:
            bench.find(f"Random session {seed}", f"{fault['kind']}: {fault['what'][:200]} {fault['frame']}",
                       area="crash",
                       serious=True, key="random|" + (fault["frame"] or fault["what"][:80]),
                       evidence={"the same presses again": again, "log": fault["log"],
                                 "where it stood": told.get("standing", [])[:1]})
        if not told["pages"]:
            bench.find(f"Random session {seed}", "no press reached the app", area="finding the way")
        memory = told["memory"]
        held.append(memory.get("java", 0) + memory.get("native", 0))
    bench.measured[f"part {part}: MB after each session"] = held
    bench.measured[f"part {part}: presses"] = number * PRESSES
    # Each session starts the app anew, so what grows here is what one session leaves, not a leak over hours
    if held and max(held) > min(held) + MORE and max(held) > 500:
        bench.find("Random sessions", f"one left the app holding {max(held)} MB, another only {min(held)}",
                   area="diagnostics",
                   key="random|memory")
    bench.restart()


def rehearsal(folder):
    from unittest import mock

    def answer(seed, presses, between, out):
        return {"faults": [], "pages": {"MainActivityLeanback": 9}, "memory": {"java": 60, "native": 90}}
    import sys
    return [mock.patch.object(monkey, "run", answer), mock.patch.object(sys.modules[__name__], "LONG", 0.05)]
