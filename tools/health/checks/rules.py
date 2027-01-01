"""Check 54: the numbers of docs/design/RULES.md on the real screens, measured by machine ("measure, don't eyeball").

Two rulers. The app's own word for where everything stands gives sizes, gaps, corners and colours; a screenshot gives
what is only painted: the thin white edge on artwork, the thick ring on the focused card, the black page. The emulator
draws at 1920 x 1080, so one pixel here is one pixel in the rules. Every figure read is kept in the report, also the
right ones, so that a rule can be compared from build to build.
"""
import page as pages
import places
import remote
from remote import press, settled

FILL, INK = "#F4F6FB", "#0B0D12"
PANEL = "#16181C"
#: A soft edge or a half pixel is not a broken rule.
SLACK = 2
#: A service named in its own colour is its mark, not a value.
SERVICES = ("TMDB", "TVDB", "Trakt")


def rgb(colour):
    """'#AARRGGBB' as (opacity, red, green, blue), or None."""
    if not colour:
        return None
    digits = colour.lstrip("#").rjust(8, "F")
    return tuple(int(digits[at:at + 2], 16) for at in (0, 2, 4, 6))


def same(colour, wanted, slack=3):
    one, other = rgb(colour), rgb(wanted)
    return bool(one) and one[0] > 0xE0 and all(abs(a - b) <= slack for a, b in zip(one[1:], other[1:]))


def blue(colour):
    """A clearly blue ink: values are plain white. The soft grey-blues of labels and tabs are not. Pure."""
    one = rgb(colour)
    if not one or one[0] < 0x60:
        return False
    _, red, green, own = one
    return own > 120 and own - red > 70 and own - green > 30


# ---- what the rules say of a page: each gives (rule, measured, wanted, fine) ----

def compare(rule, measured, wanted, slack=SLACK):
    return rule, round(measured, 1), wanted, abs(measured - wanted) <= slack


def tab_row(page, top=None):
    """One tab row (rules 3 and 4): boxes, gaps, corners, words, icons. Pure, like the rest here."""
    tabs = [view for view in page.shown() if any(
        tag.startswith(("semantic:tabs.", "settings.tab.")) and tag[-1].isdigit() for tag in view.tags)]
    tabs.sort(key=lambda view: view.left)
    if len(tabs) < 2:
        return []
    told = [compare("a tab's box is 66 px tall", tabs[0].height, 66)]
    told += [compare("tabs stand 16 px apart", other.left - one.right, 16) for one, other in zip(tabs, tabs[1:])]
    corners = [pages.corner(view.told.get("back")) for view in tabs]
    told += [compare("a tab's corners are 20 px", corner, 20) for corner in corners if corner is not None][:1]
    words = [one for view in tabs for one in view.inside() if one.text and one.told.get("size")]
    told += [compare("a tab's words are 28 px", words[0].told["size"], 28)] if words else []
    if top is not None:
        # Section 4 still says 64; since 18 Nov the page's margin is the top bar's edges, 52 (section 1)
        told += [compare("the first tab begins at 52 px", tabs[0].left, 52),
                 compare("the tab row begins at 116 px", tabs[0].top, top)]
    return told


def focused_box(page):
    """White box, black ink on whatever the remote is on, unless it is artwork (rule 3)."""
    at = page.focus
    if at is None or at.height > 150 or at.typing:
        return []
    boxes = [one for one in [at, *at.inside()] if (rgb(pages.fill(one.told.get("back"))) or (0,))[0] > 0xE0]
    if not boxes:
        return []
    colour = pages.fill(boxes[0].told["back"])
    if min(rgb(colour)[1:]) < 0x40:
        # The chosen chip of a row that is not painted white itself
        return []
    told = [("the focused box is " + FILL, colour, FILL, same(colour, FILL))]
    for one in at.inside():
        # A badge or a chip in the white box has a ground of its own
        ground = next((fill for fill in (pages.fill(view.told.get("back")) for view in [one, *one.above()])
                       if (rgb(fill) or (0,))[0] > 0x80), None)
        if not same(ground, FILL):
            continue
        ink = rgb(one.told.get("ink"))
        if one.text and one.seen and ink and ink[0] > 0x60:
            light = min(ink[1:]) > 0xA0
            told.append(("words in the focused box are dark", f"{one.told['ink']} on “{one.text[:30]}”", INK,
                         not light))
    return told


def row_cards(page):
    """Rule 14d: 400 x 225, 40 apart, the focused one 432 x 243. The player's and the library's own cards are others."""
    cards = [view for view in page.pressable() if view.whole() and 205 < view.height < 262 and 360 < view.width < 470
             and 1.6 < view.width / view.height < 1.95]
    rest = [view for view in cards if not view.focused]
    told = []
    for view in rest[:3]:
        told += [compare("a row card is 400 px wide", view.width, 400), compare("a row card is 225 px tall",
                                                                                 view.height, 225)]
    for view in cards:
        if view.focused:
            # The frame keeps its size, so that the row stays still; what it holds grows
            grown = max(view.inside(), key=lambda one: one.width)
            told += [compare("the focused card is 432 px wide", grown.width, 432),
                     compare("the focused card is 243 px tall", grown.height, 243)]
    for one, other in zip(rest, rest[1:]):
        if abs(one.top - other.top) < 2 and 0 < other.left - one.right < 120:
            told.append(compare("row cards stand 40 px apart", other.left - one.right, 40))
    return told


def headings(page):
    """Rule 5: 32 px words with an icon, about 26 px above their own content and 64 px under what is above."""
    told = []
    views = [view for view in page.shown() if view.seen]
    # Only what can be seen as something of its own: words, pictures, things to press
    solid = [view for view in views if view.text.strip() or view.focusable or view.told.get("picture")]
    for view in views:
        if view.told.get("size") != 32 or view.focusable or not view.text.strip() or not view.whole():
            continue
        if " · " in view.text:  # a title's facts, which are as tall as a heading
            continue
        if view.told.get("weight", 400) < 500 or any(above.focusable for above in view.above()) or len(view.text) > 40:
            continue
        family = {one.number for one in (view.parent or view).inside()}
        icons = view.icons_in() or (view.parent.icons_in() if view.parent else [])
        told.append(("a heading has an icon", f"“{view.text}” " + (icons[0] if icons else "none"), "one", bool(icons)))
        letters = view.told.get("letters") or [0, view.height, view.height]
        foot, head = view.top + letters[2], view.top + letters[0]
        near = [one for one in solid if one.number not in family and one.left < view.right + 700
                and one.right > view.left - 20]
        below = [one.top + (one.told.get("letters") or [0])[0] for one in near if one.top >= view.bottom - 8]
        above = [one.top + (one.told.get("letters") or [0,
                                                        one.height])[1] for one in near if one.bottom <= view.top + 8]
        if below:
            gap = min(below) - foot
            told.append((f"about 26 px under the heading “{view.text}”", round(gap), 26, 14 <= gap <= 44))
        if above and below:
            over, under = head - max(above), min(below) - foot
            told.append((f"the heading “{view.text}” is nearer its own content than what is above",
                         f"{over:.0f} above, {under:.0f} below", "64 / 26", over > under))
    return told


def inks(page):
    """No blue values anywhere (rule 6). A service's own logo is a picture, not words."""
    return [("no blue words", f"{view.told['ink']} on “{view.text[:40]}”", "white", False)
            for view in page.shown() if view.text.strip() and blue(view.told.get("ink"))
            and view.text.strip() not in SERVICES]


def panel(page):
    """Rule 11: whatever floats over a page is #16181C at 99 %, with rounded corners, and clear of the screen's edge."""
    if len(page.windows) < 2:
        return []
    solid = [view for view in page.front if view.seen and view.width > 200 and view.height > 120
             and (rgb(pages.fill(view.told.get("back"))) or (0,))[0] > 0x80]
    if not solid:
        return []
    view = solid[0]
    if view.width > 1900:
        return []
    colour = pages.fill(view.told["back"])
    told = [("a panel is " + PANEL + " at 99 %", colour, "#FC16181C",
             same(colour, PANEL) and 0xFA <= rgb(colour)[0] <= 0xFE)]
    clear = min(view.left, view.top, 1920 - view.right, 1080 - view.bottom)
    told.append(("a panel floats clear of the screen's edges", round(clear), "some room", clear >= 8))
    return told


def hero(page):
    """Rule 14d: the hero is 1816 x 820 at 52, 112."""
    # The one in the middle: its neighbours in the carousel stand just off the screen, a sliver in sight
    found = [view for view in page.shown() if view.width > 1700 and 700 < view.height < 900 and view.top > 60
             and view.left < 960 < view.right and pages.corner(view.told.get("back")) not in (None, 0)]
    if not found:
        return []
    view = found[0]
    return [compare("the hero is 1816 px wide", view.width, 1816), compare("the hero is 820 px tall", view.height, 820),
            compare("the hero begins at 52 px", view.left, 52), compare("the hero's top is at 112 px", view.top, 112)]


# ---- what is only painted ----

def bright(pixel):
    return min(pixel[:3]) > 200


def white_line(picture, start, step, most=16):
    """How many white pixels follow each other on the way outwards from inside a card, or 0. Pure on a picture."""
    x, y = start
    longest = run = 0
    for _ in range(most):
        if 0 <= x < picture.width and 0 <= y < picture.height and bright(picture.getpixel((x, y))):
            run += 1
            longest = max(longest, run)
        else:
            run = 0
        x, y = x + step[0], y + step[1]
    return longest


def painted(page, picture):
    """The thin edge and the ring, looked at from three heights at each card's left side; the middle reading counts."""
    told = []
    cards = [view for view in page.pressable() if view.whole() and view.height > 150 and 140 < view.width < 700]
    for view in cards[:6]:
        drawn = max(view.inside(), key=lambda one: one.width) if view.focused else view
        readings = sorted(white_line(picture, (int(drawn.left) + 6, int(drawn.top + drawn.height * part)), (-1, 0))
                          for part in (0.3, 0.45, 0.6))
        if view.focused:
            told.append(("the ring round the focused card is 4 px", readings[1], 4, 3 <= readings[1] <= 6))
        else:
            told.append(("the edge on artwork is 1 px", readings[1], 1, 1 <= readings[1] <= 2))
    return told


def ground(page, picture):
    """The page itself is black with a faint speckle: most of a strip where nothing stands (rule 1)."""
    if len(page.windows) > 1:
        return []
    strip = [picture.getpixel((x, y)) for x in range(4, 40, 3) for y in range(140, 1040, 25)]
    black = sum(max(pixel[:3]) < 8 for pixel in strip) / len(strip)
    return [("the page is pure black under its speckle", f"{black:.0%} black", "over 80%", black > 0.8)]


MEASURES = (focused_box, row_cards, headings, inks, panel, hero)


def measured(name, page, picture=None):
    """Everything the rules say of one page."""
    told = tab_row(page, 116 if name.startswith(("Files", "Settings")) else None)
    for measure in MEASURES:
        told += measure(page)
    if picture is not None and not name.startswith("Player"):
        # What stands behind a menu or a panel is darkened, its edges too
        told += painted(page, picture) if len(page.windows) == 1 else []
        if name.startswith(("Files", "Settings", "Search")):
            told += ground(page, picture)
    return told


def picture_of(bench, name):
    from PIL import Image
    file = bench.folder / ("".join(letter if letter.isalnum() else "-" for letter in name) + ".png")
    remote.screenshot(file)
    try:
        return Image.open(file).convert("RGB")
    except OSError:
        return None


def judge(bench, name, page):
    picture = picture_of(bench, name)
    for rule, value, wanted, fine in measured(name, page, picture):
        kind = rule.partition("“")[0].strip()
        bench.did(f"{name}: {rule}")
        bench.measured.setdefault(kind, {})[name] = value
        if not fine:
            bench.find(name, f"the rule says {rule}; it is {value}", area="design", key="rule|" + kind)


def run(bench):
    places.ready(bench)
    for place, page in places.visit(bench):
        judge(bench, place.name, page)
        press("down", pause=0.6)
        settled()
        judge(bench, place.name + ", one down", pages.look())
