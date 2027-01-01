"""Check 37: the database.

The library's database as each older version laid it out (36 to today's), with a film half watched in it, is put in
place of the app's own; the app must climb to today's layout, keep the film and its place, and find the rest again.
Then today's is damaged in five ways, and the app must still start and get its library back. At last the app is killed
over and over while it saves, and SQLite must find nothing wrong.
"""
import re
import time
from pathlib import Path

import media
import remote
from remote import ask, shell

FILM = "/storage/emulated/0/Movies/Samples/An Old Friend (1999).mkv"
FOLDER = "databases"
TODAY, BEFORE = "media-v64.db", "media.db"
FIRST = 36
PLACE = 4444
KILLS = 12


def today():
    """Today's version, from the library's own code when it lies beside this, else as the app says."""
    return int(re.search(r"version (\d+)", remote.job("check", limit=120).get(TODAY, "version 67")).group(1))


def own(command):
    return shell(f"run-as {remote.APP} sh -c '{command}'", timeout=120)


def stop():
    shell(f"am force-stop {remote.APP}")
    time.sleep(1.5)


def judged(told, version):
    """What is wrong with the film after the climb, or "". Pure."""
    if told.get("version") != version:
        return f"the database is at version {told.get('version')}; today's is {version}"
    if told.get("rows") != 1:
        return f"the film is in it {told.get('rows')} times"
    if told.get("place") != PLACE:
        return f"the film's place was {PLACE} and is {told.get('place')}"
    return ""


class Databases:
    def __init__(self, bench):
        self.bench = bench
        self.version = today()

    def climb(self, version):
        where = f"From database {version}"
        self.bench.did(where)
        if ask("old_database", version=version, film=FILM).get("version") != version:
            self.bench.skip(where, "the app's own steps don't make this one")
            return
        stop()
        name = TODAY if version >= 64 else BEFORE
        own(f"cd {FOLDER} && rm -f {TODAY}* {BEFORE}* && mv health-old.db {name} && rm -f health-old.db-*")
        self.starts(where)
        wrong = judged(ask("old_film", film=FILM), self.version)
        if wrong:
            self.bench.find(where, wrong, area="library", serious=True, key="climb|" + wrong[:30])
        self.sound(where)

    def starts(self, where):
        """The app comes up and stays up."""
        remote.shell("logcat -c")
        self.bench.restart()
        time.sleep(4)
        self.bench.alive(where)

    def sound(self, where):
        for name, said in remote.job("check", limit=120).items():
            if isinstance(said, str) and "version" in said and not (said.startswith("ok") and said.endswith("ok")):
                self.bench.find(where, f"{name} isn't sound: {said[:200]}", area="library", serious=True)

    def refilled(self, where):
        """The whole library is there again after a scan."""
        for turn in ("by itself", "after another start"):
            try:
                self.bench.library()
            except SystemExit as waited:
                self.bench.find(f"{where}, {turn}", f"the library doesn't come back: {waited}", area="library",
                                serious=True, key="refilled|" + turn)
                self.bench.restart()
                continue
            return
        self.bench.fresh()

    def damage(self):
        size = f"$(stat -c %s {TODAY})"
        ways = {"its first page gone": f"dd if=/dev/zero of={TODAY} bs=4096 count=1 conv=notrunc",
                "cut in half": f"truncate -s $(( {size} / 2 )) {TODAY}",
                "noise in the middle": f"dd if=/dev/urandom of={TODAY} bs=4096 seek=$(( {size} / 8192 )) count=8 "
                                       "conv=notrunc",
                "empty": f"truncate -s 0 {TODAY}", "gone": f"rm -f {TODAY}"}
        for called, how in ways.items():
            where = f"The database damaged, {called}"
            self.bench.did(where)
            stop()
            own(f"cd {FOLDER} && rm -f {TODAY}-wal {TODAY}-shm {TODAY}-journal && {how} 2>/dev/null")
            self.starts(where)
            self.refilled(where)
            self.sound(where)

    def killed(self):
        """In the middle of a scan, which writes all the time."""
        self.bench.fresh(library=False)
        for number in range(KILLS):
            ask("setup", roots="file:///storage/emulated/0/Movies/Supernova")
            time.sleep(0.5 + self.bench.chance.random() * 6)
            shell("kill -9 " + " ".join(remote.alive()))
            time.sleep(1)
            where = "Killed while saving"
            self.bench.did(f"{where}, number {number + 1}")
            self.starts(where)
            self.sound(where)
        self.refilled("Killed while saving, and then left alone")


def run(bench):
    film = Path(bench.folder) / Path(FILM).name
    media.make(media.Sample(film.stem, media.H264, size=(320, 180), seconds=8), bench.folder)
    media.push(film)
    check = Databases(bench)
    try:
        for version in range(FIRST, check.version + 1):
            check.climb(version)
        bench.fresh()
        check.damage()
        check.killed()
    finally:
        media.clear()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]
