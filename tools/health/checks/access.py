"""Check 53: can it be used with a screen reader, and can it be read.

On every page, with the remote on each thing in reach: a screen reader must have something to say for it, something a
person would understand, and no two things beside each other may say the same. Then the contrast of every word with what
is painted behind it, measured in the picture of the screen: 4.5 to 1, or 3 to 1 for large letters, as the public rules
ask. Words that are greyed because they can't be used are left out.
"""
import collections
import re
import time

import cinema
import places
from remote import press

#: Letters this tall (in pixels at 1080p) count as large; bold ones from fewer.
LARGE, LARGE_BOLD = 48, 37
ENOUGH, ENOUGH_LARGE = 4.5, 3.0
STEPS = ["down", "right", "down", "right", "down", "down", "right", "down"]


def light(colour):
    """How light a colour is, by the public rule (WCAG). Pure."""
    parts = [(value / 255) / 12.92 if value <= 10 else ((value / 255 + 0.055) / 1.055) ** 2.4 for value in colour[:3]]
    return 0.2126 * parts[0] + 0.7152 * parts[1] + 0.0722 * parts[2]


def contrast(one, other):
    """1 to 21. Pure."""
    a, b = sorted((light(one), light(other)), reverse=True)
    return round((a + 0.05) / (b + 0.05), 2)


def measured(piece):
    """
    The contrast of letters with their ground in a piece of the picture: the ground is its commonest colour, the ink
    the one farthest from it that isn't only a stray dot. Pure on a picture.
    """
    small = piece.convert("RGB").quantize(24).convert("RGB")
    counted = collections.Counter(small.get_flattened_data() if hasattr(small,
                                                                        "get_flattened_data") else small.getdata())
    ground = counted.most_common(1)[0][0]
    least = max(6, small.width * small.height // 250)
    inks = [colour for colour, times in counted.items() if times >= least and colour != ground]
    return max((contrast(ink, ground) for ink in inks), default=1.0)


def enough(view):
    bold = (view.weight or 400) >= 600
    return ENOUGH_LARGE if (view.size or 0) >= (LARGE_BOLD if bold else LARGE) else ENOUGH


def spoken(view):
    """What a screen reader has to go by: its words, what it says of itself, or those of what it holds."""
    said = [one.told.get("says") or one.text or one.told.get("hint") for one in view.inside()]
    return " ".join(word for word in said if word).strip()


def unclear(said):
    """What is wrong with what would be read aloud, or "". Pure."""
    if not said:
        return "nothing is said of it"
    if re.fullmatch(r"[\w]+_[\w_]+", said):
        return f"a program's own name is read: {said}"
    if re.search(r"(?i)\b(button|image|icon)\b$", said):
        return f"“{said[-40:]}” says what it is twice: the reader adds button or image itself"
    if not re.search(r"\w", said):
        return f"only signs are read: {said[:20]}"
    return ""


#: So near to the edge of a list that goes on, words fade away on purpose, in px.
FADES = 76


def fading(view):
    """Whether it stands where its list fades out, with more of the list beyond. Pure."""
    return any(one.more_above and view.top < one.top + FADES or one.more_below and view.bottom > one.bottom - FADES
               for one in view.above())


class Access:
    def __init__(self, bench):
        self.bench = bench
        self.told = set()

    def reader(self, where, page):
        at = page.focus
        if at is None or (at.tag, at.box) in self.told:
            return
        self.told.add((at.tag, at.box))
        said = spoken(at)
        self.bench.did(f"{where}: {said[:40] or at.name()}")
        # Of a slider Android itself says how far it is
        wrong = "" if "Slider" in at.type and not said else unclear(said)
        if wrong:
            self.bench.find(f"{where} › {at.name()}", wrong, area="design",
                            key="reader|" + re.sub(r"\d+", "#", at.tag or at.type or where))

    def beside(self, where, page):
        """Two things in one row that would be read the same."""
        rows = collections.defaultdict(list)
        for view in page.shown():
            # A frame round other things to press isn't read as one of them
            if view.focusable and view.whole() and not view.holds_more():
                rows[view.top].append(view)
        for row in rows.values():
            heard = collections.Counter(spoken(view) for view in row if spoken(view))
            for said, times in heard.items():
                if times > 1:
                    self.bench.find(where, f"{times} things beside each other are read the same: “{said[:60]}”",
                                    area="design", key=f"reader|same|{said[:30]}")

    def words(self, where, page):
        """The contrast of each word that stands still, in one picture."""
        picture = cinema.seen()
        if picture is None:
            return
        for view in page.shown():
            if not view.text.strip() or not view.whole() or view.told.get("disabled") or not view.told.get("letters"):
                continue
            if fading(view) or (view.told.get("alpha") or 1) < 0.95 or any(one.told.get("disabled") for one in view.above()):
                continue
            top, foot, _ = view.told["letters"]
            box = (view.left, view.top + top, min(view.right, view.left + int(view.told.get("wide") or view.width)),
                   view.top + foot)
            if box[2] - box[0] < 8 or box[3] - box[1] < 8 or box[2] > picture.width or box[3] > picture.height:
                continue
            wanted = enough(view)
            found = measured(picture.crop(box))
            if found < wanted:
                # Words in the middle or at the right of their box: then all of it is looked at
                found = max(found, measured(picture.crop((view.left, box[1], view.right, box[3]))))
            self.bench.did(f"contrast, {where}: {view.text[:40]}")
            if found >= wanted:
                continue
            on_picture = any(one.told.get("picture") for one in view.above())
            where_it_is = f"{where} › “{view.text[:40]}”"
            self.bench.measured.setdefault("low contrast", {})[where_it_is] = found
            self.bench.find(where_it_is, f"its contrast is {found} to 1, not {wanted}"
                            + (", over a picture" if on_picture else ""), area="design",
                            key=f"contrast|{re.sub(r'[0-9]+', '#', view.tag) or view.text[:24]}")


def run(bench):
    places.ready(bench)
    check = Access(bench)
    for place, page in places.visit(bench):
        check.reader(place.name, page)
        check.beside(place.name, page)
        time.sleep(1)
        check.words(place.name, page)
        for step in STEPS:
            press(step, pause=0.5)
            check.reader(place.name, bench.look())
