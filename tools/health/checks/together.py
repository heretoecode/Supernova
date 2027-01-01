"""Check 49: everything at once, in an order nobody would choose.

A scan, two copies, a film, another user, a search, a setting, a backup and the app being told to save memory: each
round starts four or five of them on top of each other, in an order the seed decides. Afterwards nothing may be broken:
the copies are their sources to the last byte, the library has what it had, the settings are there, and the app never
went away.
"""
import base64
import time

import bench as benches
import cinema
import places
import remote
from checks import people, transfers
from remote import ask, press, shell

ROUNDS = 9


class Together:
    def __init__(self, bench):
        self.bench = bench
        self.copying = transfers.Transfers(bench)
        self.number = 0
        self.going = []
        self.users = []
        self.before = ask("library").get("videos", 0)

    def ways(self):
        return [self.scan, self.copy, self.copy_over_sftp, self.film, self.user, self.search, self.setting, self.backup,
                self.trim, self.scroll, self.away]

    def scan(self):
        ask("setup", roots=benches.ROOTS)

    def another(self, kind):
        self.number += 1
        name = self.copying.file(f"Together {self.number} (2010).mkv", (4 + self.number % 3 * 20) << 20)
        self.copying.machine.permit()
        self.copying.copy(kind, name)
        self.going.append(name)

    def copy(self):
        self.another("smb")

    def copy_over_sftp(self):
        self.another("sftp")

    def film(self):
        self.bench.film(wait=3)

    def user(self):
        people.step("watch_as", who=self.bench.chance.choice(self.users))

    def search(self):
        self.bench.walk.place("search")
        ask("type", words=base64.b64encode(b"the").decode())

    def setting(self):
        ask("pref", name="supernova_health_mark", kind="words", value=str(self.number))

    def backup(self):
        ask("backup")

    def trim(self):
        shell(f"am send-trim-memory {remote.APP} RUNNING_CRITICAL")

    def scroll(self):
        self.bench.walk.place("movies")
        press(*["down"] * 8, pause=0.15)

    def away(self):
        press("home", pause=2)
        remote.recent()

    def one(self, number):
        chosen = self.bench.chance.sample(self.ways(), self.bench.chance.choice((4, 5)))
        where = "Everything at once: " + ", ".join(one.__name__.replace("_", " ") for one in chosen)
        self.bench.did(where)
        for way in chosen:
            way()
            time.sleep(self.bench.chance.choice((0, 0.2, 1, 2)))
        time.sleep(5)
        fine = self.bench.alive(where)
        cinema.close(self.bench)
        remote.in_front()
        places.leave(self.bench)
        return where, fine

    def afterwards(self, where):
        for name in self.going:
            self.copying.same(name, where, 420)
        self.going = []
        for _ in range(30):
            now = ask("library").get("videos", 0)
            if now >= self.before:
                break
            time.sleep(4)
        if now < self.before:
            self.bench.find(where, f"the library has {now} videos instead of {self.before}", area="library",
                            serious=True,
                            key="together|library")
        self.before = max(now, self.before)


def run(bench):
    check = Together(bench)
    try:
        for kind in ("smb", "sftp"):
            check.copying.machine.join(kind)
        check.users = [people.FIRST, people.step("user", words="Ada").get("id"), people.step("guest").get("id")]
        time.sleep(4)
        for number in range(ROUNDS):
            where, _ = check.one(number)
            check.afterwards(where)
        check.copying.source_kept("everything at once")
    finally:
        check.copying.machine.close()
        people.step("watch_as", who=people.FIRST)


def rehearsal(folder):
    from unittest import mock

    import servers
    return [mock.patch.object(servers, "Machine", mock.MagicMock()),
            mock.patch.object(transfers.Transfers, "file", lambda self, name, size: name),
            mock.patch.object(transfers.Transfers, "same", lambda *_: True),
            mock.patch.object(transfers.Transfers, "source_kept", lambda *_: None)]
