"""Check 12: Back from any depth.

From every place in the app, Back is pressed until the app lets go. Each press must do something that can be seen, the
app must end at its top bar and then leave, and nothing may come round twice. Then films are opened from one another's
More Like This, five deep: Back must go the same way home, a page at a time, with the remote on what was pressed.
"""
import time

import page as pages
import places
import remote
from remote import APP, press

#: More presses than this from anywhere is a person's patience gone.
MOST = 12
DEEP = 5


def stands(page, front):
    """What a press of Back must change: the screen, the windows over it, the page, and what is under the remote."""
    at = page.focus
    return (front[1], len(page.windows), page.page, at.tag if at else "", at.box if at else ())


def judged(way):
    """What is wrong with the way out, [(screen, windows, page, focus tag, box)] from the first to the last. Pure."""
    for number, (before, after) in enumerate(zip(way, way[1:]), 1):
        if before == after:
            return f"Back number {number} did nothing on {before[0]} ({before[3] or 'nothing under the remote'})"
    for number, one in enumerate(way):
        if one in way[:number]:
            return f"Back came round to where it had been: {one[0]}, {one[3]}"
    return ""


def out(limit=MOST):
    """Back until another app is in front: ([where it stood each time], whether it got out)."""
    way = [stands(pages.look(), remote.front())]
    for _ in range(limit):
        press("back", pause=1.6)
        front = remote.front()
        if front[0] != APP:
            return way, True
        way.append(stands(pages.look(), front))
    return way, False


def everywhere(bench):
    for place in places.all_places():
        bench.did(place.name)
        if not place.go(bench):
            bench.skip(place.name, "it could not be opened")
            continue
        way, left = out()
        bench.measured.setdefault("presses to leave", {})[place.name] = len(way)
        wrong = judged(way)
        if wrong:
            bench.find(place.name, wrong, area="finding the way", key="back|" + wrong[:60],
                       evidence={"the way": [f"{one[0]}, {one[2]}, {one[3]} {one[4]}" for one in way]})
        if not left:
            bench.find(place.name, f"after {MOST} times Back the app is still there, on {way[-1][0]}",
                       area="finding the way", serious=True)
        # Leaving is no ending: the process may live on, or not, as Android likes
        bench.restart()
        bench.alive(place.name)


def deeper_and_back(bench):
    """Title after title, each from the one before it."""
    if not places.details("Lighthouse")(bench):
        bench.skip("films from one another", "the first could not be opened")
        return
    opened = []
    for depth in range(DEEP):
        found = None
        for name in ("More Like This", "Cast.*", "Extras"):
            if pages.reach(name, limit=14) is not None:
                press("down", pause=1)
                found = pages.look().focus
                if found is not None and found.height > 150:
                    break
                found = None
        if found is None:
            bench.skip(f"{depth + 1} deep", "no card to open was found")
            break
        opened.append((found.tag, found.says_all()[:30]))
        press("ok", pause=5)
        bench.did(f"{depth + 1} deep")
    for depth, (tag, words) in reversed(list(enumerate(opened, 1))):
        for _ in range(3):
            press("back", pause=2)
            at = pages.look().focus
            if at is not None and at.says_all()[:30] == words:
                break
        else:
            bench.find(f"Back from {depth} deep", f"the remote isn't on {words or tag} again; it is on "
                       f"{at.name() if at else 'nothing'}", area="finding the way", key="deep")
            return
    bench.alive("Films from one another")


def run(bench):
    places.ready(bench)
    everywhere(bench)
    deeper_and_back(bench)
    time.sleep(1)
