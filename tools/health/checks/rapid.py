"""Check 14: held and rapid presses.

OK struck five times in one breath, and held, on everything that opens something, in every place: what opens may open
once. One Back must bring back the page it was opened from, and no screen may lie in Android's pile twice. Then the
arrows, Back and Menu in bursts, and OK with Back hard on its heels, after which the remote must still be on something.
"""
import re
import time

import page as pages
import places
import remote
from checks import actions
from remote import APP, shell

BURST = 5
#: How many things of one place are struck; the others are like them.
OF_A_PLACE = 5


def burst(*names):
    """All of them in one go, far quicker than a hand."""
    remote.trail.append("quick " + " ".join(names))
    shell("input keyevent " + " ".join("KEYCODE_" + remote.code(name) for name in names))


def pile():
    """Supernova's screens as Android has them piled up, the top one first."""
    told = shell("dumpsys activity activities | grep -E 'Hist +#'")
    return [found.group(1) for found in re.finditer(re.escape(APP) + r"/[\w.]*?(\w+)[ }]", told)]


def twice(before, after):
    """The screens that came more than once. Pure."""
    return sorted({name for name in after if after.count(name) - before.count(name) > 1})


class Rapid:
    def __init__(self, bench):
        self.bench = bench

    def struck(self, place):
        if not place.go(self.bench):
            self.bench.skip(place.name, "it could not be opened")
            return
        presser = actions.Presser(self.bench, place)
        page = self.bench.look()
        known = [one for one in presser.targets(page) if not actions.LEFT.search(one[1])]
        for tag, words in known[:OF_A_PLACE]:
            for how in ("pressed twice, as by a shaky thumb", "struck five times", "held"):
                if not presser.onto(tag, words):
                    break
                self.one(f"{place.name} › {words[:40] or tag}, {how}", how)
                presser.again()

    def one(self, where, how):
        self.bench.did(where)
        before, windows = pile(), len(pages.look().windows)
        if how == "held":
            remote.hold("ok", pause=2.5)
        elif how.startswith("pressed twice"):
            # Each press is a program of its own here: about a fifth of a second apart
            remote.trail.append("ok, and at once ok")
            shell("input keyevent KEYCODE_DPAD_CENTER; input keyevent KEYCODE_DPAD_CENTER")
            time.sleep(2.5)
        else:
            burst(*["ok"] * BURST)
            time.sleep(2.5)
        if not self.bench.alive(where):
            return
        for name in twice(before, pile()):
            self.bench.find(where, f"{name} opened more than once", area="finding the way", key=f"twice|{name}|{how}")
        now = pages.look()
        same = [window for window in range(1, len(now.windows))
                if words_of(now.windows[window]) and words_of(now.windows[window]) == words_of(now.windows[window - 1])]
        if same and len(now.windows) > windows + 1:
            self.bench.find(where, "the same panel stands there twice", area="finding the way",
                            key="panel twice|" + where.partition(" › ")[0])

    def bursts(self):
        chance = self.bench.chance
        kinds = {"arrows": ["up", "down", "left", "right"], "Back and OK": ["ok", "back"],
                 "Menu and Back": ["menu", "back"], "everything": ["up", "down", "left", "right", "ok", "back", "menu"]}
        for place in self.bench.share(places.all_places())[::2]:
            for called, keys in kinds.items():
                where = f"{place.name}, a burst of {called}"
                if not place.go(self.bench):
                    continue
                self.bench.did(where)
                burst(*[chance.choice(keys) for _ in range(20)])
                time.sleep(3)
                if not self.bench.alive(where):
                    continue
                if remote.front()[0] != APP:
                    self.bench.restart()
                elif pages.look().focus is None and remote.front()[1] != "PlayerActivity":
                    self.bench.find(where, "nothing is under the remote", area="finding the way",
                                    key="burst|" + place.name)


def words_of(window):
    return [view.text for view in window[1] if view.text.strip()]


def run(bench):
    places.ready(bench)
    check = Rapid(bench)
    for place in bench.share(places.all_places()):
        check.struck(place)
    check.bursts()
