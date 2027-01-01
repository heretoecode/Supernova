"""Check 9: every Undo notice appears, goes by itself, and really puts things back.

The robot looks for every row and button whose words do something at once (remove, exclude, clear, mark as watched,
copy …) in every menu and on every place. For each: the notice comes, with the remote on Understood; it goes by itself
within its time and the action stays; done again, Undo puts the page, the library and the settings back as they were.
"""
import re
import time

import bench as benches
import page as pages
import places
import remote
from checks import actions
from remote import ask, press

#: Words of a row that acts at once. Files are never deleted here: that has a warning, not an Undo.
AT_ONCE = re.compile(r"^(Mark (as|earlier)|Reset watch|Remove(?! the network)|Exclude|Include(?!s)|Clear(?! viewing| filters| finished)|"
                     r"Hide|Delete (row|page|tag)|Copy to this|Turn (on|off)|Add to library|Not this)", re.I)
#: RULES section 7b: a notice is shown six seconds; the emulator may take three more to draw it away.
SHOWN = (3, 11)
#: Kept by the app for itself while time goes by.
NOISE = re.compile(r"_last$|_at$|time|count|status|progress|cache|stamp|session|scan", re.I)


def notice(page):
    return next((view for view in page.everything if view.told.get("tag") == "undo.notice" and view.seen), None)


def state(bench):
    """What an Undo has to bring back."""
    page = bench.look()
    library = ask("library")
    kept = {name: value for name, value in benches.prefs().items() if not NOISE.search(name)}
    # A row that comes back may stand beside the screen's edge: that is there too
    there = {view.text for view in page.everything if view.text.strip()}
    return {"words": sorted(set(page.texts())), "there": there, "library": library.get("videos"), "matched": library.get("matched"),
            "settings": kept,
            "icons": sorted(icon for view in page.shown() if view.focusable for icon in view.icons_in())}


def lost(before, after):
    """What isn't back. Pure, for its test."""
    wrong = []
    there = after.get("there") or after["words"]
    gone = [words for words in before["words"] if words not in there and not re.search(r"\d:\d\d|ago|now", words)]
    if gone:
        wrong.append("these words are not back: " + ", ".join(f"“{one[:40]}”" for one in gone[:4]))
    for what in ("library", "matched"):
        if before[what] != after[what]:
            wrong.append(f"{after[what]} titles are in the library instead of {before[what]}")
            break
    changed = sorted(name for name in set(before["settings"]) | set(after["settings"])
                     if before["settings"].get(name) != after["settings"].get(name))
    if changed:
        wrong.append("these settings are not back: " + ", ".join(changed[:5]))
    return wrong


class Actions:
    """The rows that act at once, found by opening each menu once."""

    def __init__(self, bench, place):
        self.bench = bench
        self.place = place
        self.presser = actions.Presser(bench, place)

    def ways(self):
        """[(name, tag and words of the thing, how it is opened, the row's words or None)]."""
        found = []
        for tag, words in self.presser.targets(self.bench.look()):
            if AT_ONCE.search(words):
                found.append((words, (tag, words), None, None))
                continue
            for how in ("hold", "ok"):
                if not self.presser.onto(tag, words):
                    break
                before = (remote.front(), len(pages.look().windows))
                self.open(how)
                page = pages.look()
                if remote.front() == before[0] and len(page.windows) > before[1]:
                    rows = [view.says_all() for view in places.menu_items(page)]
                    found += [(row, (tag, words), how, row) for row in rows if AT_ONCE.search(row)]
                for _ in range(3):
                    if (remote.front(), len(pages.look().windows)) == before:
                        break
                    press("back", pause=1)
        return found

    def open(self, how):
        if how == "hold":
            remote.hold("ok", pause=1.3)
        else:
            press("ok", pause=1.3)

    def do(self, target, how, row):
        """The action once; True when it was pressed."""
        if not self.presser.onto(*target):
            return False
        if how:
            self.open(how)
            if pages.reach(lambda view: view.focusable and view.says_all() == row, limit=24) is None:
                return False
        press("ok", pause=1.0)
        return True


def one(bench, ways, name, target, how, row):
    where = f"{ways.place.name} › {target[1][:30]} › {name[:40]}" if row else f"{ways.place.name} › {name[:40]}"
    before = state(bench)
    if not ways.do(target, how, row):
        bench.skip(where, "it could not be pressed again")
        return
    page = pages.look()
    if notice(page) is None:
        bench.measured.setdefault("no notice", []).append(where)
        if re.match(r"Remove|Exclude|Clear|Delete", name) and len(page.windows) < 2:
            bench.find(where, "it acts at once, and no notice with Undo comes", area="design", key="none|" + name[:20])
        ways.presser.again()
        return
    bench.did(where)
    at = page.focus
    if at is None or "Understood" not in at.says_all():
        bench.find(where, f"the remote is on {at.name() if at else 'nothing'}, not on Understood", area="design",
                   key="understood")
    if pages.reach("Undo", limit=6) is None:
        bench.find(where, "Undo can't be reached in its notice", area="finding the way", key="reach undo")
    press("ok", pause=3)
    if not bench.alive(where + ", Undo"):
        return
    for _ in range(4):
        # The page is made again behind the notice, which the slow machine needs its time for
        if not lost(before, state(bench)):
            break
        time.sleep(3)
    for what in lost(before, state(bench)):
        bench.find(where, "after Undo " + what, area="design", key=f"undo|{name[:24]}", serious="library" in what)


def times_out(bench, ways, name, target, how, row):
    """The same action left alone: the notice goes in its time."""
    where = f"{ways.place.name} › {name[:40]}"
    if not ways.do(target, how, row):
        return
    began = time.time()
    if notice(pages.look()) is None:
        return
    while time.time() - began < 20 and notice(pages.look()) is not None:
        time.sleep(0.5)
    took = time.time() - began
    bench.did(where + ", left alone")
    bench.measured.setdefault("notices shown, s", {})[where] = round(took, 1)
    if not SHOWN[0] <= took <= SHOWN[1]:
        bench.find(where, f"its notice stood for {took:.0f} s, not about 6", area="design", key="shown")
    if pages.look().focus is None:
        bench.find(where, "when the notice went, nothing was under the remote", area="finding the way",
                   key="after notice")


def run(bench):
    places.ready(bench)
    tried = set()
    for place in places.all_places():
        if place.sheet in ("PLAYER", "SETTINGS") or not place.go(bench):
            continue
        ways = Actions(bench, place)
        for name, target, how, row in ways.ways():
            if (place.sheet, name) in tried:
                continue
            tried.add((place.sheet, name))
            place.go(bench)
            one(bench, ways, name, target, how, row)
            if len(tried) % 4 == 1:
                place.go(bench)
                times_out(bench, ways, name, target, how, row)
    if not bench.covered:
        bench.skip("every Undo", "no row that acts at once was met")
