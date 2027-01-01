"""Check 70: one episode, two episodes, none.

The library is made to have exactly one of everything, then two, then nothing, and every page is read each time: never
"1 episodes" or "2 film", no "0 minutes ago", no empty brackets, no date written in another way than the one beside it.
The forms kept in the app's own texts are read too: each must have its word for one and its word for many.
"""
import re
import time
import xml.etree.ElementTree as xml
from pathlib import Path

import media
import places
import remote
from checks import scanning, texts
from remote import ask, shell

RES = Path(__file__).resolve().parents[3] / "res"
FOLDER = "/sdcard/Movies/Grammar"
ROOTS = "file:///storage/emulated/0/Movies/Grammar"
#: Ways a day is written; one page should keep to one.
DATES = {"21 December 2026": r"\b\d{1,2} (January|February|March|April|June|July|August|September|October|November|"
                             r"December) \d{4}\b",
                             "21 Dec 2026": r"\b\d{1,2} (Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sept?|Oct|Nov|"
                             r"Dec) \d{4}\b", "2026-12-21": r"\b\d{4}-\d{2}-\d{2}\b",
         "21/12/2026": r"\b\d{1,2}/\d{1,2}/\d{2,4}\b", "December 21, 2026": r"\b[A-Z][a-z]{2,8} \d{1,2}, \d{4}\b"}
ODD = [(r"\b0 (second|minute|hour|day)s? (ago|left)\b", "nothing ago"), (r"\(\s*\)", "empty brackets"),
       (r"·\s*(·|$)|^\s*·", "a dot with nothing beside it"), (r"\b(\w{3,}) \1\b", "the same word twice"),
       (r"\s[,.;:!?](\s|$)", "a space before a sign"), (r",\s*$", "a comma at its end"),
       (r"\b(a) (?=[aeio]\w)(?!one|once)", "a before a vowel"), (r"\(s\)", "a plural left open"),
       (r"\b\d{1,2}(1st|2nd|3rd)?(?<=1)st\b(?<=11st)|\b12nd\b|\b13rd\b", "a day's ending")]


def odd(text):
    """What is wrong with the grammar of some words. Pure."""
    found = [f"{what} (“{match.group().strip()}”)" for pattern, what in ODD if (match := re.search(pattern, text))]
    return found + [one for one in texts.wrong_words(text) if one.startswith(("1 of many", "many of one"))]


def ways(said):
    """The ways of writing a day on one page. Pure."""
    return sorted(called for called, pattern in DATES.items() if any(re.search(pattern, text) for text in said))


def forms(folder):
    """[(name, what is wrong)] of the texts that have a form for one and one for many. Pure on files."""
    found = []
    for file in sorted(folder.glob("*.xml")):
        for plural in xml.parse(file).getroot().iter("plurals"):
            kept = {item.get("quantity"): "".join(item.itertext()) for item in plural}
            if "other" not in kept or "one" not in kept:
                found.append((plural.get("name"), "it has no word for " + ("many" if "one" in kept else "one")))
            elif kept["one"] == kept["other"] and re.search(r"%\d?\$?d \w+s\b", kept["one"]):
                found.append((plural.get("name"), f"one and many read the same: {kept['one']}"))
    return found


class Grammar:
    def __init__(self, bench):
        self.bench = bench

    def put(self, number):
        """A film, and another show with one season of one episode, for each number."""
        words = ["Kettle", "Harbour"][number]
        for name, info in ((f"Lone {words} (200{number})/Lone {words} (200{number})",
                            scanning.film(f"Lone {words}", 2000 + number)),
                           (f"Single {words}/Season 1/Single {words} S01E01",
                            scanning.episode(f"Single {words}", 1, 1, "The Only One")),
                           *([("Single Kettle/Season 1/Single Kettle S01E02",
                               scanning.episode("Single Kettle", 1, 2, "The Other One"))] if number else [])):
            path = f"{FOLDER}/{name}"
            shell(f"mkdir -p \"{path.rpartition('/')[0]}\" && cp /data/local/tmp/clip.mkv \"{path}.mkv\"")
            file = self.bench.folder / "info.nfo"
            file.write_text(info)
            remote.adb("push", file, path + ".nfo")
            if name.startswith("Single"):
                # An episode's info file counts only beside its show's
                show = name.partition("/")[0]
                file.write_text(scanning.nfo("show", title=show, year=2019, plot="Made up.",
                                             id=92990100 + sum(map(ord, show))))
                remote.adb("push", file, f"{FOLDER}/{show}/tvshow.nfo")

    def read(self, called):
        ask("setup", roots=ROOTS)
        time.sleep(45)
        self.bench.restart()
        for place in self.places(called):
            where = f"{place.name}, with {called}"
            if not place.go(self.bench):
                if called != "nothing":
                    self.bench.skip(where, "it could not be opened")
                places.leave(self.bench)
                continue
            for depth in range(4):
                shown = [view for view in self.bench.look().shown() if view.text.strip()]
                # "0.162.2" in bold and " · 1 Jan 2027" after it are one line of words
                said = [view.text.lstrip(" ·") if any(0 <= view.left - one.right < 12 and abs(view.top - one.top) < 12
                                                      for one in shown) else view.text for view in shown]
                for text in said:
                    self.bench.did(f"{where}: {text[:60]}")
                    for what in odd(text):
                        self.bench.find(where, f"“{text[:90]}” has {what}", area="design",
                                        key="grammar|" + re.sub(r"\d+", "#", what))
                used = ways(said)
                if len(used) > 1:
                    self.bench.find(where, "days are written in several ways: " + ", ".join(used), area="design",
                                    key=f"dates|{place.name}")
                places.press("down", "down", "down", pause=0.4)
            places.leave(self.bench)
            self.bench.alive(where)

    @staticmethod
    def places(called):
        """Every place that needs no particular film, and the Details of the ones made here."""
        plain = [place for place in places.all_places() if place.sheet in ("HOME", "LIBRARY", "FILES", "SETTINGS",
                                                                           "SEARCH")]
        if called == "nothing":
            return plain
        return plain + [places.Place("Film Details of a lone film", "DETAILS",
                                     lambda bench: places.details("Lone Kettle")(bench)),
                        places.Place("Show Details of a lone episode", "DETAILS",
                                     lambda bench: places.details("Single Kettle")(bench))]


def run(bench):
    for name, what in forms(RES / "values"):
        bench.find(f"The app's text {name}", what, area="design", key="forms|" + name)
    bench.did("the forms for one and many")
    bench.fresh(library=False)
    clip = media.make(media.Sample("clip", media.H264, size=(320, 180), seconds=61), bench.folder)
    remote.adb("push", str(clip), "/data/local/tmp/clip.mkv")
    check = Grammar(bench)
    shell(f"rm -rf {FOLDER}; mkdir -p {FOLDER}")
    try:
        check.read("nothing")
        check.put(0)
        check.read("one of each")
        check.put(1)
        check.read("two of each")
    finally:
        shell(f"rm -rf {FOLDER} /data/local/tmp/clip.mkv")


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]
