"""Check 23: the player's panels, and the screensaver.

Every panel of the player and every list it opens, opened and closed again while a film plays: the film goes on behind
it, Back closes the top one only and brings the remote back to its row, and afterwards the controls go by themselves.
Then Android's own clock for the screensaver is set to half a minute: none may come while a film plays, with a panel
open or without; one must come when the film has been paused for long, and a key must bring the film back, paused, where
it was.
"""
import time

import cinema
import page as pages
import remote
from remote import APP, press, shell

DREAM = APP + "/com.archos.mediacenter.video.leanback.screensaver.SupernovaDream"
SOON = 30
TABS = 5


def wakefulness():
    """Awake, Dreaming, Dozing or Asleep."""
    return shell("dumpsys power | grep -m1 mWakefulness=").partition("=")[2].strip()


def dreams(seconds):
    """Whether the screensaver is there within so many seconds."""
    ended = time.time() + seconds
    while time.time() < ended:
        if wakefulness() == "Dreaming":
            return True
        time.sleep(1)
    return wakefulness() == "Dreaming"


def dream():
    """Supernova's screensaver, started now: how it was done, or nothing. A television's Android lacks the door that a
    phone has for it, so Android's own dream service is asked next, and last of all the remote is left alone."""
    for name, value in (("enabled", 1), ("components", DREAM), ("activate_on_sleep", 1)):
        shell(f"settings put secure screensaver_{name} {value}")
    for how, command in (("the system's door", "am start -n com.android.systemui/.Somnambulator"),
                         ("the dream service", "service call dreams 1")):
        shell(command)
        if dreams(6):
            return how
    before = shell("settings get system screen_off_timeout").strip()
    shell("settings put secure sleep_timeout -1; settings put system screen_off_timeout 10000; svc power stayon false")
    try:
        return "left alone" if dreams(75) else ""
    finally:
        shell(f"settings put system screen_off_timeout {before if before.isdigit() else 1800000}")
        shell("svc power stayon true")


class Panels:
    def __init__(self, bench):
        self.bench = bench

    def panel(self):
        """Playback Settings, as the Menu key or the controls' button opens it."""
        before = len(pages.look().windows)
        press("menu", pause=1.5)
        if len(pages.look().windows) > before or pages.look().find(r"playback\.tab:.*"):
            return True
        press("ok", pause=1)
        if pages.reach(r"(Playback )?[Ss]ettings", limit=10) is not None:
            press("ok", pause=1.5)
        return bool(pages.look().find(r"playback\.tab:.*"))

    def rows(self):
        """Each row of every tab opened, and its list closed again."""
        if not self.panel():
            self.bench.find("The player", "Playback Settings never opens", area="player", serious=True)
            return
        tabs = [view.tag for view in pages.look().all(r"playback\.tab:.*")]
        self.bench.measured["tabs"] = tabs
        for tab in tabs[:TABS]:
            if pages.reach(tab, searching="up") is None:
                self.bench.find(f"Playback Settings › {tab}", "it was not reached", area="finding the way")
                continue
            press("down", pause=0.5)
            tried = set()
            for _ in range(24):
                at = pages.look().focus
                if at is None or (at.tag, at.box) in tried:
                    break
                tried.add((at.tag, at.box))
                self.row(f"Playback Settings › {tab.partition(':')[2]} › {at.says_all()[:40]}", at)
                press("down", pause=0.4)

    def row(self, where, row):
        before, place = len(pages.look().windows), cinema.told().get("at", 0)
        press("ok", pause=1.2)
        if remote.front()[1] != "PlayerActivity":
            self.bench.find(where, f"it opened {remote.front()[1]}", area="player")
            self.bench.film()
            self.panel()
            return
        opened = len(pages.look().windows) > before
        self.bench.did(where + (", its list" if opened else ""))
        if opened:
            press("back", pause=1.2)
            page = pages.look()
            if len(page.windows) != before:
                self.bench.find(where, f"Back left {len(page.windows) - before} more windows than before",
                                area="player")
            elif page.focus is None or abs(page.focus.top - row.top) > 90:
                self.bench.find(where, "Back doesn't bring the remote to its row; it is on "
                                f"{page.focus.name() if page.focus else 'nothing'}", area="finding the way")
        now = cinema.told()
        if now.get("state") == "playing" and now.get("at", 0) <= place:
            self.bench.find(where, "the film stood still meanwhile", area="player")
        self.bench.alive(where)

    def closes(self):
        """Back closes the panel, the controls go, and the film is still there."""
        self.bench.did("Out of the panels")
        for _ in range(3):
            if len(pages.look().windows) <= 1 and not pages.look().find(r"playback\.tab:.*"):
                break
            press("back", pause=1.2)
        if remote.front()[1] != "PlayerActivity":
            self.bench.find("Playback Settings", "Back left the film together with the panel", area="player")
            return
        time.sleep(cinema.CONTROLS + 3)
        left = pages.look().texts()
        if len(left) > 2:
            self.bench.find("The player", "the controls don't go by themselves: " + " | ".join(left)[:200],
                            area="player")


class Saver:
    def __init__(self, bench):
        self.bench = bench
        self.before = {}

    def soon(self):
        for space, name, value in (("system", "screen_off_timeout", SOON * 1000), ("secure", "screensaver_enabled", 1),
                                   ("secure", "screensaver_activate_on_sleep", 1),
                                   ("secure", "screensaver_components", DREAM), ("secure", "sleep_timeout", -1)):
            self.before[(space, name)] = shell(f"settings get {space} {name}").strip()
            shell(f"settings put {space} {name} {value}")
        shell("svc power stayon false")

    def as_it_was(self):
        for (space, name), value in self.before.items():
            shell(f"settings delete {space} {name}" if value in ("null",
                                                                 "") else f"settings put {space} {name} {value}")
        press("wake", pause=1)

    def never(self, where):
        """Nothing is pressed for three times as long as Android waits."""
        self.bench.did(where)
        ended = time.time() + SOON * 3
        while time.time() < ended:
            if cinema.told().get("at", 0) > 60_000:
                # The film is no longer than this wait: back to its beginning
                cinema.choose("place", 1000)
            now = wakefulness()
            if now and now != "Awake" and cinema.told().get("state") == "playing":
                self.bench.find(where, f"the television is {now} while the film plays", area="player", serious=True,
                                key="saver in play")
                press("wake", pause=2)
                return
            time.sleep(5)

    def comes(self):
        where = "A film paused for long"
        self.bench.did(where)
        press("play", pause=2)
        place = cinema.told().get("at", 0)
        ended = time.time() + 900
        while time.time() < ended and wakefulness() in ("Awake", ""):
            time.sleep(10)
        took = round(900 - (ended - time.time()))
        self.bench.measured["s paused until the screensaver"] = took
        if wakefulness() in ("Awake", ""):
            self.bench.find(where, "after 15 minutes no screensaver has come", area="player")
            return
        time.sleep(10)
        press("wake", "right", pause=3)
        now = cinema.told()
        if remote.front()[1] != "PlayerActivity" or abs(now.get("at", -99999) - place) > 11000:
            self.bench.find(where, f"after the screensaver the film isn't where it was: {place} ms, now "
                            f"{now.get('at')} ms, {remote.front()[1]} in front", area="player")
        if now.get("state") == "playing":
            self.bench.find(where, "the film plays again by itself after the screensaver", area="player")
        self.bench.alive(where)


def run(bench):
    if not bench.film():
        bench.find("The player", "no film plays", area="player", serious=True)
        bench.skip("the player's panels", "no film plays")
        return
    check = Panels(bench)
    check.rows()
    check.closes()
    bench.out_of_player()
    saver = Saver(bench)
    saver.soon()
    try:
        if bench.film("Ferry"):
            cinema.choose("place", 1000)
            saver.never("A film playing")
            check.panel()
            saver.never("A film playing behind the panel")
            press("back", "back", pause=1)
        if remote.front()[1] != "PlayerActivity":
            bench.film("Lighthouse")
        saver.comes()
    finally:
        saver.as_it_was()
    bench.out_of_player()
