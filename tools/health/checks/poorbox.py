"""Check 43: a television with little memory left, a nearly full disk, and a slow processor.

Three bad days, one after the other. Something else takes the memory and Android asks the app to be modest; the disk is
filled until a few megabytes are left, and then none; the processor is kept busy by others. On each the app is used as
always: its pages, a film, a setting, a scan. It may be slow. It may not crash, freeze, lose a setting or its library,
and once the day is over everything must be as it was.
"""
import subprocess
import time

import bench as benches
import remote
from remote import ask, press, shell

BIG = "/data/local/tmp/supernova-full"
PAGES = ("movies", "tv", "network", "settings", "search", "home")


def answers(limit):
    """Whether the television itself still does what it is asked."""
    try:
        return shell("echo here", timeout=limit).strip() == "here"
    except subprocess.TimeoutExpired:
        return False


class PoorBox:
    def __init__(self, bench):
        self.bench = bench
        self.before = ask("library").get("videos", 0)

    def used(self, where, film=True):
        """An ordinary quarter of an hour, in two minutes."""
        self.bench.home()
        for place in PAGES:
            self.bench.did(f"{where}: {place}")
            self.bench.walk.place(place)
            press("down", "down", "up", pause=0.7)
            if not self.bench.alive(f"{where}, {place}"):
                return
        if film:
            self.bench.did(f"{where}: a film")
            self.bench.home()
            if not self.bench.film(wait=12):
                self.bench.find(where, "no film plays", area="player", key="poor|film|" + where,
                                emulator="it has no chip for films" if "slow" in where else "")
            self.bench.out_of_player()
        self.bench.alive(where)

    def setting(self, where):
        """A setting changed now is still changed after the app has ended."""
        self.bench.did(f"{where}: a setting is kept")
        ask("pref", name="supernova_health_mark", kind="words", value=where)
        time.sleep(2)
        self.bench.restart()
        return benches.prefs().get("supernova_health_mark") == where

    def memory(self):
        where = "Little memory"
        free = int((shell("grep MemAvailable /proc/meminfo").split() or ["", "0"])[1] or 0) // 1024
        take = max(0, free - 350)
        self.bench.measured["memory taken, MB"] = take
        # What is read to its end is held in memory: the cheapest way to take it
        holding = remote.begin(f"head -c {take}m /dev/zero | tail -c {take}m | sleep 420")
        try:
            time.sleep(40)
            self.little(where)
        finally:
            holding.kill()

    def little(self, where):
        """The app used while little memory is left."""
        if not answers(60):
            self.bench.skip(where, "the emulator itself stands still when so much of its memory is taken")
            return
        self.used(where)
        for level in ("RUNNING_LOW", "RUNNING_CRITICAL"):
            self.bench.did(f"Android says {level}")
            shell(f"am send-trim-memory {remote.APP} {level}")
            time.sleep(4)
            press("down", "up", pause=0.6)
            self.bench.alive(f"{where}, {level}")
        shell("pkill -f '[h]ead -c'; pkill tail; pkill -f '[s]leep 420'")
        time.sleep(5)

    def disk(self):
        for left in (40, 0):
            where = f"A disk with {left} MB left" if left else "A disk with nothing left"
            free = int((shell("df -k /data | tail -1").split() + ["0"] * 4)[3] or 0) // 1024
            shell(f"rm -f {BIG}; fallocate -l {max(1, free - left)}m {BIG}", timeout=300)
            if not left:
                # What Android keeps back for itself goes too
                shell(f"dd if=/dev/zero of={BIG}.more bs=64k 2> /dev/null", timeout=300)
            self.bench.measured[where] = shell("df -h /data | tail -1")
            self.used(where)
            kept = self.setting(where)
            self.bench.measured[where + ", a setting was kept"] = kept
            shell(f"rm -f {BIG} {BIG}.more")
            time.sleep(4)
            self.whole(f"After {where[0].lower() + where[1:]}")

    def whole(self, where):
        """Everything is as it was."""
        self.bench.restart()
        self.bench.did(where)
        now = ask("library").get("videos", 0)
        if now < self.before:
            self.bench.find(where, f"the library has {now} videos instead of {self.before}", area="library",
                            serious=True,
                            key="poor|library")
        if not self.setting(where):
            self.bench.find(where, "settings are no longer kept", area="settings", serious=True, key="poor|settings")

    def processor(self):
        where = "A slow processor"
        shell("for one in 1 2 3 4 5 6 7 8; do (timeout 300 sh -c 'while :; do :; done') > /dev/null 2>&1 & done")
        self.used(where)
        shell("pkill -f '[w]hile :; do'")
        time.sleep(5)


def run(bench):
    check = PoorBox(bench)
    try:
        check.processor()
        check.memory()
        check.whole("After little memory")
        check.disk()
    finally:
        shell(f"rm -f {BIG} {BIG}.more; pkill -f '[w]hile :; do'; pkill -f '[s]leep 420'")
        ask("pref", name="supernova_health_mark", kind="gone", value="")
