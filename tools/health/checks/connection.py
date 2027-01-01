"""Check 22: a slow or dropping connection while a film plays.

A film of 6 Mbit/s from a share, over a line that is made poor: too slow, cut for a moment, hung, and the server gone
and back. What is measured: how long the picture stands still, whether the ring shows meanwhile (PLAYER.md: after half a
second of standing still), whether the film goes on by itself at the same place, and, when the server stays away for
more than a minute, whether the message comes with Try again, and that Try again works.
"""
import time

import cinema
import media
import remote
import servers
from remote import press, shell

RATE = 750_000
LENGTH = 420
#: The player tries for up to a minute; the message must be there not long after.
GIVES_UP = 100


def at():
    now = cinema.told()
    return now.get("at", 0) / 1000


def ring():
    return remote.words()[1] > 0


class Connection:
    def __init__(self, bench, machine):
        self.bench = bench
        self.machine = machine
        self.line = None

    def plays(self, kind):
        self.line = self.machine.lines[kind]
        address = self.machine.address(kind, "Long.mkv")
        shell(f"am start -a android.intent.action.VIEW -d '{address}' -t video/x-matroska -n {cinema.PLAYER}")
        began = time.time()
        started = cinema.started(40)
        if not started:
            # How long then? Forty seconds is long for anyone, and for ever is another fault
            late = cinema.started(140)
            self.bench.find(f"A film over {kind.upper()} on a good line",
                            f"it starts after {time.time() - began:.0f} s" if late else "after 180 s it hasn't started",
                            area="player", key="late|" + kind, serious=not late,
                            evidence={"the page says": remote.words()[0][:8], "the player": cinema.FIRST_STEPS[-3:],
                                      "log": cinema.player_log(80)})
            started = late
        self.bench.measured.setdefault("s until a film starts, " + kind.upper(), []).append(
            round(time.time() - began, 1))
        return started

    def stood(self, seconds):
        """Watches for so long: (how long it stood still, whether the ring was seen while it did)."""
        still, ringed, last = 0.0, False, at()
        ended = time.time() + seconds
        while time.time() < ended:
            time.sleep(0.8)
            now = at()
            if now <= last + 0.05:
                still += 0.8
                ringed = ringed or ring()
            last = now
        return round(still, 1), ringed

    def goes_on(self, where, before, limit=75):
        """It plays again by itself, from about where it stood."""
        ended = time.time() + limit
        while time.time() < ended:
            first = at()
            time.sleep(1)
            if at() > first > 0 and cinema.told().get("state") == "playing":
                if first < before - 12 or first > before + 90:
                    self.bench.find(where, f"it stood at {before:.0f} s and goes on at {first:.0f} s", area="player")
                return True
        self.bench.find(where, f"{limit} s after the line is good again the film still stands at {at():.0f} s: "
                        + " | ".join(remote.words()[0])[:200], area="player", serious=True)
        return False

    def spoiled(self, kind, called, spoil, mend, seconds, stands=True):
        where = f"{called}, {kind.upper()}"
        self.bench.did(where)
        if not self.plays(kind):
            self.bench.find(where, "the film never started", area="player")
            cinema.close(self.bench)
            return
        cinema.choose("place", 30_000)
        time.sleep(8)
        before = at()
        spoil(self.line)
        still, ringed = self.stood(seconds)
        reached = at()
        mend(self.line)
        self.goes_on(where, max(before, reached))
        self.bench.measured[where] = {"stood still, s": still, "ring": ringed}
        if stands and still > 4 and not ringed:
            self.bench.find(where, f"it stood still for {still} s and no ring was shown", area="player")
        self.bench.alive(where)
        cinema.close(self.bench)

    def given_up(self, kind):
        where = f"The server away for good, {kind.upper()}"
        self.bench.did(where)
        if not self.plays(kind):
            return
        cinema.choose("place", 60_000)
        time.sleep(8)
        before = at()
        self.line.go()
        began = time.time()
        said = ""
        while time.time() - began < GIVES_UP + 60 and "Try again" not in said:
            said = " | ".join(remote.words()[0])
            time.sleep(2)
        took = round(time.time() - began)
        self.bench.measured[where] = {"s until the message": took}
        self.line.back()
        if "Try again" not in said:
            self.bench.find(where, f"no message after {took} s: {said[:200]}", area="player", serious=True)
        elif took > GIVES_UP:
            self.bench.find(where, f"the message took {took} s", area="player")
        if "Try again" in said:
            press("ok", pause=4)
            self.goes_on(where + ", Try again", before)
        self.bench.alive(where)
        cinema.close(self.bench)


def slow(speed):
    def spoil(line):
        line.speed = speed
    return spoil


def good(line):
    line.speed = 0
    line.state = line.UP


def hang(line):
    line.state = line.HANGING


def run(bench):
    share = bench.folder / "share"
    share.mkdir(exist_ok=True)
    rate = f"{RATE * 8}"
    media.make(media.Sample("Long", (*media.H264, "-b:v", rate, "-minrate", rate, "-maxrate", rate, "-bufsize", rate,
                                     "-x264-params", "nal-hrd=cbr"), size=(1280, 720), seconds=LENGTH), share)
    machine = servers.Machine(share)
    check = Connection(bench, machine)
    try:
        for kind in ("smb", "sftp"):
            machine.join(kind)
            check.spoiled(kind, "A line half as fast as the film", slow(RATE // 2), good, 60)
            check.spoiled(kind, "A line a tenth as fast", slow(RATE // 10), good, 50)
            check.spoiled(kind, "Every connection cut, and welcome again", lambda line: line.drop(), good, 20,
                          stands=False)
            check.spoiled(kind, "A line that hangs for 25 s", hang, good, 25)
            check.spoiled(kind, "The server away for 30 s", lambda line: line.go(), lambda line: line.back(), 30)
            check.given_up(kind)
    finally:
        machine.close()


def rehearsal(folder):
    from unittest import mock

    import network
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film")),
            mock.patch.object(network, "shares")]
