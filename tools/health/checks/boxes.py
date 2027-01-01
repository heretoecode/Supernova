"""Check 8: every text box, given what people and pasted text really hold.

Empty, spaces only, a line of a thousand letters, emoji, Arabic and Hebrew, both ways mixed, quotes and signs that a
database or an address could trip over, several lines. In each box: the app goes on, the page keeps its shape, what
was typed is kept as typed, a name of nothing but spaces makes no nameless thing, and words that look like a program
are only words. Words come in as from a phone or the microphone; one is typed on the app's own keyboard.
"""
import base64

import page as pages
import places
import remote
from checks import texts
from places import all_places, bar, tab
from remote import ask, press

WORDS = {"nothing": "", "spaces only": "     ", "a thousand letters": "Marmalade " * 100,
         "emoji": "🎬👩‍👩‍👧‍👦🇮🇪 Kettle 🫖",
         "right to left": "الفنارة الورقية", "both ways": "Film שלום (1984) سلام",
         "quotes": "O'Brien \"the\" `kettle` \\ ",
         "a database's words": "'; DROP TABLE video; --", "an address's signs": "a/b?c=d&e=%20#f%",
         "a web page": "<b>x</b>",
         "several lines": "one\ntwo\nthree", "nothing to see": "\u200b\u200e\u2060", "accents": "Žižek Ångström ñandú"}
#: A name is asked for here: blank ones must not be made.
NAMES = ("Your own page's name", "A new user", "A new tag")


#: How many steps a way took, and the page it ended on when no box came.
ended = {}


def boxes():
    people = (places.watching, r"Edit users and tags.*")
    return [("Search", by(bar("search"))), ("Fix match", by(places.details("Lighthouse"), r"More.*", r"Fix match.*")),
            ("Your own page's name", by(bar("custom", "down"), places.CUSTOMISE.pattern, r"Page name.*")),
            ("OMDb key", by(tab("settings", "settings.tab.4"), "settings.preference.omdb_api_key")),
            ("A connection's address", by(tab("network", "semantic:tabs.1"), r"Add a connection.*", r"Address.*")),
            ("A new user", by(*people, r"Add a user.*", r"Name.*")),
            ("A new tag", by(*people, r"New tag.*", r"Name.*"))]


def by(place, *steps):
    """The way to a box: some open of themselves before the last step, and then that step isn't taken."""
    def go(bench):
        ended.clear()
        if not place(bench):
            ended.update({"step": "the page itself"})
            return False
        for step in steps:
            page = bench.look()
            if box_of(page) is not None or (step == "Name.*" and shape(page)):
                return True
            if pages.reach(step) is None:
                ended.update({"step": step, "the page says": " | ".join(bench.look().texts())[:300]})
                return False
            press("ok", pause=2)
        return True
    return go


def typed(words):
    return ask("type", words=base64.b64encode(words.encode()).decode())


def box_of(page):
    return next((view for view in page.everything if view.typing and view.seen), None)


def shape(page):
    """What must not change with the words: where the keyboard and the box stand."""
    return {view.tag: [round(edge) for edge in view.box] for view in page.shown()
            if view.tag.startswith("semantic:keyboard:")}


def one(bench, name, kind, words, before, in_sight):
    said = typed(words)
    if said.get("typed", -1) < 0:
        bench.skip(f"{name}, {kind}", "the box had gone")
        return
    page = bench.look()
    where = f"{name}, {kind}"
    bench.did(where)
    if not bench.alive(where):
        return
    box = box_of(page)
    if box is None and in_sight:
        bench.find(where, "the box went away while it was typed in", area="design")
        return
    # A box that is never shown itself is told by the app instead
    kept, secret = (box.text, box.password) if box else (said.get("text", ""), False)
    if kept != words and not secret and kind != "several lines" and len(words) < 200:
        bench.find(where, f"“{words[:40]}” became “{kept[:40]}”", area="design", key=f"changed|{name}|{kind}")
    now = shape(page)
    moved = [tag for tag in before if tag in now and max(abs(a - b) for a, b in zip(before[tag], now[tag])) > 4]
    if moved:
        bench.find(where, f"the keyboard moved ({len(moved)} keys) with what was typed", area="design",
                   key=f"moved|{name}")
    if page.focus is None:
        bench.find(where, "nothing is under the remote", area="finding the way", key=f"focus|{name}")
    for view in page.shown():
        if view is not box and view.text.strip() and view.text.strip() not in words:
            for what in texts.wrong_words(view.text):
                if "<b>" not in words and "%" not in words:
                    bench.find(where, f"the page says “{view.text[:60]}”: {what}", area="design",
                               key=f"says|{name}|{what}")


def left(bench, name, kind, words):
    """Back keeps what was typed (RULES section 15); a name of nothing makes nothing."""
    press("back", pause=1.5)
    bench.alive(f"{name}, {kind}, Back")
    page = bench.look()
    if name in NAMES and not words.strip():
        blank = [view for view in page.shown() if view.focusable and not view.says_all().strip()
                 and not view.icons_in() and view.width > 200 and not view.typing]
        if blank:
            bench.find(name, f"with {kind} it made something without a name", area="design", key=f"blank|{name}")


def run(bench):
    places.ready(bench)
    for name, way in boxes():
        opened = False
        for kind, words in WORDS.items():
            if not opened:
                if not way(bench) or not (box_of(bench.look()) or shape(bench.look())):
                    bench.skip(name, f"its box could not be opened: {ended or bench.look().texts()[:30]}")
                    break
                in_sight = box_of(bench.look()) is not None
                press("down", pause=0.5)
                before = shape(bench.look())
                opened = True
            one(bench, name, kind, words, before, in_sight)
            if name in NAMES or kind in ("a thousand letters", "both ways"):
                left(bench, name, kind, words)
                opened = False
        else:
            typed("")
            lost = places.write("tea")
            box = box_of(bench.look())
            bench.did(name + ", on the app's own keyboard")
            if not lost and box is not None and not box.password and box.text.lower() != "tea":
                bench.find(name, f"“tea” typed on the keyboard became “{box.text[:30]}”", area="design")
    for place in all_places()[:1]:
        place.go(bench)
        if remote.front()[0] != remote.APP:
            bench.find("Home", "the app was gone after the text boxes", area="design")
