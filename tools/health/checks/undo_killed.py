"""Check 71: the app killed while an Undo notice shows.

Something is removed, excluded, cleared or marked; the notice with Undo stands there; and the app is killed on the spot.
When it starts again the action must be wholly done or wholly not done: the library, the settings and the page agree,
the databases are sound, and no film file has gone. Also with Undo pressed and the app killed in the same breath.
"""
import re
import time

import page as pages
import places
import remote
from checks import undo
from remote import press, shell

FILMS = "/sdcard/Movies/Supernova"
SHEETS = ("HOME", "LIBRARY", "DETAILS", "SEARCH", "FILES")
MOST = 14
#: Made anew by the app as it starts, and nobody's choice.
ITS_OWN = {"supernova_home_screen_secret", "preview_home_rows41"}
#: The moment something was put away: two goes at it differ, and only whether there is one counts.
MOMENTS = re.compile(r"^preview_cw_dismiss:|_at$|_ms$")


def files():
    """How many films lie in the folder: this check may never change that."""
    told = shell(f"find {FILMS} -name '*.mkv' | wc -l").strip()
    return int(told) if told.isdigit() else -1


def apart(old, new):
    """Where two values of a setting begin to differ. Pure."""
    old, new = str(old), str(new)
    at = next((number for number, (one, two) in enumerate(zip(old, new)) if one != two), min(len(old), len(new)))
    at = max(0, at - 20)
    return f"“{old[at:at + 90]}” became “{new[at:at + 90]}”"


def halves(before, done, after):
    """
    What of the state after the kill is neither as before the action nor as after it. Pure. Each is the state() of
    check 9; the words of the page are left out, for a page may be opened elsewhere.
    """
    wrong = []
    sides = {}
    for what in ("library", "matched"):
        if before[what] == done[what]:
            if after[what] != before[what]:
                wrong.append(f"{after[what]} titles ({what}) instead of {before[what]}")
        elif after[what] == before[what]:
            sides.setdefault("not done", []).append(what)
        elif after[what] == done[what]:
            sides.setdefault("done", []).append(what)
        else:
            wrong.append(f"{after[what]} titles ({what}), neither {before[what]} nor {done[what]}")
    for name in sorted(set(before["settings"]) | set(done["settings"]) | set(after["settings"])
                       - ITS_OWN):
        old, new, now = (side["settings"].get(name) for side in (before, done, after))
        if MOMENTS.search(name):
            old, new, now = (None if one is None else "a moment" for one in (old, new, now))
        if old == new:
            if now != old:
                wrong.append(f"the setting {name} has changed by itself: {apart(old, now)}")
        elif now in (old, new):
            sides.setdefault("not done" if now == old else "done", []).append(name)
        else:
            wrong.append(f"the setting {name} is neither as before nor as after")
    if len(sides) > 1:
        wrong.append("one part of it is done and another isn't; done: " + ", ".join(sides["done"][:4]) + "; not done: "
                     + ", ".join(sides["not done"][:4]))
    return wrong


class Killed:
    def __init__(self, bench):
        self.bench = bench
        self.films = files()

    def kill(self):
        remote.trail.append("[killed]")
        shell("am force-stop " + remote.APP)
        time.sleep(1)
        self.bench.restart()
        time.sleep(4)

    def judge(self, where, before, done, after):
        for what in halves(before, done, after):
            self.bench.find(where, "after the kill " + what, area="library", key=f"half|{what[:40]}", serious=True)

    def sound(self, where):
        """The databases and the film files, after any kill."""
        told = remote.job("check", limit=120)
        for name, said in told.items():
            if isinstance(said, str) and "version" in said and not (said.startswith("ok") and said.endswith("ok")):
                self.bench.find(where, f"{name} isn't sound: {said[:200]}", area="library", serious=True)
        now = files()
        if now != self.films:
            self.bench.find(where, f"there are {now} film files instead of {self.films}", area="library", serious=True,
                            key="files gone")
            self.films = now
        self.bench.alive(where)

    def act(self, ways, where, target, how, row):
        """The state before the action, which is now done with its notice up; or nothing, and why is said."""
        ways.place.go(self.bench)
        before = undo.state(self.bench)
        if not ways.do(target, how, row):
            self.bench.skip(where, "the robot didn't find it again")
        elif undo.notice(pages.look()) is None:
            self.bench.measured.setdefault("no notice", []).append(where)
        else:
            return before
        ways.presser.again()
        return None

    def undone(self, ways, name, target, how, row):
        """Killed as Undo is pressed: the state before and after, to be judged once it is known what the action does."""
        where = f"{ways.place.name} › {name[:40]}, killed as Undo is pressed"
        before = self.act(ways, where, target, how, row)
        if before is None:
            return None
        if pages.reach("Undo", limit=6) is None:
            self.bench.skip(where, "the notice had gone")
            return None
        press("ok", pause=0)
        self.kill()
        self.bench.did(where)
        self.sound(where)
        return where, before, undo.state(self.bench)

    def one(self, ways, name, target, how, row):
        # Undo goes first: without it the title is gone, and there is nothing to do the action to a second time
        earlier = self.undone(ways, name, target, how, row)
        where = f"{ways.place.name} › {name[:40]}, killed with its notice up"
        before = self.act(ways, where, target, how, row)
        if before is None:
            return
        done = undo.state(self.bench)
        self.kill()
        self.bench.did(where)
        self.sound(where)
        self.judge(where, before, done, undo.state(self.bench))
        if earlier:
            self.judge(earlier[0], earlier[1], done, earlier[2])


def run(bench):
    places.ready(bench)
    check = Killed(bench)
    tried = set()
    for place in places.all_places():
        if place.sheet not in SHEETS or len(tried) >= MOST or not place.go(bench):
            continue
        ways = undo.Actions(bench, place)
        for name, target, how, row in ways.ways():
            if (place.sheet, name) in tried or len(tried) >= MOST:
                continue
            tried.add((place.sheet, name))
            check.one(ways, name, target, how, row)
    if not tried:
        bench.skip("an Undo and a kill", "no row that acts at once was met")
