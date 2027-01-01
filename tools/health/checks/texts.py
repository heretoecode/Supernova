"""Check 4: every piece of text on every page, and on everything that opens over it.

Never cut at its side or foot, never ending in "…" where it is a name to press, never "null", "%s", a resource's own
name or a program's words, never on top of other words. The made-up library has a title of a hundred letters, so the
longest is always among them. Fields that hold a path or a description may end in "…"; those are counted, not blamed.
"""
import re

import overs
import places

#: Words that are never meant for people.
WRONG = [(r"(?i)\bnull\b", "the word null"), (r"%(\d+\$)?[sdf]\b", "a place that was never filled in"),
         (r"\{\d?\}", "a place that was never filled in"), (r"(\bR\.|@)(string|plurals|drawable)\b", "a resource"),
         (r"\b[a-z]+_[a-z]+_[a-z_]+\b", "a program's own name"), (r"\bNaN\b|\bInfinity\b|\bundefined\b", "no number"),
         (r"\b(com|java|android|kotlin)\.[a-z]+\.[A-Za-z.]+", "a program's own name"),
         (r"\w+Exception\b", "a program's own fault"), (r"&(amp|lt|gt|quot|nbsp|#\d+);", "a web page's sign"),
         (r"</?(b|i|br|p|font|u)\b[^>]*>", "a web page's mark"), (r"(?i)\bnova video player\b", "NOVA's name"),
         (r"\ufffd|Ã.|â€", "letters read the wrong way"), (r"(?i)\blorem ipsum\b|\bTODO\b|\bFIXME\b", "a note"),
         (r"(?<![\d.])-1\b(?! ?(h|s|m|°|px|dB|Dynamic))", "minus one, a program's word for nothing"),
         (r"\b1 (films|movies|shows|episodes|seasons|files|videos|copies|folders|minutes|hours|days)\b", "1 of many"),
         (r"\b(0|[2-9]|\d\d+) (film|movie|show|episode|season|file|video|copy|folder|minute|hour|day)\b(?!-)",
          "many of one"), (r"[^\s‹›•] {2,}[^\s‹›]", "two spaces")]
#: A path, a file, notes, lists of tags and descriptions may be cut with "…" (RULES sections 7 and 10); pressed or not.
MAY_BE_CUT = re.compile(r"[/\\]|\.\w{2,4}$|://| · |, ", re.I)
#: These keep file names and folders just as they are on the drive.
NOT_OURS = re.compile(r"\.(mkv|mp4|avi|srt|zip|nfo|jpg)\b|/|qx7|_")


def wrong_words(text):
    """What in these words was never meant for people: [what]. Pure, for its test."""
    found = []
    for pattern, what in WRONG:
        if what in ("a program's own name", "two spaces") and NOT_OURS.search(text) and "." in text:
            continue
        match = re.search(pattern, text)
        if match and not (what == "many of one" and re.search(r"\b(19|20)\d\d (film|movie|show)", match.group())):
            found.append(f"{what} (“{match.group()}”)")
    return found


def cut_words(page):
    """[(how, view)] of words that can't be read to their end and should be."""
    found = []
    for view in page.shown():
        how = view.told.get("cut")
        if not how or not view.whole() or view.typing:
            continue
        lines = view.told.get("lines", 1)
        if how == "dots" and (lines > 1 or MAY_BE_CUT.search(view.text) or len(view.text) > 60):
            continue
        found.append((how, view))
    return found


def letters(view):
    """The box of the letters themselves."""
    top, foot, _ = view.told["letters"]
    wide = min(view.told.get("wide") or view.width, view.width)
    left = view.left if not view.told.get("alpha") else view.left
    return left, view.top + top, left + wide, view.top + foot


def on_top_of_each_other(page):
    """Pairs of words whose letters stand on one another: only words that begin at their own box's left are sure."""
    texts = [view for view in page.shown() if view.text.strip() and view.told.get("letters") and view.whole()
             and view.through() == list(view.box)
             and view.told.get("lines", 1) == 1 and (view.told.get("alpha") or 1) > 0.5]
    found = []
    for number, one in enumerate(texts):
        for other in texts[number + 1:]:
            a, b = letters(one), letters(other)
            across = min(a[2], b[2]) - max(a[0], b[0])
            down = min(a[3], b[3]) - max(a[1], b[1])
            if across > 12 and down > 8 and one not in other.above() and other not in one.above():
                found.append((one, other))
    return found


def judge(bench, where, page):
    texts = [view for view in page.shown() if view.text.strip()]
    for view in texts:
        bench.did(f"{where}: {view.text[:60]}")
        for what in wrong_words(view.text):
            bench.find(where, f"“{view.text[:80]}” has {what}", area="design", key=f"words|{what}|{view.tag}")
    for how, view in cut_words(page):
        way = {"dots": "ends in “…”", "side": "is cut off at its side", "foot": "is cut off at its foot"}[how]
        key = re.sub(r"[0-9]+", "#", view.tag) or view.text[:30]
        bench.find(where, f"“{view.text[:80]}” {way}", area="design", key=f"cut|{how}|{key}")
    for one, other in on_top_of_each_other(page)[:3]:
        bench.find(where, f"“{one.text[:40]}” and “{other.text[:40]}” stand on each other", area="design",
                   key=f"over|{where}|{one.tag or one.text[:20]}")


def run(bench):
    places.ready(bench)
    for place, page in places.visit(bench):
        judge(bench, place.name, page)
        for depth in range(3):
            places.press("down", "down", "down", pause=0.4)
            judge(bench, f"{place.name}, {3 * (depth + 1)} down", bench.look())
    for place in places.all_places():
        if place.sheet in ("HOME", "LIBRARY", "FILES", "SETTINGS") and "›" not in place.name.partition(" › ")[2]:
            for where, page, _ in overs.opened(bench, place):
                judge(bench, where, page)
