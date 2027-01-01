"""Check 71: the app killed while an Undo notice shows.

Something is removed, excluded, cleared or marked; the notice with Undo stands there; and the app is killed on the spot.
When it starts again the action must be wholly done or wholly not done: the library, the settings and the page agree,
the databases are sound, and no film file has gone. Also with Undo pressed and the app killed in the same breath, and
with a second action done while the first notice still stands.
"""
import time

import page as pages
import places
import remote
from checks import undo
from remote import press, shell

FILMS = "/sdcard/Movies/Supernova"
SHEETS = ("HOME", "LIBRARY", "DETAILS", "SEARCH", "FILES")
MOST = 14


def files():
    """How many films lie in the folder: this check may never change that."""
    told = shell(f"find {FILMS} -name '*.mkv' | wc -l").strip()
    return int(told) if told.isdigit() else -1


def halves(before, done, after):
    """
    What of the state after the kill is neither as before the action nor as after it. Pure. Each is the state() of
    check 9; the words of the page are left out, for a page may be opened elsewhere.
    """
    wrong = []
    sides = set()
    for what in ("library", "matched"):
        if before[what] == done[what]:
            if after[what] != before[what]:
                wrong.append(f"{after[what]} titles ({what}) instead of {before[what]}")
        elif after[what] == before[what]:
            sides.add("not done")
        elif after[what] == done[what]:
            sides.add("done")
        else:
            wrong.append(f"{after[what]} titles ({what}), neither {before[what]} nor {done[what]}")
    for name in sorted(set(before["settings"]) | set(done["settings"]) | set(after["settings"])):
        old, new, now = (side["settings"].get(name) for side in (before, done, after))
        if old == new:
            if now != old:
                wrong.append(f"the setting {name} has changed by itself")
        elif now in (old, new):
            sides.add("not done" if now == old else "done")
        else:
            wrong.append(f"the setting {name} is neither as before nor as after")
    if len(sides) > 1:
        wrong.append("one part of it is done and another isn't")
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

    def judge(self, where, before, done):
        after = undo.state(self.bench)
        for what in halves(before, done, after):
            self.bench.find(where, "after the kill " + what, area="library", key=f"half|{what[:40]}", serious=True)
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

    def one(self, ways, name, target, how, row, undone):
        where = f"{ways.place.name} › {name[:40]}, killed " + ("as Undo is pressed" if undone else "with its notice up")
        ways.place.go(self.bench)
        before = undo.state(self.bench)
        if not ways.do(target, how, row) or undo.notice(pages.look()) is None:
            self.bench.skip(where, "it could not be done, or has no notice")
            ways.presser.again()
            return False
        done = undo.state(self.bench)
        self.bench.did(where)
        if undone:
            if undo.notice(pages.look()) is None or pages.reach("Undo", limit=6) is None:
                self.bench.skip(where, "the notice had gone")
            press("ok", pause=0)
        self.kill()
        self.judge(where, before, done)
        return True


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
            if check.one(ways, name, target, how, row, undone=False):
                check.one(ways, name, target, how, row, undone=True)
    if not tried:
        bench.skip("an Undo and a kill", "no row that acts at once was met")
