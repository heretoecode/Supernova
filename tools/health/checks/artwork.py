"""Check 61: grey boxes while scrolling.

The robot goes down every library page and along the rows of Home, first at the owner's pace, then as fast as a held
button, and once more over the same ground. The app watches its own cards: how long each stood on the screen without
its picture, and how many were grey at the same time. Over the limit it is a finding, with the page and its slowest
cards. The emulator draws with the processor alone, so its limits are wider than the Shield's would be; the Shield's
own figures are in the diagnostics report.
"""
import places
import remote
from remote import ask, press, settled

#: (what a card may wait in ms, how many may be grey at once), at each pace. "again" has the pictures in memory.
LIMITS = {"at the owner's pace": (700, 4), "held down": (1800, 12), "again": (400, 3)}
#: One slow card in a hundred is the emulator catching its breath.
MOST = 0.01
ROWS = 14


def steady(key):
    for _ in range(ROWS):
        press(key, pause=0.55)


def quick(key):
    for _ in range(6):
        remote.hold(key, pause=0.05)
    for _ in range(20):
        press(key, pause=0.02)


def judged(seen, limits):
    """(what is wrong, the slowest cards). Cards with no picture of their own stay grey for good and are told apart."""
    waits = sorted(seen.get("waits", []), key=lambda one: -one["ms"])
    longest, at_once = limits
    slow = [one for one in waits if one["ms"] > longest]
    wrong = []
    if len(slow) > MOST * max(1, seen.get("cards", 0)):
        wrong.append(f"{len(slow)} of {seen['cards']} cards stood grey for more than {longest} ms, the slowest for "
                     f"{slow[0]['ms']} ms")
    if seen.get("most_at_once", 0) - len(seen.get("still_grey", [])) > at_once:
        wrong.append(f"{seen['most_at_once']} cards were grey at the same time, over {at_once}")
    return wrong, waits[:8]


def told(bench, name, pace):
    settled()
    seen = remote.from_app("carded", "health-cards.json")
    if not seen.get("cards"):
        bench.skip(f"{name}, {pace}", "no cards were on the screen")
        return
    bench.did(f"{name}, {pace}: {seen['cards']} cards")
    waits = sorted(one["ms"] for one in seen["waits"])
    bench.measured.setdefault(name, {})[pace] = {
        "cards": seen["cards"], "ever grey": len(waits), "middle ms": waits[len(waits) // 2] if waits else 0,
        "slowest ms": waits[-1] if waits else 0, "at once": seen["most_at_once"],
        "never came": len(seen["still_grey"])}
    wrong, slowest = judged(seen, LIMITS[pace])
    busy = seen.get("longest_between_looks_ms", 0)
    for what in wrong:
        own = f"its screen stood still for {busy} ms, drawn without a graphics chip" if busy > LIMITS[pace][0] else ""
        bench.find(name, f"{pace}: {what}", area="library", key=f"grey|{pace}|{name}", emulator=own,
                   evidence={"slowest": slowest, "figures": bench.measured[name][pace]})
    for one in seen["still_grey"]:
        bench.find(name, f"“{one['card'][:50]}” still has no picture after {one['ms'] / 1000:.0f} s", area="library",
                   key="never|" + name, evidence={"cards": seen["still_grey"][:12]})


def run(bench):
    listed = [("Home", ("down", "up")), ("Movies", ("down", "up")), ("TV Shows", ("down", "up")),
              ("Your own page", ("down", "up")), ("Home › a row", ("right", "left"))]
    for name, (on, back) in listed:
        place = next(one for one in places.all_places() if one.name == name)
        # Started afresh for each page: pictures seen on the page before would already be in memory
        bench.restart()
        ask("cards")
        if not place.go(bench):
            bench.skip(name, "it could not be opened")
            continue
        steady(on)
        told(bench, name, "at the owner's pace")
        ask("cards")
        quick(on)
        told(bench, name, "held down")
        quick(back)
        settled()
        ask("cards")
        steady(on)
        told(bench, name, "again")
        bench.alive(name + ", scrolled")
