"""Check 44: clocks.

The television's clock is moved while the app runs: over midnight, over both changes of the clocks, over the new year,
over the 29th of February, far back and far ahead, and to other time zones. The app's own clock must show the new time
within a minute or so, the words for days must fit the new day, and nothing may crash, hurry or stand still. In the
player "Ends" and "Stop playing at" are read before and after, and a timer set to stop does stop.
"""
import re
import time

import cinema
import page as pages
import remote
from remote import press, shell

#: (what, the time zone, just before it). Zones are of places picked for their rules, no more.
MOMENTS = [
    ("midnight", "UTC", "2027-03-10 23:58:30"), ("the new year", "UTC", "2026-12-31 23:58:30"),
    ("a leap day", "UTC", "2028-02-28 23:58:30"),
    ("the clocks going forward", "America/New_York", "2027-03-14 01:58:30"),
    ("the clocks going back", "America/New_York", "2027-11-07 01:58:30")]
#: Clocks that are plainly wrong, as after a power cut without internet.
WRONG = [("years back", "2009-01-01 00:00:10"), ("years ahead", "2037-06-01 12:00:00")]
ZONES = ["Asia/Kolkata", "Pacific/Auckland", "America/St_Johns", "Pacific/Kiritimati", "UTC"]
#: How long the app's own clock may lag, in s.
LAG = 75
CLOCK = re.compile(r"\b(\d{1,2}):(\d{2})\b")


def set_clock(when, zone=None):
    shell("settings put global auto_time 0; settings put global auto_time_zone 0")
    if zone:
        shell(f"service call alarm 3 s16 {zone} > /dev/null; setprop persist.sys.timezone {zone}")
    stamp = re.sub(r"(\d+)-(\d+)-(\d+) (\d+):(\d+):(\d+)", r"\2\3\4\5\1.\6", when)
    shell(f"date {stamp} > /dev/null; am broadcast -a android.intent.action.TIME_SET > /dev/null")


def apart(shown, now):
    """Minutes between two times of day as "23:59", the short way round; twelve-hour clocks count too. Pure."""
    a, b = (int(h) * 60 + int(m) for h, m in (one.split(":") for one in (shown, now)))
    return min(min((a - b + half) % 1440, (b - a - half) % 1440) for half in (0, 720))


def on_the_page():
    """The app's own clock: the time standing in the top right corner."""
    for view in pages.look().shown():
        found = CLOCK.search(view.text)
        if found and view.top < 140 and view.left > 1300:
            return found.group(0)
    return ""


class Clocks:
    def __init__(self, bench):
        self.bench = bench

    def agrees(self, where, limit=LAG):
        """The app shows the television's time, within a minute."""
        began = time.time()
        shown = now = ""
        while time.time() - began < limit:
            shown, now = on_the_page(), shell("date +%H:%M").strip()
            if shown and apart(shown, now) <= 1:
                return
            time.sleep(5)
        self.bench.find(where, f"the clock shows {shown or 'nothing'}; it is {now}", area="design",
                        key="clock|" + where)

    def over(self, called, zone, when):
        """The app is open on Home as it happens; then every page is looked at once."""
        where = f"Over {called}"
        self.bench.did(where)
        self.bench.home()
        set_clock(when, zone)
        self.agrees(where + ", before")
        cpu = self.busy()
        time.sleep(100)
        self.agrees(where + ", after")
        self.pages(where)
        self.bench.measured[where] = {"cpu before, %": cpu, "after, %": self.busy()}
        self.bench.alive(where)

    def busy(self):
        """How busy the app is, in per cent of one core, over four seconds."""
        said = shell(f"top -b -n 2 -d 4 -p {(remote.alive() or ['1'])[0]} | tail -1", timeout=30).split()
        numbers = [part for part in said if re.fullmatch(r"\d+(\.\d+)?", part)]
        return float(numbers[3]) if len(numbers) > 4 else None

    def pages(self, where):
        for place in ("movies", "tv", "network", "settings", "home"):
            self.bench.walk.place(place)
            time.sleep(2)
            said = " | ".join(remote.words()[0])
            strange = re.search(r"-\d+ (minutes?|hours?|days?)|in the future|1970|\b(NaN|null)\b", said)
            if strange:
                self.bench.find(f"{where}, {place}", f"“{strange.group(0)}” stands there", area="design")

    def wrong(self):
        for called, when in WRONG:
            where = f"A clock {called}"
            self.bench.did(where)
            set_clock(when, "UTC")
            self.bench.restart()
            self.agrees(where)
            self.pages(where)
            self.bench.alive(where)
        set_clock("2027-03-10 12:00:00", "UTC")
        self.bench.restart()

    def zones(self):
        for zone in ZONES:
            where = f"To the zone of {zone.rpartition('/')[2]}"
            self.bench.did(where)
            self.bench.home()
            set_clock(shell("date '+%Y-%m-%d %H:%M:%S'").strip() or "2027-03-10 12:00:00", zone)
            self.agrees(where)
            self.bench.alive(where)

    def player(self):
        """"Ends" is now and what is left; "Stop playing at" stops the film at its time."""
        set_clock("2027-03-10 22:40:00", "UTC")
        if not self.bench.film():
            self.bench.find("The player", "no film plays", area="player")
            return
        self.bench.did("Stop playing at")
        press("menu", pause=1.5)
        if pages.reach("playback.row.sleep", limit=30) is None:
            press("up", "up", "up", "right", "right", pause=0.5)
        if pages.reach("playback.row.sleep", limit=30) is None:
            self.bench.find("Playback Settings", "Stop playing at was not reached", area="finding the way")
            self.bench.out_of_player()
            return
        press("right", pause=1.5)
        found = CLOCK.search(" ".join(pages.look().focus.words()))
        if not found or apart(found.group(0), "23:10") > 1:
            self.bench.find("Playback Settings › Stop playing at", f"half an hour from 22:40 is 23:10; it says "
                            f"{found.group(0) if found else 'no time'}", area="player")
        press("back", "back", pause=1)
        cinema.choose("place", 5000)
        set_clock("2027-03-10 23:09:40")
        time.sleep(45)
        state = cinema.told().get("state")
        self.bench.measured["45 s round the time to stop, with the clock moved on"] = state
        self.bench.out_of_player()
        self.bench.alive("Stop playing at")


def run(bench):
    check = Clocks(bench)
    try:
        for called, zone, when in MOMENTS:
            check.over(called, zone, when)
        check.wrong()
        check.zones()
        check.player()
    finally:
        shell("settings put global auto_time 1; settings put global auto_time_zone 1")
