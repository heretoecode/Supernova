"""Check 63: the television put to sleep and woken.

In the middle of a film, for a few seconds and for minutes, twice quickly, with a panel open, while it is paused, while
it is still opening: it must pause, keep its place, and wait there on waking, never playing to an empty room or with the
sound on alone. Then on each page: what stood there stands there again, with the remote where it was.
"""
import time

import cinema
import page as pages
import remote
from checks import panels
from remote import press, shell

#: (what, seconds asleep)
NAPS = [("for a moment", 4), ("for two minutes", 120), ("for ten minutes", 600)]
#: ms the place may differ on waking: pausing takes a moment.
NEAR = 6000


def sounding():
    """Whether something of the app still makes sound, as Android's own list says."""
    running = (remote.alive() or ["none"])[0]
    return [line.strip() for line in shell("dumpsys audio | grep 'AudioPlaybackConfiguration'").splitlines()
            if f"/{running} " in line and "state:started" in line]


class Standby:
    def __init__(self, bench):
        self.bench = bench

    def asleep(self, where, seconds, film=True):
        press("sleep", pause=4)
        if panels.wakefulness() == "Awake":
            self.bench.skip(where, "the emulator wouldn't sleep")
            return False
        if film and cinema.told().get("state") == "playing":
            self.bench.find(where, "the film plays on while the television sleeps", area="player", serious=True,
                            key="standby|plays on")
        if film and sounding():
            self.bench.find(where, "its sound goes on while the television sleeps", area="player", key="standby|sound")
        time.sleep(seconds)
        press("wake", pause=4)
        return True

    def film(self, called, seconds, before=()):
        where = f"Standby {called}"
        if remote.front()[1] != "PlayerActivity" and not self.bench.film():
            self.bench.find(where, "no film plays", area="player")
            return
        cinema.choose("place", 25_000)
        time.sleep(3)
        press(*before, pause=1.5)
        at = cinema.told().get("at", 0)
        self.bench.did(where)
        if not self.asleep(where, seconds):
            return
        now = cinema.told()
        if remote.front()[1] != "PlayerActivity":
            self.bench.find(where, f"on waking {remote.front()[1] or 'nothing of the app'} is in front, not the film",
                            area="player", key="standby|gone")
            remote.recent()
            return
        if now.get("state") == "playing":
            self.bench.find(where, "the film goes on by itself on waking", area="player", key="standby|by itself")
        if abs(now.get("at", -99_999) - at) > NEAR:
            self.bench.find(where, f"the film stood at {at} ms, and stands at {now.get('at')} ms", area="player",
                            key="standby|place")
        # Whatever stood open is closed first; then Play must play
        for _ in before:
            press("back", pause=1)
        if remote.front()[1] == "PlayerActivity" and cinema.told().get("state") != "playing":
            press("play", pause=4)
            if cinema.told().get("state") != "playing":
                self.bench.find(where, "Play does nothing after waking", area="player", serious=True,
                                key="standby|play")
        self.bench.alive(where)

    def while_opening(self):
        where = "Standby while a film opens"
        self.bench.out_of_player()
        self.bench.home()
        self.bench.did(where)
        remote.ask("open", words="Ferry")
        time.sleep(4)
        press("ok", pause=0.3)
        self.asleep(where, 15)
        time.sleep(4)
        if cinema.told().get("state") == "playing" and panels.wakefulness() != "Awake":
            self.bench.find(where, "it plays to a dark screen", area="player")
        self.bench.alive(where)
        self.bench.out_of_player()

    def page(self, place):
        where = f"Standby on {place}"
        self.bench.home()
        self.bench.walk.place(place)
        press("down", "down", "right", pause=0.7)
        before = pages.look()
        self.bench.did(where)
        if not self.asleep(where, 20, film=False):
            return
        after = pages.look()
        was, now = before.focus, after.focus
        if remote.front()[0] != remote.APP:
            self.bench.find(where, "on waking the app isn't in front", area="finding the way", key="standby|front")
        elif was and (now is None or (now.tag, now.box) != (was.tag, was.box)):
            self.bench.find(where, f"the remote was on {was.name()}, and is on {now.name() if now else 'nothing'}",
                            area="finding the way", key="standby|focus|" + place)
        self.bench.alive(where)


def run(bench):
    check = Standby(bench)
    for called, seconds in NAPS:
        check.film("mid-film " + called, seconds)
    check.film("mid-film, twice quickly", 1)
    check.film("mid-film, twice quickly, again", 1)
    check.film("with the panel open", 15, ("menu",))
    press("play", pause=1)
    check.film("with the film paused", 30, ("play",) if cinema.told().get("state") == "playing" else ())
    check.while_opening()
    for place in ("home", "movies", "tv", "network", "settings", "search"):
        check.page(place)
