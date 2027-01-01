"""Check 48: after the television has restarted.

It is started again in earnest. The app must not push itself in front, and nothing of it may work on without need: what
it has asked Android to do later is listed, its processor time is measured while nobody uses it, in front and in the
background. Everything is still there. Then the network goes and comes back a few times, on each page and during a copy.
"""
import re
import time

import bench as benches
import remote
import servers
from checks import transfers
from remote import adb, ask, press, shell

#: Per cent of one core the app may use while nobody touches it.
IDLE = {"in front, on Settings": 4.0, "in the background": 1.5}
QUIET_S = 240


def booted(limit=300):
    """Android is up again."""
    adb("wait-for-device", timeout=limit)
    until = time.time() + limit
    while time.time() < until:
        if shell("getprop sys.boot_completed") == "1":
            time.sleep(25)
            return True
        time.sleep(3)
    return False


def ticks():
    """The processor time the app has used since it started, in s; None when it isn't running."""
    running = remote.alive()
    if not running:
        return None
    told = shell(f"cat /proc/{running[0]}/stat").rpartition(")")[2].split()
    return (int(told[11]) + int(told[12])) / 100 if len(told) > 12 else None


def planned(text):
    """The jobs Android keeps for the app: [(name, every how many minutes or None)] of dumpsys jobscheduler. Pure."""
    found = []
    for block in re.split(r"(?m)^  JOB ", text)[1:]:
        if remote.APP not in block:
            continue
        service = re.search(re.escape(remote.APP) + r"/\.?([\w.$]+)", block)
        every = re.search(r"PERIODIC: interval=\+?(?:(\d+)d)?(?:(\d+)h)?(?:(\d+)m)?", block)
        minutes = sum(int(part or 0) * times for part, times in zip(every.groups(), (1440, 60, 1))) if every else None
        found.append((service[1].rpartition(".")[2] if service else "?", minutes))
    return found


class Restarted:
    def __init__(self, bench):
        self.bench = bench

    def restart(self):
        before = {"videos": ask("library").get("videos"), "settings": len(benches.prefs())}
        where = "After a restart"
        self.bench.did(where)
        adb("reboot")
        time.sleep(15)
        if not booted():
            raise SystemExit("The emulator never came back from its restart")
        adb("root")
        adb("wait-for-device", timeout=120)
        if remote.front()[0] == remote.APP:
            self.bench.find(where, "the app is in front by itself", area="settings")
        running = bool(remote.alive())
        self.bench.measured["the app runs after a restart, unasked"] = running
        if running:
            began = ticks()
            time.sleep(60)
            used = (ticks() or 0) - (began or 0)
            self.bench.measured["processor time in its first idle minute, s"] = round(used, 1)
            if used > 15:
                self.bench.find(where, f"the app works for {used:.0f} s of the first minute, before anyone opens it",
                                area="diagnostics")
        jobs = planned(shell(f"dumpsys jobscheduler {remote.APP}", timeout=60))
        self.bench.measured["work left with Android"] = [f"{name}, every {every} minutes" if every else name
                                                         for name, every in jobs]
        if len(jobs) != len({name for name, _ in jobs}):
            self.bench.find(where,
                            "the same work stands twice with Android: " + ", ".join(sorted(name for name, _ in jobs)),
                            area="diagnostics")
        self.bench.restart()
        after = {"videos": ask("library").get("videos"), "settings": len(benches.prefs())}
        if (after["videos"] or 0) < (before["videos"] or 0):
            self.bench.find(where, f"the library has {after['videos']} videos instead of {before['videos']}",
                            area="library",
                            serious=True)
        if after["settings"] < before["settings"] - 3:
            self.bench.find(where, f"{before['settings'] - after['settings']} settings have gone", area="settings",
                            serious=True)

    def idle(self):
        """Nobody does anything: then neither should the app."""
        for where, most in IDLE.items():
            self.bench.did("Idle " + where)
            self.bench.home()
            self.bench.walk.place("settings")
            if "background" in where:
                press("home", pause=3)
            time.sleep(60)
            began = ticks()
            time.sleep(QUIET_S)
            ended = ticks()
            if began is None or ended is None:
                continue
            busy = round(100 * (ended - began) / QUIET_S, 1)
            self.bench.measured["busy while idle " + where + ", %"] = busy
            if busy > most:
                self.bench.find("Idle " + where, f"the app uses {busy} % of a core while nothing happens",
                                area="diagnostics")
        locks = shell("dumpsys power | grep -A30 'Wake Locks'").splitlines()
        held = [line.strip() for line in locks if "upernova" in line]
        if held:
            self.bench.find("Idle in the background", "it keeps the television awake: " + held[0][:200],
                            area="diagnostics")

    def network(self, on):
        for what in ("wifi", "data"):
            shell(f"svc {what} {'enable' if on else 'disable'}")
        time.sleep(4)

    def dropping(self):
        """The network goes and comes on each page."""
        for place in ("home", "movies", "search", "network", "settings"):
            where = f"The network drops on {place}"
            self.bench.did(where)
            self.bench.home()
            self.bench.walk.place(place)
            for _ in range(2):
                self.network(False)
                press("down", "down", "up", pause=0.5)
                self.network(True)
            self.bench.alive(where)
        copying = transfers.Transfers(self.bench)
        try:
            copying.machine.join("smb")
            name = copying.file("Dropped And Picked Up (2009).mkv", 40 << 20)
            copying.machine.permit()
            copying.copy("smb", name)
            time.sleep(1)
            self.network(False)
            time.sleep(20)
            self.network(True)
            copying.same(name, "the network dropping mid-copy", 420)
        finally:
            copying.machine.close()


def run(bench):
    check = Restarted(bench)
    try:
        check.restart()
        check.idle()
        check.dropping()
    finally:
        check.network(True)


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    machine = mock.patch.object(servers, "Machine", mock.MagicMock())
    return [mock.patch.object(here, "booted", lambda: True), machine,
            mock.patch.object(transfers.Transfers, "file", lambda self, name, size: name),
            mock.patch.object(transfers.Transfers, "same", lambda *_: True)]
