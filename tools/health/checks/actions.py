"""Check 2: every action on every page sheet.

The robot opens each place, presses everything on it that can be pressed, opens every menu and presses each of its rows
too. Wherever a press leads: no old NOVA or Android screen, no foreign keyboard, something under the remote, never the
top bar unasked, and Back returns. What it pressed is then laid beside the page sheets' own tables: an action the sheet
sends somewhere must have gone there; one the robot never met is listed, so that nobody thinks it was tested.
"""
import re
import time

import page as pages
import places
import remote
import sheets
from remote import press

#: Not pressed through: they leave the app, end it, or can't be taken back. They get their own checks.
LEFT = re.compile(r"restart|scan library|stop scan|open android|delete|sign out|remove supernova|wipe|erase|reset|"
                  r"restore|clear", re.I)
#: A menu longer than this is a list of values, such as the countries.
LONG = 40
#: On a page of cards the first few speak for all.
OF_A_KIND = 2
MOST = 40


def kind(view):
    """What makes two things on a page the same sort of thing: their tag without its number, their shape and level."""
    tag = re.sub(r"[0-9]+|:.*(?=\.)", "#", view.tag)
    return tag or view.type, round(view.width / 40), round(view.height / 40)


class Presser:
    def __init__(self, bench, place):
        self.bench = bench
        self.place = place
        self.kinds = {}
        self.menus = set()
        self.done = []

    def again(self):
        places.leave(self.bench)
        return self.place.go(self.bench)

    def targets(self, page):
        """What to press here: every button, and a few of each sort of card."""
        chosen = []
        for view in page.pressable():
            if view.clickable is None and not view.focused or not view.says_all() and not view.icons_in():
                continue
            if any(tag.startswith("semantic:topnav.") for tag in view.tags):
                continue
            sort = kind(view) if view.height > 150 else (view.tag, view.says_all())
            if self.kinds.get(sort, 0) >= (OF_A_KIND if view.height > 150 else 1):
                continue
            self.kinds[sort] = self.kinds.get(sort, 0) + 1
            chosen.append((view.tag, view.says_all()))
        return chosen[:MOST]

    def go(self, page):
        for tag, words in self.targets(page):
            label = f"{self.place.name} › {words[:50] or tag}"
            if LEFT.search(words):
                self.bench.skip(label, "it can't be taken back here; checks 9, 29, 32 and 36 press it")
                continue
            for how in ("ok", "hold"):
                if not self.onto(tag, words):
                    self.bench.skip(label, "it had gone when the robot came back to it")
                    break
                self.press(label, words, how)

    def onto(self, tag, words):
        def same(view):
            return view.focusable and view.tag == tag and view.says_all()[:20] == words[:20]
        for _ in range(2):
            at = pages.look().focus
            if at is not None and same(at):
                return True
            if pages.reach(same, limit=30) is not None:
                return True
            if not self.again():
                return False
        return False

    def press(self, label, words, how):
        before = (remote.front(), len(pages.look().windows))
        was = pages.look().focus
        if how == "ok":
            press("ok", pause=1.6)
        else:
            remote.hold("ok", pause=1.6)
        page = self.bench.look()
        where = label if how == "ok" else label + " (long press)"
        self.bench.did(where)
        if not self.bench.alive(where):
            self.again()
            return
        now = (remote.front(), len(page.windows))
        if now[0][0] != remote.APP:
            self.done.append((words, "another app", now[0][0], []))
            remote.open_again()
            self.again()
            return
        said = page.texts()
        # Who is watching is chosen from the top bar, so the remote goes back to it
        if self.place.name != places.WATCHING:
            places.judged(self.bench, where, page)
        self.done.append((words, now[0][1], "opened" if now != before else "in place", said))
        if now == before:
            # A tab, a switch or a value: pressed in its place, and the remote may have gone on into what it shows
            was = None
        if now[1] > before[1] and now[0] == before[0]:
            self.menu(where, page, how)
            # The page was opened afresh in between, so the remote needn't be where it was
            was = None
        if any(one.strip() == "Undo" for one in said):
            places.undo()
        self.back(where, before, was)

    def back(self, where, before, was):
        """Back closes what was opened, step by step, and the remote is where it was."""
        for _ in range(5):
            now = (remote.front(), len(pages.look().windows))
            if now == before:
                break
            if now[0] == before[0] and now[1] < before[1]:
                # The place is a menu itself, and its row closed it, as a row does
                self.again()
                return
            press("back", pause=1.3)
        else:
            self.bench.find(where, f"Back never returned to it; {remote.front()[1]} is in front",
                            area="finding the way", key="back|" + where)
            self.again()
            return
        at = pages.look().focus
        # A menu that closed when its row opened a page gives the remote back to the button it was opened with
        if was is not None and "dialog.choice" in was.tag and at is not None and "dialog." not in at.tag:
            return
        if was is not None and at is not None and was.tag and at.tag != was.tag and was.tag.startswith("semantic:"):
            self.bench.find(where, f"after Back the remote is on {at.name()}, not on {was.name()}",
                            area="finding the way", key="returned|" + where)

    def menu(self, where, page, how):
        """Every row of a menu that hasn't been gone through on this page yet."""
        items = [view.says_all() for view in places.menu_items(page)]
        fingerprint = tuple(places.name_of(words) for words in items[:12])
        if not items or fingerprint in self.menus or len(self.menus) > 8:
            return
        self.menus.add(fingerprint)
        if len(items) > LONG:
            self.bench.skip(where + " › each of its rows", f"a list of {len(items)} values; check 1 chooses from it")
            return
        for number, words in enumerate(items[:16]):
            label = f"{where} › {words[:40]}"
            if where.endswith(("Customise Home", "Customise Home (long press)")):
                self.bench.skip(label, "OK lifts a row there, to be moved, and the menu is no menu meanwhile")
                continue
            if LEFT.search(words):
                self.bench.skip(label, "it can't be taken back here; checks 9, 29, 32 and 36 press it")
                continue
            if number and not self.reopened(items, how):
                self.bench.skip(label, "its menu did not open a second time")
                return
            name = places.name_of(words)
            if pages.reach(lambda view, name=name: view.focusable and places.name_of(view.says_all()) == name,
                           limit=60) is None:
                self.bench.find(label, "it is in the menu but the remote can't reach it", area="finding the way")
                continue
            press("ok", pause=1.8)
            opened = self.bench.look()
            self.bench.did(label)
            if not self.bench.alive(label):
                self.again()
                return
            front = remote.front()
            if front[0] == remote.APP:
                places.judged(self.bench, label, opened)
            self.done.append((words, front[1] if front[0] == remote.APP else "another app", "from a menu",
                              opened.texts()))
            places.undo()

    def reopened(self, items, how):
        """The same menu once more, after one of its rows was pressed."""
        wanted = [places.name_of(words) for words in items[:3]]
        if self.in_front() == wanted:
            return True
        if not self.again():
            return False
        if how == "ok":
            press("ok", pause=1.5)
        else:
            remote.hold("ok", pause=1.5)
        return self.in_front() == wanted

    @staticmethod
    def in_front():
        return [places.name_of(view.says_all()) for view in places.menu_items(pages.look())][:3]


def beside(done, actions):
    """
    The sheet's table beside what was pressed: (action, "went there" | "went elsewhere: …" | "pressed" | "not met").
    Pure, for its test.
    """
    told = []
    for action, leads in actions:
        names = [name.lower() for name in sheets.labels(action)]
        pressed = [one for one in done if any(one[0].lower().startswith(name) for name in names)]
        want = sheets.expected(leads)
        if not pressed:
            told.append((action, "not met"))
        elif want is None:
            told.append((action, "pressed"))
        else:
            kind_of, what = want
            fine = [one for one in pressed if one[1] in what] if kind_of == "screen" else \
                   [one for one in pressed if any(re.fullmatch(what, words.strip()) for words in one[3])]
            told.append((action, "went there" if fine else f"went elsewhere: {pressed[0][1]}, {pressed[0][2]}"))
    return told


def run(bench):
    places.ready(bench)
    listed = [place for place in places.all_places() if place.pressed]
    done = {}
    for place in bench.share(listed):
        if not place.go(bench):
            bench.find(place.name, "it could not be opened", area="finding the way", key="unreached|" + place.name)
            continue
        presser = Presser(bench, place)
        presser.go(bench.look())
        done.setdefault(place.sheet, []).extend(presser.done)
        places.leave(bench)
        time.sleep(1)
    unmet = []
    for sheet, actions in sheets.every().items():
        if sheet not in done:
            continue
        for action, came in beside(done[sheet], actions):
            bench.measured[f"{sheet}: {action}"] = came
            if came == "not met":
                unmet.append(f"{sheet}: {action}")
            else:
                bench.did(f"{sheet}: {action}")
            if came.startswith("went elsewhere"):
                bench.find(f"{sheet.title()}: {action}", "it leads somewhere else than its sheet says; it " + came,
                           area="design", key="sheet|" + sheet + action)
    if unmet:
        # Each of the jobs meets only its own part of the pages, so this is a list to read, not a fault
        bench.measured["on a sheet, not met by this job"] = unmet
