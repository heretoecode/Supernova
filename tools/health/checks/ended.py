"""Check 42: Android ends the app on every screen, and it comes back where it was.

Two ways, as in the 0.161.1 audit (cuts.py), but now on every place in the app: "Don't keep activities", where Android
closes a page the moment it is left, and the whole process ended while the app was away. Each time the same page must be
there again, with the remote on the same thing, no crash, and in the player the film where it stood.
"""
import time

import page as pages
import places
import remote
from remote import focus, press, settled, shell

#: What only stands over a page (a menu, a panel) may be closed when it comes back; its page may not.
OVER = ("menu", "Filters", "Sort", "Customise", "More", "watching", "Playback Settings")


def there(place):
    """What to compare: the screen in front, the app's own word for its page, and what the remote is on."""
    now, _ = settled()
    return {"screen": remote.front()[1], "page": now.get("page", ""), "focus": focus(now),
            "film": remote.playing() if place.sheet == "PLAYER" else None}


def started_anew(place, ending):
    """Home after the app was ended begins at the top bar, as on any start (HOME.md)."""
    return ending and place.name.startswith("Home")


def differs(name, before, after):
    """What isn't as it was. Pure, for its test."""
    wrong = []
    if after["screen"] != before["screen"]:
        wrong.append(f"{after['screen'] or 'nothing'} is in front instead of {before['screen']}")
    elif after["page"] != before["page"] and before["screen"] == "MainActivityLeanback":
        # On a screen of its own the app's word is that of the library behind it, which isn't there yet
        wrong.append(f"it is on {after['page']} instead of {before['page']}")
    elif after["focus"] != before["focus"] and not any(word in name for word in OVER) and not before["film"]:
        # A film's controls go by themselves after a while, and need not be up again with it
        wrong.append(f"the remote is on {after['focus']} instead of {before['focus']}")
    if before["film"] and after["film"] and before["film"][1] > 0:
        # It may have played on while nobody looked; it may not fall back
        if not -12 <= after["film"][1] - before["film"][1] <= 40:
            wrong.append(f"the film stands at {after['film'][1]} s instead of {before['film'][1]} s")
    return wrong


def away(bench, place, how, ending):
    if not place.go(bench):
        bench.find(place.name, "it could not be opened", area="finding the way", key="unreached|" + place.name)
        return
    if place.name.startswith(("Files", "Settings", "Film Details › the", "Show Details › the")):
        press("down", "down", pause=0.6)
    before = there(place)
    where = f"{place.name}, {how}"
    # Up to Android 11 nothing may come to the front within five seconds of the Home button
    press("home", pause=6)
    if ending:
        shell("am kill " + remote.APP)
        time.sleep(2)
        if remote.alive():
            bench.skip(where, "Android would not end the app")
            return
        remote.recent()
    else:
        remote.recent()
    came = remote.in_front(30)
    time.sleep(4)
    bench.did(where)
    bench.walk.started = remote.alive()
    if not came:
        bench.find(where, "it didn't come back with something under the remote", area="finding the way", serious=True,
                   key=f"back|{how}|{place.name}")
        remote.open_again()
        return
    after = there(place)
    until = time.time() + 15
    while time.time() < until and before["page"] and not after["page"]:
        # A slow machine shows the page before the app has a word for it
        time.sleep(2)
        after = there(place)
    if not started_anew(place, ending):
        for what in differs(place.name, before, after):
            bench.find(where, "after it came back " + what, area="finding the way", key=f"{how}|{place.name}")
        if place.name != places.WATCHING:
            places.judged(bench, where, pages.look())
    places.leave(bench)


def run(bench):
    places.ready(bench)
    mine = bench.share(places.all_places())
    try:
        shell("settings put global always_finish_activities 1")
        for place in mine:
            away(bench, place, "with Don't keep activities", False)
    finally:
        shell("settings put global always_finish_activities 0")
    for place in mine:
        away(bench, place, "ended while away", True)
