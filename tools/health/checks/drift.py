"""Check 3: every screen beside its approved picture.

Two comparisons. Beside the approved mock-ups the app's picture is scored as tools/design_compare.py does it (outlines
and brightness) and kept side by side for eyes: a mock-up has other titles and pictures, so its score alone proves
nothing, only a page that is nothing like it. Beside its own last health run each page is compared exactly, for the
library is always the same: a box that moved or changed size, an icon that is another, words of another size. That is
drift, and it names the element.
"""
import json
import re
import sys
from pathlib import Path

import kept
import places
import remote

ROOT = Path(__file__).resolve().parents[3]
PROPOSALS = ROOT / "docs" / "design" / "proposals"
#: The newest approved picture of each place, from the page sheets.
PICTURES = {
    "Home": "home-v3/tv/01-home-hero.png", "Home › a row": "home-v3/tv/03-home-rows.png",
    "Home › More on the hero": "home-v3/tv/09-home-more-trimmed.png",
    "Home › Customise Home": "home-v3/tv/11-customise-home-hero.png",
    "Movies": "rows-captions/tv/06-toolbar.png",
    "Movies › a poster's menu": "rows-captions/tv/11-long-press-movie.png",
    "Search": "search-0158-25/tv/1 Landing - wider cards, seven people, heading on the field line.png",
    "Film Details": "home-v3/tv/02-details-hero.png", "Film Details › More": "details-v3/tv/05-more-menu.png",
    "Show Details › the tabs": "home-v3/tv/05-details-episodes.png",
    "Files › This Device": "files-0158-25/tv/2 This Device - a whole drive in or out.png",
    "Files › Transfers": "transfers-v6/tv/03-transfers-tab.png",
    "Settings › Playback": "settings-v3/tv/01-playback.png", "Settings › Audio": "settings-v3/tv/02-audio.png",
    "Settings › Subtitles": "settings-v3/tv/03-subtitles.png", "Settings › Library": "settings-v3/tv/07-library.png",
    "Settings › Services": "settings-v3/tv/09-services.png", "Settings › System": "settings-v3/tv/12-system.png",
    "Settings › About": "about-redesign/tv/03-timeline.png"}
#: Nothing alike. A page like its mock-up, with other pictures in it, stays well under this.
UNLIKE = 0.62
MOVED = 3
#: These differ from run to run by themselves: the clock, a film's place, sizes and dates.
RESTLESS = ("clock", "time", "hero", "progress", "storage", "version", "person:")
CARD = re.compile(r"v\d+")
#: Raised when a page is measured in another way: what an older robot measured can't be compared with.
MEASURED = 2


def bones(page):
    """{name: [left, top, width, height, icon, letter size]} of everything on a page that has a name of its own."""
    found = {}
    for view in page.shown():
        name = view.tag
        # Which cards stand in a row, and who is among the people, is chosen anew each time
        if not name or CARD.fullmatch(name) or any(word in name.lower() for word in RESTLESS) or not view.whole():
            continue
        number = 2
        while name in found:
            name = f"{view.tag} no. {number}"
            number += 1
        icons = view.icons_in()
        size = next((one.told["size"] for one in view.inside() if one.told.get("size")), 0)
        found[name] = [round(view.left), round(view.top), round(view.width), round(view.height),
                       icons[0] if icons else "", size]
    return found


def drifted(before, now):
    """[(element, what changed)] between the same page in two runs. Pure, for its test."""
    told = []
    for name in sorted(set(before) - set(now)):
        told.append((name, "has gone"))
    for name in sorted(set(now) - set(before)):
        told.append((name, "is new"))
    for name in sorted(set(now) & set(before)):
        old, new = before[name], now[name]
        moved = [f"{word} {a} → {b}" for word, a, b in zip(("left", "top", "width", "height"), old, new)
                 if abs(a - b) > MOVED]
        if moved:
            told.append((name, ", ".join(moved)))
        if old[4] != new[4]:
            told.append((name, f"its icon was {old[4] or 'none'} and is {new[4] or 'none'}"))
        if abs(old[5] - new[5]) > 0.5:
            told.append((name, f"its letters were {old[5]} px and are {new[5]} px"))
    return told


def compared(bench, name):
    """The picture beside the approved one; (layout, tone), 0 for the same and 1 for nothing alike."""
    from PIL import Image
    sys.path.insert(0, str(ROOT / "tools"))
    import design_compare
    slug = "".join(letter if letter.isalnum() else "-" for letter in name)
    file = bench.folder / (slug + ".png")
    remote.screenshot(file)
    render = Image.open(file)
    mockup = Image.open(PROPOSALS / PICTURES[name])
    design_compare.side_by_side(render, mockup, bench.folder / "beside" / (slug + ".png"))
    return design_compare.scores(render, mockup)


def last_time(bench):
    """The bones of the last run's pages, or nothing the first time."""
    try:
        last = kept.last_summary(kept.aside(bench.folder) / "last")
    except (SystemExit, OSError):
        return {}
    if last is None:
        return {}
    checks = json.loads(last.read_text()).get("checks", [])
    measured = next((one for one in checks if one.get("check") == 3), {}).get("measured", {})
    return measured.get("bones", {}) if measured.get("measured the way") == MEASURED else {}


def run(bench):
    before = last_time(bench)
    bench.measured["measured the way"] = MEASURED
    if not before:
        bench.skip("the comparison with the last run", "no earlier run is kept; this one is the first to compare with")
    for place, page in places.visit(bench):
        slug = "".join(letter if letter.isalnum() else "-" for letter in place.name)
        (bench.folder / (slug + ".json")).write_text(json.dumps(page.told, ensure_ascii=False))
        remote.screenshot(bench.folder / (slug + ".png"))
        now = bones(page)
        bench.measured.setdefault("bones", {})[place.name] = now
        if place.name in before:
            bench.did(place.name + " beside its last run")
            changes = drifted(before[place.name], now)
            if changes:
                told = "; ".join(f"{name} {what}" for name, what in changes[:6])
                bench.find(place.name, f"{len(changes)} things are not where or what they were: {told}", area="design",
                           key="drift|" + place.name, evidence={"changes": changes[:60]})
        if place.name in PICTURES and (PROPOSALS / PICTURES[place.name]).exists():
            layout, tone = compared(bench, place.name)
            bench.did(place.name + " beside its approved picture")
            bench.measured.setdefault("unlike its picture", {})[place.name] = round(layout, 2)
            if layout > UNLIKE:
                bench.find(place.name, f"it is hardly like its approved picture {PICTURES[place.name]} ({layout:.2f} "
                           f"of its outlines have none near them)", area="design", key="picture|" + place.name)
        elif place.name in PICTURES:
            bench.skip(place.name + " beside its picture", "its approved picture is not in the repository")
        else:
            bench.did(place.name + " kept for the next run")
