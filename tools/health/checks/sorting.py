"""Check 27: every sort on every page, with a big library.

Five thousand films and two hundred shows, with a dozen titles among them that are hard to put in order: accents, "The"
and "A" before the name, "Film 2" and "Film 10", two films of one name, capitals, figures, signs. On Movies, TV Shows
and a page of one's own every choice of the Sort menu is taken, both ways round; what stands on the first rows is
compared with what the library itself knows. How long the page takes to stand in its new order is measured.
"""
import re
import time
import unicodedata

import media
import page as pages
import places
import remote
from remote import press, settled, shell

ROOT = "/sdcard/Movies/Supernova/Sorting"
#: In the order a person would put them, each with a year of its own; the twins differ in their year alone.
HARD = [("2 Spoons", 1961), ("10 Spoons", 1962), ("Aardvark Lane", 1963), ("A Able Seaman", 1964), ("The Ácorn", 1965),
        ("Ämber Ashes", 1966), ("¡Ay, Kettles!", 1967), ("Éclair Street", 1968), ("Eclipse Street", 1969),
        ("Spoon Story 2", 1970), ("Spoon Story 10", 1971), ("Twin Spoons", 1972), ("Twin Spoons", 1973),
        ("zebra", 1974)]
MANY = "5000,200,20"
#: The page must stand in its new order by then, in s, on a machine without a graphics chip.
SLOW = 6.0
ROWS = 4
OWN = "Your own page"


def human(name):
    """What a person sorts by: without its article and accents, and with figures as numbers. Pure."""
    plain = "".join(letter for letter in unicodedata.normalize("NFD", name) if not unicodedata.combining(letter))
    plain = re.sub(r"^\W+", "", plain).lower()
    plain = re.sub(r"^(the|an|a)\s+(?=\S)", "", plain)
    return [(0, int(part), "") if part.isdigit() else (1, 0, part) for part in re.split(r"(\d+)", plain) if part]


def released(entry):
    """The year, from whatever the library holds of a release: a year, a day, or milliseconds. Pure."""
    raw = str(entry.get("released") or "")
    if re.fullmatch(r"-?\d{6,}", raw):
        return time.gmtime(int(raw) / 1000).tm_year
    found = re.search(r"\d{4}", raw) or re.search(r"\((\d{4})\)", str(entry.get("file", "")))
    return int(found.group(1) if found.re.groups else found.group(0)) if found else None


#: What the words of a choice mean, as a value of the library's entry.
BY = {"Title": lambda one: human(one["name"]), "Date added": lambda one: one.get("added"), "Release date": released,
      "Air date": released, "Running time": lambda one: one.get("of"), "Size": lambda one: one.get("bytes"),
      "Number of seasons": lambda one: one.get("seasons"), "Number of episodes": lambda one: one.get("episodes")}


def out_of_order(names, known, by):
    """The first two neighbours that don't belong in this order, whichever way round it goes: (a, b) or None. Pure."""
    values = [(name, by(known[name])) for name in names if name in known]
    values = [(name, value) for name, value in values if value is not None]
    for backwards in (False, True):
        wrong = next(((a, b) for (a, x), (b, y) in zip(values, values[1:]) if (x < y if backwards else x > y)), None)
        if wrong is None:
            return None
    ups = sum(x < y for (_, x), (_, y) in zip(values, values[1:]))
    downs = sum(x > y for (_, x), (_, y) in zip(values, values[1:]))
    return next(((a, b) for (a, x), (b, y) in zip(values, values[1:]) if (x > y if ups >= downs else x < y)), None)


class Sorting:
    def __init__(self, bench):
        self.bench = bench
        self.known = {}
        self.trail = []

    def learn(self):
        """What the app holds, told while a library page is in front: on Home it may be from before the filling."""
        told = remote.from_app("titles", "health-titles.json")
        self.known = {one["name"]: one for kind in ("films", "shows") for one in told.get(kind, [])}

    def names(self, rows=ROWS):
        """The titles on the first rows, as they stand, from left to right and down."""
        found = []
        for _ in range(rows):
            page = pages.look()
            cards = sorted((view for view in page.shown() if view.focusable and view.height > 150),
                           key=lambda view: (round(view.top / 60), view.left))
            for card in cards:
                name = next((text for text in card.words() if text in self.known), None)
                if name and name not in found:
                    found.append(name)
            press("down", pause=0.5)
        press(*["up"] * (rows + 1), pause=0.3)
        return found

    def choices(self):
        if pages.reach(r"Sort.*", limit=14, searching="up") is None:
            return []
        press("ok", pause=1.2)
        found = [view.words()[0] for view in places.menu_items(pages.look()) if view.words()]
        press("back", pause=0.8)
        return found

    def choose(self, choice):
        """One choice taken; how long until the page stands still again."""
        if pages.reach(r"Sort.*", limit=14, searching="up") is None:
            return None
        press("ok", pause=1)
        if pages.reach(lambda view: view.focusable and choice in view.words(), limit=20) is None:
            press("back")
            return None
        began = time.time()
        press("ok", pause=0)
        settled(20)
        took = round(time.time() - began, 1)
        self.stood("after " + choice)
        return took

    def stood(self, when):
        """Which page is open and what its Sort says, for the trail of this page."""
        here = pages.look()
        says = next((text for text in here.texts() if text.startswith("Sort")), "no Sort")
        self.trail.append([when, remote.state().get("page"), says, here.focus.name() if here.focus else "nothing"])

    def page(self, called, go):
        if not go():
            self.bench.skip(called, "it could not be opened")
            return
        time.sleep(4)
        self.trail = []
        self.bench.measured[called + ", page by page"] = self.trail
        self.stood("opened")
        self.learn()
        self.bench.measured[called + ", titles known"] = len(self.known)
        every = self.choices()
        if not every:
            self.bench.find(called, "its Sort menu was not reached", area="finding the way")
            return
        for choice in every:
            where = f"{called}, sorted by {choice}"
            took = self.choose(choice)
            if took is None:
                self.bench.skip(where, "the choice was not reached")
                continue
            self.bench.did(where)
            self.bench.measured[where + ", s"] = took
            if took > SLOW:
                self.bench.find(where, f"the page took {took} s to stand in its new order", area="home-details-search",
                                key="slow sort")
            press("back", pause=0.5)
            self.stood("after Back")
            if called == OWN and remote.front()[1] != "CustomLibraryActivity":
                # Back closes your own page altogether (run 20): in again, or the page beneath it is read for it
                self.bench.measured["Back closes your own page"] = self.trail[-1]
                if not go():
                    self.bench.skip(where, "the page did not open again after Back")
                    continue
                time.sleep(3)
                self.stood("opened again")
            self.judge(where, choice)
            self.stood("after its rows were read")
            if pages.reach(r".*(→|first).*", limit=8, searching="right") is not None:
                press("ok", pause=3)
                self.bench.did(where + ", the other way round")
                self.judge(where + ", the other way round", choice)
                if pages.reach(r".*(→|first).*", limit=8, searching="right") is not None:
                    press("ok", pause=2)
            self.bench.alive(where)

    def articles(self):
        """Settings › Library › Ignore “The” and “A”: on, A Able Seaman stands after Aardvark Lane; off, before it."""
        firsts = {}
        for on in (False, True):
            remote.ask("pref", name="sort_ignore_articles", kind="switch", value=str(on).lower())
            self.bench.restart()
            time.sleep(15)
            places.bar("movies", "down")(self.bench)
            time.sleep(3)
            self.learn()
            if self.choose("Title") is None:
                self.bench.skip("Ignore “The” and “A” when sorting", "Title was not reached in Sort")
                continue
            firsts[on] = self.names()
            self.bench.did(f"Movies by title, “The” and “A” {'left out' if on else 'counted'}")
        self.bench.measured["Movies by title, the first ones"] = {str(on): names[:12] for on, names in firsts.items()}
        if len(firsts) == 2 and firsts[True] == firsts[False]:
            self.bench.find("Settings › Ignore “The” and “A” when sorting", "on and off give the same order on Movies",
                            area="settings", key="articles")

    def judge(self, where, choice):
        press("down", pause=0.6)
        names = self.names()
        if len(names) < 6:
            self.bench.find(where, f"only {len(names)} titles were read from the page", area="finding the way",
                            key="few titles", evidence={"on the page": pages.look().texts()[:40],
                                                        "known": sorted(self.known)[:10]})
            return
        by = BY.get(choice)
        wrong = out_of_order(names, self.known, by) if by else None
        if wrong:
            # Read a second time: with thousands of titles the old order may still have stood
            time.sleep(10)
            press("down", pause=0.6)
            names = self.names()
            wrong = out_of_order(names, self.known, by)
            if not wrong:
                self.bench.measured[where + ", in its order only when read again"] = True
        if wrong:
            self.bench.find(where, f"“{wrong[0]}” stands before “{wrong[1]}”", area="home-details-search",
                            key=f"order|{choice}|{wrong[0][:12]}",
                            evidence={"as they stand": [[name, by(self.known[name])] for name in names
                                                        if name in self.known][:30]})

    def hard_ones(self):
        """The dozen hard titles by themselves, as Movies has them by title."""
        where = "Movies by title, the hard names"
        self.bench.did(where)
        said = remote.from_app("titles", "health-titles.json", whose="all").get("films", [])
        wanted = [name for name, _ in HARD]
        order = [one["name"] for one in sorted(said, key=lambda one: (one.get("sort") or one["name"]).lower())
                 if one["name"] in wanted]
        self.bench.measured[where] = order
        for a, b in zip(order, order[1:]):
            if human(a) > human(b):
                self.bench.find(where, f"“{a}” comes before “{b}”", area="home-details-search", key="hard|" + a)


def more_titles(folder):
    film = media.make(media.Sample("one", media.H264, size=(320, 180), seconds=6), folder)
    shell(f"mkdir -p '{ROOT}'")
    here = folder / "sorting"
    here.mkdir(exist_ok=True)
    for number, (name, year) in enumerate(HARD):
        file = here / f"{number:02d} ({year})"
        file.with_suffix(".mkv").write_bytes(film.read_bytes())
        file.with_suffix(".nfo").write_text(f"<movie><title>{name}</title><year>{year}</year><id>{93000000 + number}"
                                            "</id><plot>Made up.</plot></movie>\n")
    media.push(*sorted(here.iterdir()), to=ROOT)


def wait_for_them(limit=300):
    """Until the hard titles are in the library by their own names."""
    until = time.time() + limit
    while time.time() < until:
        films = remote.from_app("titles", "health-titles.json", whose="all").get("films", [])
        if len({one["name"] for one in films} & {name for name, _ in HARD}) >= len(HARD) - 2:
            return
        time.sleep(10)


def run(bench):
    more_titles(bench.folder)
    try:
        remote.ask("setup", roots="file:///storage/emulated/0/Movies/Supernova")
        wait_for_them()
        remote.job("fill", limit=900, many=MANY)
        bench.restart()
        time.sleep(15)
        check = Sorting(bench)
        check.articles()
        check.hard_ones()
        for called, place in (("Movies", "movies"), ("TV Shows", "tv"), (OWN, "custom")):
            check.page(called, lambda place=place: places.bar(place, "down")(bench))
    finally:
        media.clear(ROOT)


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]
