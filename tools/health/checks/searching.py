"""Check 30: search.

Words go into the search box as the phone's app sends them. Whole names, halves, capitals, one wrong letter, no accents
where there are some, years, genres, people, a lone letter; words that match nothing, signs that mean something to a
database, emoji, a whole page of text. What must be there is there, what matches nothing says so, and with five thousand
films the answer must still come quickly: the sheet asks 300 ms of the television, the emulator gets longer.
"""
import base64
import time

import page as pages
import remote
from remote import press, settled

#: (what it tries, what is typed, what must be among the answers or "" for nothing at all)
ASKED = [
    ("a whole name", "The Copper Orchard", "The Copper Orchard"), ("half a name", "copper orch", "The Copper Orchard"),
    ("capitals", "COPPER ORCHARD", "The Copper Orchard"), ("without its The", "silent ferry", "The Silent Ferry"),
    ("one letter wrong", "orchird", "Orchard"), ("one letter too few", "lighthose", "Lighthouse"),
    ("room before and after", "  velvet ", "The Velvet Orchard"), ("a person", "Ada Pellworth", "Ada Pellworth"),
    ("a genre", "mystery", "Mystery"), ("a year", "1986", "1986"), ("a show", "kettle and quill", "Kettle and Quill"),
    ("a hyphen", "copper-orchard", "The Copper Orchard")]
#: Kind, but asked for by nobody: what comes of them is written down and isn't a fault.
HOPED = [("two letters changed about", "ochrard", "The Copper Orchard"),
         ("words the other way round", "orchard copper", "The Copper Orchard"),
         ("a sign for its word", "kettle & quill", "Kettle and Quill")]
NOTHING = [("no such thing", "terminus vex"), ("signs of a database", "%' OR 1=1 --"), ("a star", "***"),
           ("an emoji", "🍿🎬"), ("other writing", "映画"), ("right to left", "مرحبا"),
           ("a whole page of text", "the kettle sang and nobody came " * 30)]
#: Each letter of it typed by itself, as the keyboard does.
SPELT = "the copper"
SLOW, SLOW_BIG = 2.5, 4.0


def write(words):
    return remote.ask("type", words=base64.b64encode(words.encode()).decode()).get("typed", -1)


def said():
    return " | ".join(remote.words()[0])


def answers(words, typed):
    """What stands on the page besides the search box's own words. Pure."""
    return " | ".join(text for text in words if text.strip().lower() != typed.strip().lower()).lower()


class Searching:
    def __init__(self, bench, kind, slow):
        self.bench = bench
        self.kind = kind
        self.slow = slow
        self.took = []
        self.typed = ""

    def write(self, words):
        self.typed = words
        return write(words)

    def waits(self, wanted, limit=15):
        """How long until these words stand there, or None."""
        began = time.time()
        while time.time() - began < limit:
            if wanted.lower() in answers(remote.words()[0], self.typed):
                return round(time.time() - began, 2)
            time.sleep(0.15)
        return None

    def opened(self):
        self.bench.home()
        if not self.bench.walk.place("search"):
            self.bench.find("Search", "it was not reached", area="finding the way")
            return False
        settled()
        press("ok", pause=1.5)
        return True

    def found(self):
        for called, words, wanted in ASKED:
            where = f"Search, {called}{self.kind}"
            self.bench.did(where)
            self.write("")
            time.sleep(0.8)
            if self.write(words) < 0:
                self.bench.skip(where, "the words could not be typed")
                continue
            took = self.waits(wanted)
            if took is None:
                self.bench.find(where, f"“{words}” doesn't find {wanted}: {said()[:240]}", area="home-details-search",
                                key="search|" + called)
                continue
            self.took.append(took)
            if took > self.slow:
                self.bench.find(where, f"“{words}” took {took} s", area="home-details-search", key="slow search")
            self.still_typing(where)

    def still_typing(self, where):
        """Answers that arrive never take the remote from the keyboard."""
        at = pages.look().focus
        if at is not None and at.left > 960:
            self.bench.find(where, f"the remote jumped to the results: {at.name()}", area="finding the way",
                            key="search jump")

    def hoped(self):
        for called, words, wanted in HOPED:
            self.write("")
            time.sleep(0.8)
            self.write(words)
            self.bench.measured.setdefault("kindnesses nobody asked for", {})[called] = self.waits(wanted,
                                                                                                   5) is not None

    def nothing(self):
        for called, words in NOTHING:
            where = f"Search, {called}{self.kind}"
            self.bench.did(where)
            self.write("")
            time.sleep(0.8)
            self.write(words)
            if called == "signs of a database" and self.kind:
                # Among the five thousand made-up names there are "50%" and numbers that begin with a 1
                self.bench.alive(where)
                continue
            if self.waits("Nothing in your library matches") is None:
                self.bench.find(where, f"it isn't said that nothing matches: {said()[:240]}",
                                area="home-details-search", key="nothing|" + called)
            self.bench.alive(where)

    def spelt(self):
        """Letter after letter, and away again, with no rest between."""
        where = f"Search, typed quickly{self.kind}"
        self.bench.did(where)
        self.write("")
        for end in [*range(1, len(SPELT) + 1), *range(len(SPELT), -1, -1), *range(1, len(SPELT) + 1)]:
            self.write(SPELT[:end])
        if self.waits("Copper") is None:
            self.bench.find(where, f"at the end of it the answers aren't those of “{SPELT}”: {said()[:200]}",
                            area="home-details-search")
        self.bench.alive(where)

    def empty(self):
        """An empty box shows what it showed before anything was typed."""
        where = f"Search, emptied again{self.kind}"
        self.bench.did(where)
        self.write("")
        if self.waits("Genres in your library") is None:
            self.bench.find(where, "the page before typing doesn't come back: " + said()[:200],
                            area="home-details-search")

    def everything(self):
        if not self.opened():
            return
        self.empty()
        self.found()
        self.hoped()
        self.nothing()
        self.spelt()
        self.empty()
        if self.took:
            self.bench.measured[f"s until the answer{self.kind or ', 75 files'}"] = {
                "middle": sorted(self.took)[len(self.took) // 2], "longest": max(self.took)}


def run(bench):
    Searching(bench, "", SLOW).everything()
    remote.job("fill", limit=900, many="5000,200,20")
    bench.restart()
    time.sleep(15)
    Searching(bench, ", 5,000 films", SLOW_BIG).everything()
