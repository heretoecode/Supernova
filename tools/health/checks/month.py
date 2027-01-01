"""Check 51: a month of use in a day.

Thirty days, one after another, with the television's clock moved on to each: the app is opened, a few pages are seen, a
film or two watched in part or to the end, something searched for, something marked, a film added to the folder, the set
put to sleep. Each day the robot notes how long the app takes to open, how long a page takes to settle, and how big each
of the app's folders has become. Nothing may slow down, and nothing may grow as if it will never stop.
"""
import base64
import datetime
import statistics
import time

import cinema
import places
import remote
from checks import clocks, upnext
from remote import ask, press, settled, shell

DAYS = 30
FIRST = datetime.datetime(2027, 3, 1, 19, 0, 0)
WORDS = ("the", "orch", "ferry", "kettle", "quill", "night")
ADDED = "/sdcard/Movies/Supernova/Added"
#: How much slower the last ten days may be than the first ten, and how many MB a folder may gain in a month.
SLOWER = 1.35
BIGGER = {"databases": 25, "files": 260, "shared_prefs": 1, "cache": 400, "outside": 400}


def middle(numbers):
    return statistics.median(numbers) if numbers else 0


def slower(days, name):
    """The last ten days' usual figure against the first ten's, the first day left out. Pure."""
    told = [day[name] for day in days if day.get(name)]
    if len(told) < 15:
        return 1
    return round(middle(told[-10:]) / max(1, middle(told[1:11])), 2)


def growth(days, folder):
    """MB a folder gained, and whether it still gained in the last ten days. Pure."""
    sizes = [day["folders"].get(folder, 0) / 1024 for day in days if day.get("folders")]
    if len(sizes) < 15:
        return 0, False
    return round(sizes[-1] - sizes[0], 1), sizes[-1] - sizes[-11] > 0.2 * max(1, sizes[-11] - sizes[0])


class Month:
    def __init__(self, bench):
        self.bench = bench
        self.days = []
        self.known = upnext.names()

    def page(self, place):
        """ms until a page stands still."""
        self.bench.walk.place(place)
        return round(settled()[1] * 1000)

    def watched(self, number):
        for name in self.bench.chance.sample(["Orchard", "Lighthouse", "Ferry", "Almanac", "Telescope"], 2):
            self.bench.home()
            if not self.bench.film(name):
                continue
            length = cinema.told().get("of", 0)
            share = self.bench.chance.choice((0.2, 0.5, 0.97))
            cinema.choose("place", int(length * share))
            time.sleep(6)
            self.bench.out_of_player()
            self.bench.did(f"day {number}: a film to {share:.0%}")

    def one(self, number):
        when = FIRST + datetime.timedelta(days=number)
        press("sleep", pause=2)
        clocks.set_clock(when.strftime("%Y-%m-%d %H:%M:%S"), "UTC")
        press("wake", pause=2)
        day = {"opens_ms": self.bench.restart()}
        day["movies_ms"], day["tv_ms"] = self.page("movies"), self.page("tv")
        self.watched(number)
        self.bench.home()
        self.bench.walk.place("search")
        ask("type", words=base64.b64encode(self.bench.chance.choice(WORDS).encode()).decode())
        time.sleep(3)
        places.leave(self.bench)
        shell(f"mkdir -p {ADDED} && cp \"$(ls /sdcard/Movies/Supernova/Films/*/*.mkv | head -1)\" "
              f"'{ADDED}/Day {number + 1} Of The Month (20{number % 20:02d}).mkv'")
        ask("setup", roots="file:///storage/emulated/0/Movies/Supernova")
        ask("pref", name="supernova_health_mark", kind="words", value=str(number))
        if number % 7 == 6:
            ask("backup")
        time.sleep(20)
        use = remote.job("use", limit=60)
        day["folders"] = use.get("folders", {})
        self.days.append(day)
        self.bench.did(f"day {number + 1}")
        self.bench.alive(f"Day {number + 1} of a month")

    def judge(self):
        self.bench.measured["each day"] = self.days
        for name, words in (("opens_ms", "opening the app"), ("movies_ms", "Movies"), ("tv_ms", "TV Shows")):
            times = slower(self.days, name)
            self.bench.measured[f"{words}, last ten days against the first"] = times
            if times > SLOWER:
                self.bench.find("A month of use", f"{words} takes {times} times as long at the end", area="diagnostics",
                                evidence={"ms by day": [day.get(name) for day in self.days]})
        for folder in sorted({name for day in self.days for name in day["folders"]}):
            gained, still = growth(self.days, folder)
            self.bench.measured[f"{folder} gained, MB"] = gained
            if still and gained > BIGGER.get(folder, 20):
                self.bench.find("A month of use", f"the folder {folder} gained {gained} MB and was still growing",
                                area="diagnostics",
                                evidence={"KB by day": [day["folders"].get(folder) for day in self.days]})


def run(bench):
    check = Month(bench)
    try:
        for number in range(DAYS):
            check.one(number)
        check.judge()
    finally:
        shell(f"rm -rf {ADDED}; settings put global auto_time 1; settings put global auto_time_zone 1")
        ask("pref", name="supernova_health_mark", kind="gone", value="")
