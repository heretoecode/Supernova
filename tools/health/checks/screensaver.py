"""Check 69: Supernova's own screensaver, for hours.

It runs for two hours over Home, as it would on any evening. Its memory must stay flat, its pictures must go on changing
(a still one burns into the screen, which is what a screensaver is for), nothing may stand in one place all the time,
and a key must bring back what was there. Then it is started and ended thirty times quickly.
"""
import time

import cinema
import page as pages
import remote
from checks import marathon, panels
from remote import press, shell

MINUTES = 105
MORE = 30


def start():
    shell("am start -n com.android.systemui/.Somnambulator")
    time.sleep(6)
    return panels.wakefulness() == "Dreaming"


def small(picture):
    """The screen in 48 by 27 greys, to compare two of them."""
    return list(picture.convert("L").resize((48, 27)).tobytes()) if picture else []


def still(pictures, slack=6, least=40):
    """Spots that were lit and the same in every picture: what would burn in. Pure. pictures: lists of greys."""
    told = [one for one in pictures if one]
    if len(told) < 5:
        return 0
    return sum(1 for spot in zip(*told) if min(spot) >= least and max(spot) - min(spot) <= slack)


def run(bench):
    bench.home()
    press("down", pause=1)
    before = pages.look()
    shell(f"settings put secure screensaver_enabled 1; settings put secure screensaver_components {panels.DREAM}")
    shell("svc power stayon true")
    if not start():
        bench.skip("the screensaver", f"Android wouldn't start it: {panels.wakefulness()}")
        return
    samples, pictures, began = [], [], time.time()
    for minute in range(MINUTES):
        time.sleep(60)
        if panels.wakefulness() != "Dreaming":
            if minute < MINUTES - 1:
                bench.find("The screensaver", f"it ended by itself after {minute} minutes", area="settings",
                           key="saver ended")
                if not bench.alive("The screensaver"):
                    return
                start()
            continue
        if minute % 3 == 0:
            samples.append((round(time.time() - began), marathon.held()))
            pictures.append(small(cinema.seen()))
        bench.did(f"minute {minute + 1}")
    more = marathon.grew(samples)
    bench.measured["MB"] = [mb for _, mb in samples]
    bench.measured["MB more at the end"] = more
    if more > MORE:
        bench.find("The screensaver", f"it holds {more} MB more after {MINUTES} minutes", area="settings",
                   evidence={"seconds and MB": samples})
    kinds = len({tuple(one) for one in pictures if one})
    bench.measured["different pictures"] = kinds
    if len(pictures) > 5 and kinds < 3:
        bench.find("The screensaver", f"only {kinds} different pictures in {MINUTES} minutes", area="settings")
    burning = still(pictures)
    bench.measured["spots lit all the time, of 1296"] = burning
    if burning > 3:
        bench.find("The screensaver", f"{burning} of 1296 parts of the screen show the same, lit, all the time",
                   area="settings")
    press("right", pause=3)
    press("wake", pause=1)
    after = pages.look()
    bench.did("a key ends it")
    if remote.front()[0] != remote.APP:
        bench.find("The screensaver", "afterwards the app isn't in front", area="settings")
    elif before.focus and (after.focus is None or after.focus.tag != before.focus.tag):
        bench.find("The screensaver", f"the remote was on {before.focus.name()}, and is on "
                   f"{after.focus.name() if after.focus else 'nothing'}", area="finding the way")
    for number in range(30):
        start()
        press("right", pause=1)
        bench.did(f"started and ended, time {number + 1}")
    bench.alive("The screensaver, started and ended thirty times")
    end = marathon.held()
    if samples and end > samples[0][1] + MORE * 2:
        bench.find("The screensaver", f"thirty starts left {end - samples[0][1]:.0f} MB behind", area="settings")


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    return [mock.patch.object(panels, "wakefulness", lambda: "Dreaming"),
            mock.patch.object(here, "start", lambda: True)]
