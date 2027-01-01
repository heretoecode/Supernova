"""Check 11: the focus is never lost, never in the top bar unasked, and its path is painted by the rules (#337).

On every place the remote goes for a long walk of its own, the presses chosen by the seed. The app itself keeps the
diary (HealthWatch): every move of the focus, and every time nothing had it for more than a moment. After each press the
page is read: is something under the remote, is it on the screen, is it painted as the focused thing, and is it the only
one? The open tab and the open page's name in the bar must show the way back.
"""
import re

import bench as benches
import page as pages
import places
import remote
from remote import press

KEYS = ["down", "down", "down", "right", "right", "right", "left", "left", "up", "up"]
STEPS = 45
WHITE = 0xD0
#: The player's two round buttons: their white circle is drawn by the app in a way that only the picture shows.
ROUND = re.compile(r"Playback Settings|Play|Pause")


def light(colour):
    """Whether a fill is the white of the focused box: '#AARRGGBB', nearly solid and nearly white. Pure."""
    if not colour or len(colour) != 9:
        return False
    alpha, *parts = (int(colour[at:at + 2], 16) for at in (1, 3, 5, 7))
    return alpha > WHITE and min(parts) > WHITE


def artwork(view):
    """A card or poster: it shows the focus with a ring and by growing, not with a white box."""
    return view.height > 150 and view.width > 90


def painted(page):
    """The things on the page that look focused: small ones with a white box. Pure, for its test."""
    boxes = []
    for view in page.shown():
        if view.width < 40 or view.height < 20 or artwork(view) and view.height > 260 and view.width > 900:
            continue
        for part in ("back", "front"):
            if light(pages.fill(view.told.get(part))) and view.focusable:
                boxes.append(view)
                break
    return boxes


def slips(page, key):
    """What is wrong with where the remote is after a press. Pure, for its test: [(kind, what)]."""
    at = page.focus
    if at is None:
        return [("lost", f"nothing is under the remote after {key}")]
    found = []
    if not at.seen:
        found.append(("off screen", f"the remote went off the screen, onto {at.name()}, after {key}"))
    elif not at.whole() and at.height < 900 and at.width < 1700:
        cut = [round(abs(a - b)) for a, b in zip(at.box, at.seen)]
        if max(cut) > 12:
            found.append(("cut", f"{at.name()} has the remote but is cut off by {max(cut)} px"))
    if any(tag.startswith("semantic:topnav.") for tag in at.tags) and key != "up":
        found.append(("bar", f"{key} went to the top bar"))
    boxes = painted(page)
    others = [view for view in boxes if view is not at and at not in view.above() and view not in at.above()]
    if others and not artwork(at):
        found.append(("two", f"{others[0].name()} looks focused too, beside {at.name()}"))
    # Artwork of any size has its ring, and the player's line its knob
    ringed = any((one.told.get(part) or {}).get("ring") for one in at.inside() for part in ("front", "back"))
    if boxes == [] and not artwork(at) and at.seen and not at.typing and not ringed and "Slider" not in at.type:
        inside = [view for view in at.inside() if light(pages.fill(view.told.get("back")))]
        # The player's gear stands on a white circle of its own, a little larger than itself
        inside += [view for view in at.above()
                   if view.width < at.width * 1.7 and light(pages.fill(view.told.get("back")))]
        if not inside and not ROUND.fullmatch(at.says_all().strip()):
            found.append(("plain", f"{at.name()} has the remote but no white box"))
    return found


def path(page):
    """The open tab, while the remote is below it, keeps its grey box: how one sees where one is. Pure."""
    at = page.focus
    if at is None or any("tabs." in tag or ".tab." in tag or "topnav" in tag for tag in at.tags):
        return []
    tabs = [view for view in page.shown() if any(
        tag.startswith(("semantic:tabs.", "settings.tab.")) and tag[-1].isdigit() for tag in view.tags)]
    if len(tabs) < 2 or not page.windows or len(page.windows) > 1:
        return []
    boxed = [view for view in tabs if any(
        (pages.fill(one.told.get("back")) or "#00000000")[1:3] != "00" and one.width > view.width * 0.8
        for one in view.inside())]
    if len(boxed) != 1:
        return [("path", f"{len(boxed)} tabs look open while the remote is on {at.name()}")]
    return []


def diary(bench, where, told):
    """What the app saw between the presses, too short for the robot to catch."""
    for one in told.get("seen", []):
        if one["what"] == "found":
            bench.find(where, f"nothing had the focus for {one['nothing_for_ms']} ms", area="finding the way",
                       key="gap|" + where)
        elif one["what"] == "lost":
            bench.measured.setdefault("lost", []).append(where)


def wander(bench, place):
    remote.ask("watch")
    for step in range(STEPS):
        key = bench.chance.choice(KEYS)
        if key == "up" and step < 6:
            continue
        press(key, pause=0.3)
        if remote.front()[0] != remote.APP:
            bench.find(place.name, f"{key} left the app", area="finding the way", key="left|" + place.name)
            return
        page = pages.look()
        if not page.windows:
            continue
        at = page.focus
        if key == "up" and at is not None and any("topnav" in tag for tag in at.tags):
            press("down", pause=0.6)
            continue
        found = slips(page, key)
        if any(kind != "bar" for kind, _ in found):
            # Still on its way, or still fading in: the page is read again once it stands
            remote.settled()
            page = pages.look()
            found = slips(page, key)
        for kind, what in found + path(page):
            bench.find(place.name, what, area="finding the way", key=f"{kind}|{place.name}")
    diary(bench, place.name, benches.watched())


def run(bench):
    places.ready(bench)
    names = [place.name for place in places.all_places()]
    mine = set(bench.share(names))
    for place, page in places.visit(bench, lambda one: one.name in mine):
        if any(kind == "cut" for kind, _ in slips(page, "it opened")):
            # Still on its way: a slow machine scrolls for longer
            remote.settled()
            page = pages.look()
        for kind, what in slips(page, "it opened") + path(page):
            bench.find(place.name, what, area="finding the way", key=f"{kind}|{place.name}")
        wander(bench, place)
        bench.did(f"{place.name}: {STEPS} presses")
