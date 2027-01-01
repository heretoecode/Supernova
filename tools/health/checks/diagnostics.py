"""Check 68: the diagnostics report.

After a walk through the app with things going wrong on purpose, the report is saved as the owner saves it. It must come
in good time, be a sound zip of a sensible size, have something in each of its files, and hold nothing private: no
address of a server, no e-mail address, no key, nothing that was typed. The reports the app saves by itself after a
failure are made one after another, with the clock moved on between them: the old ones go, and the owner's own stay.
"""
import io
import re
import time
import zipfile

import cinema
import leaks
import media
import page as pages
import remote
from checks import clocks
from remote import adb, ask, press, shell

FOLDER = "/sdcard/Download/Supernova/Diagnostics"
ITSELF = "saved by itself"
MOST_MB, MOST_S = 60, 90
BROKEN = "A Film That Is No Film (2002).mkv"
#: What nobody would want to pass on. The words found are not repeated, only where they stood.
PRIVATE = [("an e-mail address", rb"[\w.+-]{2,}@[\w.-]+\.(com|org|net|co\.uk|io)\b"),
           ("an address inside a home", rb"\b(192\.168|10\.\d{1,3}|172\.(1[6-9]|2\d|3[01]))\.\d{1,3}\.\d{1,3}\b"),
           ("a login in an address", rb"://[^/\s:@\"']{1,40}:[^/\s@\"']{1,60}@"),
           ("a token", rb"(?i)(bearer |access_token=|refresh_token[\"':= ]{1,4})[\w.-]{16,}"),
           ("a Wi-Fi's name", rb"(?i)\bssid[\"':= ]{1,4}[\w-]{3,}")]


def listed():
    """{report's name: its size} in the folder the owner finds them in."""
    found = {}
    for line in shell(f"cd {FOLDER} 2>/dev/null && stat -c '%s %n' *.zip 2>/dev/null").splitlines():
        size, _, name = line.partition(" ")
        if size.isdigit():
            found[name] = int(size)
    return found


def private(data):
    """{(what, file in the zip)} that shouldn't be in a report. Pure."""
    found = set()
    try:
        with zipfile.ZipFile(io.BytesIO(data)) as packed:
            for name in packed.namelist():
                inside = packed.read(name)
                found |= {(what, name) for what, pattern in PRIVATE if re.search(pattern, inside)}
    except zipfile.BadZipFile:
        found.add(("no sound zip", ""))
    return found


def empty(data):
    """Files of the zip with nothing in them. Pure."""
    with zipfile.ZipFile(io.BytesIO(data)) as packed:
        return sorted(info.filename for info in packed.infolist() if not info.file_size and not info.is_dir())


class Report:
    def __init__(self, bench):
        self.bench = bench

    def trouble(self):
        """A server that isn't there, a file that is no film, a word typed in Search."""
        for what in ("user", "password"):
            self.bench.did("a made-up login, its " + what)
        ask("share", address="smbj://" + leaks.PLANTED["a server's name"] + ".example/films/",
            user=leaks.PLANTED["a user name"], password=leaks.PLANTED["a password"], name="No such server")
        noise = self.bench.folder / BROKEN
        noise.write_bytes(bytes(self.bench.chance.randrange(256) for _ in range(200_000)))
        media.push(noise)
        for place in ("movies", "tv", "network", "settings"):
            self.bench.walk.place(place)
            press("down", "down", "right", pause=0.6)

    def row(self):
        """Saved from its row in Settings."""
        where = "Save a diagnostic report"
        before = listed()
        if not self.bench.tab("settings", "settings.tab.5") or pages.reach(
                "settings.preference.export_diagnostic_report", limit=50) is None:
            self.bench.find(where, "its row can't be reached", area="diagnostics")
            return None
        began = time.time()
        press("ok", pause=1)
        self.bench.did(where)
        new = []
        said = ""
        while time.time() - began < MOST_S * 2:
            new = [name for name in listed() if name not in before]
            said = " ".join(text for text in pages.look().texts() if "saved at" in text or "Couldn't save" in text)
            if new and said:
                break
            time.sleep(3)
        took = round(time.time() - began)
        self.bench.measured["s to save a report"] = took
        if not new:
            self.bench.find(where, f"no report after {took} s; the row says “{said}”", area="diagnostics", serious=True)
            return None
        if took > MOST_S:
            self.bench.find(where, f"it takes {took} s", area="diagnostics", emulator="its disk and processor are slow")
        return new[0]

    def judge(self, name, where):
        size = listed().get(name, 0) / (1 << 20)
        self.bench.measured[where + ", MB"] = round(size, 2)
        data = adb("exec-out", f"cat '{FOLDER}/{name}'", raw=True, timeout=300)
        self.bench.did(where)
        if size > MOST_MB or not size:
            self.bench.find(where, f"it is {size:.1f} MB", area="diagnostics")
        for what, file in sorted(private(data)):
            self.bench.find(where, f"{what} stands in it" + (f", in {file}" if file else ""), area="diagnostics",
                            serious=True, key=f"report|{what}|{file}")
        for kind, inside in sorted(leaks.inside(data)):
            self.bench.find(where, f"{kind} can be read in it, in {inside}", area="diagnostics", serious=True,
                            key=f"report|{kind}|{inside}",
                            evidence={"just before it": leaks.around(data, leaks.PLANTED[kind])})
        try:
            hollow = empty(data)
        except zipfile.BadZipFile:
            return
        if hollow:
            self.bench.find(where, "files with nothing in them: " + ", ".join(hollow[:8]), area="diagnostics",
                            key="report|empty")

    def by_itself(self, day):
        """A failure, and a report that comes unasked within a few minutes."""
        clocks.set_clock(f"2027-{1 + day // 28:02d}-{1 + day % 28:02d} 12:00:00", "UTC")
        self.bench.home()
        before = {name for name in listed() if ITSELF in name}
        cinema.play(BROKEN, wait=20)
        time.sleep(5)
        press("back", "back", pause=1)
        until = time.time() + 260
        while time.time() < until:
            now = {name for name in listed() if ITSELF in name}
            if now - before:
                return now - before
            time.sleep(10)
        return set()

    def old_ones(self, own):
        where = "Reports saved by themselves"
        first = self.by_itself(0)
        self.bench.did("a report after a failure")
        if not first:
            self.bench.find(where, "none came within four minutes of a film that failed", area="diagnostics")
            return
        for name in first:
            self.judge(name, where)
        second = self.by_itself(1)
        self.bench.did("a second, a day later")
        self.bench.measured["a day later a second came"] = bool(second)
        third = self.by_itself(120)
        self.bench.did("old ones deleted four months later")
        left = listed()
        if third and any(name in left for name in first):
            self.bench.find(where, "one of four months ago is still there", area="diagnostics")
        if own and own not in left:
            self.bench.find(where, "the report the owner saved was deleted too", area="diagnostics", serious=True)
        if not third:
            self.bench.skip("old reports deleted", "no third report came to delete them")


def run(bench):
    check = Report(bench)
    try:
        check.trouble()
        name = check.row()
        if name:
            check.judge(name, "The diagnostics report")
        check.old_ones(name)
        bench.alive("The diagnostics report")
    finally:
        shell("settings put global auto_time 1; settings put global auto_time_zone 1")


def rehearsal(folder):
    import sys
    from unittest import mock
    packed = io.BytesIO()
    with zipfile.ZipFile(packed, "w") as made:
        made.writestr(zipfile.ZipInfo("report.txt"), "All is well")
    here = sys.modules[__name__]
    names = iter(range(10_000))
    real = remote.adb

    def reading(*parts, **more):
        return packed.getvalue() if parts[0] == "exec-out" and "cat '" in str(parts[1]) else real(*parts, **more)
    return [mock.patch.object(here, "listed", lambda: {f"Report {next(names)} {ITSELF}.zip": 2 << 20}),
            mock.patch.object(here, "adb", reading)]
