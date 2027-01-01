"""Check 45: the app in every language it offers.

Interface language is set to each in turn and the main pages are read: no crash, no words cut off or standing on each
other, no place that was never filled in ("%s"), and for languages written from the right the page still holds together
and the remote still goes where the arrows point. How much of each page is still in English is told as a figure.
"""
import re
import time
from pathlib import Path

import page as pages
import places
from checks import texts
from remote import ask, press

RES = Path(__file__).resolve().parents[3] / "res"
RIGHT_TO_LEFT = {"ar", "fa", "iw", "he"}
WANTED = ("Home", "Movies", "Movies › Sort", "Film Details", "Search", "Files › This Device", "Settings › Playback",
          "Settings › Library", "Settings › System", "Player › Playback Settings")
#: Words that are English by nature, whatever the rule says of one and many.
ENGLISH_ONLY = ("1 of many", "many of one")


def offered():
    """Every language the app has words in, as it writes them: "pt-BR"."""
    found = []
    for folder in sorted(RES.glob("values-*")):
        code = re.fullmatch(r"values-([a-z]{2,3})(?:-r([A-Z]{2}))?", folder.name)
        if code and any(file.name.startswith("strings") for file in folder.iterdir()):
            found.append(code[1] + ("-" + code[2] if code[2] else ""))
    return found


def words_of(page):
    return {view.text for view in page.shown() if re.search(r"[^\W\d_]{3}", view.text)}


def arrows(bench, where):
    """Right goes right and Left goes left, also where the writing runs the other way."""
    start = pages.look().focus
    press("right", pause=0.6)
    there = pages.look().focus
    if start is None or there is None or there.box == start.box:
        return
    bench.did(where + ", the arrows")
    if there.left < start.left and abs(there.top - start.top) < 60:
        bench.find(where, "the Right arrow goes to the left", area="finding the way", key="arrows|" + where)
    press("left", pause=0.6)


def one(bench, language, english):
    ask("pref", name="ui_lang", kind="words", value=language)
    bench.restart()
    same, every = 0, 0
    for place in places.all_places():
        if place.name not in WANTED:
            continue
        where = f"{place.name}, in {language}"
        if not place.go(bench):
            # The way there is found by English words on some pages
            bench.skip(where, "its button has other words")
            bench.alive(where)
            continue
        page = bench.look()
        bench.did(where)
        said = words_of(page)
        if place.name in english:
            every += len(said)
            same += len(said & english[place.name])
        for how, view in texts.cut_words(page):
            bench.find(where, f"“{view.text[:80]}” is cut off ({how})", area="design",
                       key=f"language|cut|{place.name}|{view.tag}")
        for first, second in texts.on_top_of_each_other(page)[:2]:
            bench.find(where, f"“{first.text[:40]}” and “{second.text[:40]}” stand on each other", area="design",
                       key=f"language|over|{place.name}|{first.tag}")
        for view in page.shown():
            for what in texts.wrong_words(view.text):
                if not what.startswith(ENGLISH_ONLY):
                    bench.find(where, f"“{view.text[:80]}” has {what}", area="design",
                               key=f"language|words|{what[:30]}|{view.tag}")
        if language.split("-")[0] in RIGHT_TO_LEFT:
            arrows(bench, where)
        places.leave(bench)
        bench.alive(where)
    if every:
        bench.measured.setdefault("still the English words, %", {})[language] = round(100 * same / every)


def run(bench):
    if not offered():
        # From 0.163.1 on (#396) the app speaks English alone
        bench.skip("The app in other languages", "it has one language")
        return
    english = {}
    for place in places.all_places():
        if place.name in WANTED and place.go(bench):
            english[place.name] = words_of(bench.look())
            places.leave(bench)
    for language in bench.share(offered()):
        one(bench, language, english)
    ask("pref", name="ui_lang", kind="words", value="system")
    time.sleep(1)
    bench.restart()
