"""Check 32: transfers, with every finished copy compared byte for byte with its source.

Made-up files on this machine, by Windows share and SFTP: tiny, empty, odd names, big ones. They are copied one by one
and several at once, paused, cancelled, cut off by the app's end and by the line, copied while the file changes, and
moved (the network copy goes once the copy is checked). After every step: a finished copy is the same as its source,
no half copy stands under a finished name, and nothing on the server has changed but what was to be moved.
"""
import time
from urllib.parse import quote

import remote
import servers
from remote import ask, shell

NAMES = ["Plain Film (2001).mkv", "Émile’s Café – été (2002).mkv", "50% Off & More [Extended] (2003).mkv",
         "雪の夜 (2004).mkv", "Film, with; signs+and=more (2005).mkv", "Hash #1 of the Ferry (2006).mkv",
         "A Very " + "Long " * 34 + "Name (2007).mkv", "The Night Ferry Club S01E09.mkv", "UPPER case.MKV"]
BIG = 120 << 20


class Transfers:
    def __init__(self, bench):
        self.bench = bench
        self.machine = servers.Machine(bench.out / "server")
        self.sums = {}
        self.seed = bench.seed

    def file(self, name, size):
        self.seed += 1
        made = servers.make(self.machine.folder / name, size, self.seed)
        self.sums[name] = servers.sha(made)
        return name

    def copy(self, kind, name):
        address = self.machine.address(kind)
        self.bench.did(f"copy of {name[:60]} by {kind.upper()}")
        return ask("copy", address=address + quote(name))

    def wait(self, name, limit=240):
        """Until this copy is done, or has stopped for good."""
        def settled():
            one = servers.copies().get(name)
            return one if one and one["state"] in ("FINISHED", "STOPPED", "NEEDS_OK") else None
        return servers.until(settled, limit) or servers.copies().get(name, {})

    def halfway(self, name, share=0.25, limit=120):
        def begun():
            one = servers.copies().get(name, {})
            return one if one.get("size") and one["done"] > one["size"] * share else None
        return servers.until(begun, limit, 0.5) or {}

    def same(self, name, how, limit=240):
        """The copy is finished, and is the source to the last byte."""
        one = self.wait(name, limit)
        where = f"Files › Transfers, {how}"
        if one.get("why") == "GONE" and (self.machine.folder / name).stat().st_size > 0:
            one = self.looked_again(where, name, one, limit)
        if one.get("state") != "FINISHED":
            self.bench.find(where, f"“{name[:50]}” did not finish: {one.get('state')} {one.get('why')} "
                            f"{one.get('hold')}, {one.get('done')} of {one.get('size')}", area="transfers",
                            key=f"unfinished|{how}", evidence=one)
            return False
        there = servers.on_device(one["file"])
        if there != self.sums[name]:
            self.bench.find(where, f"the copy of “{name[:50]}” is not the same as its source", area="transfers",
                            key=f"differs|{how}", serious=True, evidence=dict(one, sha=there, wanted=self.sums[name]))
            return False
        return True

    def looked_again(self, where, name, one, limit):
        """A file that stands whole on the server is said to have gone: what the app wrote of it, and a second try."""
        said = shell("logcat -d -v time | grep -iE 'smbj|sshj|sftp|transfer|RawLister' | tail -40", timeout=60)
        seen = servers.both_sides(self.machine, name)
        ask("change", id=one.get("id", ""), what="go")
        time.sleep(3)
        again = self.wait(name, limit)
        self.bench.find(where, f"“{name[:50]}” stands on the server, and the app says that it has gone; looked for "
                        f"again, it is {again.get('state')}", area="transfers", key="gone at first sight",
                        evidence=dict(one, seen=seen, log=said))
        return again

    def source_kept(self, how, but=()):
        """The server's files are what they were."""
        now = servers.sums(self.machine.folder)
        for name, summed in self.sums.items():
            if name in but:
                continue
            if now.get(name) != summed:
                self.bench.find(f"Files › Transfers, {how}", f"the server's own “{name[:50]}” "
                                + ("has gone" if name not in now else "has changed"), area="transfers",
                                key=f"source|{how}", serious=True)

    # ---- the ways of copying ----

    def one_by_one(self):
        for number, name in enumerate(NAMES):
            self.file(name, [3 << 20, 1, 5 << 20][number % 3])
        self.machine.permit()
        for kind in ("smb", "sftp"):
            self.machine.join(kind)
            time.sleep(4)
        for number, name in enumerate(list(self.sums)):
            kind = ("smb", "sftp")[number % 2]
            self.copy(kind, name)
            self.same(name, f"one file by {kind.upper()}")
        self.source_kept("one by one")
        self.nothing_in_it()

    def nothing_in_it(self):
        """A file of no bytes, such as a failed download leaves: no copy, and the app says so."""
        name = self.file("Nothing in it (2008).mkv", 0)
        self.machine.permit()
        self.copy("sftp", name)
        one = self.wait(name, 60)
        self.bench.measured["a file with nothing in it"] = f"{one.get('state')} {one.get('why')}"
        if one.get("state") != "STOPPED":
            self.bench.find("Files › Transfers, a file with nothing in it", f"it is {one.get('state')} "
                            f"{one.get('why')} {one.get('hold')}", area="transfers", evidence=one)

    def at_once(self):
        names = [self.file(f"Together {number} (2010).mkv", 25 << 20) for number in range(6)]
        self.machine.permit()
        ask("pref", name="supernova_copies_at_once", kind="words", value="3")
        ask("change", id="", what="settings")
        for number, name in enumerate(names):
            self.copy(("smb", "sftp")[number % 2], name)
        for name in names:
            self.same(name, "several at once", 400)
        self.source_kept("several at once")

    def slowed(self, speed=6_000_000):
        for line in self.machine.lines.values():
            line.speed = speed

    def big(self, name, kind="smb"):
        self.file(name, BIG)
        self.machine.permit()
        self.slowed()
        self.copy(kind, name)
        return self.halfway(name)

    def paused(self):
        name = "Paused Halfway (2011).mkv"
        one = self.big(name)
        ask("change", id=one.get("id", ""), what="pause")
        time.sleep(5)
        first = servers.copies().get(name, {})
        time.sleep(8)
        later = servers.copies().get(name, {})
        self.bench.did("pause and resume")
        if first.get("state") != "PAUSED" or later.get("done") != first.get("done"):
            self.bench.find("Files › Transfers, paused", f"it went on after Pause: {first.get('state')} at "
                            f"{first.get('done')}, then {later.get('state')} at {later.get('done')}", area="transfers")
        ask("change", id=one.get("id", ""), what="go")
        self.slowed(0)
        self.same(name, "paused and resumed")

    def cancelled(self):
        name = "Cancelled Halfway (2012).mkv"
        one = self.big(name, "sftp")
        ask("change", id=one.get("id", ""), what="cancel")
        self.slowed(0)
        # Undo has twenty seconds; what was copied goes after that
        time.sleep(40)
        ask("change", id="", what="settings")
        time.sleep(10)
        self.bench.did("cancel")
        left = shell("find /sdcard/Movies '/sdcard/TV Shows' -name '*Cancelled Halfway*' 2>/dev/null")
        hidden = shell("find /sdcard/Movies '/sdcard/TV Shows' -name '*.part*' 2>/dev/null")
        if name in servers.copies():
            self.bench.find("Files › Transfers, cancelled", "the copy is still on the list", area="transfers")
        if left.strip() or hidden.strip():
            self.bench.find("Files › Transfers, cancelled", "a minute after Cancel its piece is still on the drive: "
                            + (left + hidden).strip()[:200], area="transfers")
        self.source_kept("cancelled")

    def killed(self):
        """The app ended in the middle, three times over, and started again."""
        name = "Killed Thrice (2013).mkv"
        self.big(name)
        for share in (0.3, 0.5, 0.7):
            self.halfway(name, share)
            shell("kill -9 $(pidof " + remote.APP + ")")
            time.sleep(2)
            self.unfinished(name, "the app killed")
            self.bench.restart()
            time.sleep(5)
        self.slowed(0)
        self.same(name, "the app killed three times")
        self.source_kept("the app killed")

    def unfinished(self, name, how):
        """While it isn't done, no file may stand under its finished name."""
        found = shell(f"find /sdcard/Movies -name '{name}' -size +0c 2>/dev/null").strip()
        if found and servers.on_device(found.splitlines()[0]) != self.sums[name]:
            self.bench.find(f"Files › Transfers, {how}", f"a half copy already has the finished name “{name}”",
                            area="transfers", serious=True, key="half|" + how)

    def cut_line(self):
        """Every connection dropped, then the server away for half a minute."""
        for kind in ("smb", "sftp"):
            name = f"Line Cut by {kind.upper()} (2014).mkv"
            self.big(name, kind)
            line = self.machine.lines[kind]
            line.drop()
            self.halfway(name, 0.5)
            line.go()
            time.sleep(30)
            line.back()
            self.slowed(0)
            # The next try is at most ten minutes away; Try now is on the row
            one = servers.copies().get(name, {})
            ask("change", id=one.get("id", ""), what="go")
            self.same(name, f"the {kind.upper()} server away for a while", 700)

    def changing(self):
        """The file on the server is replaced while it is copied: the copy is all old or all new, never half of each."""
        name = "Replaced Meanwhile (2015).mkv"
        self.big(name)
        old = self.sums[name]
        self.file(name, BIG - 12345)
        self.machine.permit()
        self.slowed(0)
        self.bench.did("the source replaced during the copy")
        one = self.wait(name, 400)
        if one.get("state") == "FINISHED" and servers.on_device(one["file"]) not in (old, self.sums[name]):
            self.bench.find("Files › Transfers, the source replaced meanwhile", "the copy is neither the old file nor "
                            "the new one", area="transfers", serious=True, evidence=one)

    def moved(self):
        """Remove the network copy: it goes, but only once a whole copy is here."""
        ask("pref", name="supernova_copy_remove_source", kind="switch", value="true")
        ask("change", id="", what="settings")
        name = "Moved Here (2016).mkv"
        one = self.big(name)
        if not (self.machine.folder / name).exists():
            self.bench.find("Files › Transfers, move", "the network copy went before its copy was done",
                            area="transfers", serious=True, evidence=one)
        self.slowed(0)
        fine = self.same(name, "move")
        gone = servers.until(lambda: not (self.machine.folder / name).exists(), 180)
        self.bench.did("move: the network copy goes after the check")
        if gone and not fine:
            self.bench.find("Files › Transfers, move", "the network copy has gone, and the copy here is not whole",
                            area="transfers", serious=True)
        self.bench.measured["move removed the network copy"] = bool(gone)
        ask("pref", name="supernova_copy_remove_source", kind="switch", value="false")
        ask("change", id="", what="settings")
        self.source_kept("move", but=(name,))


def run(bench):
    transfers = Transfers(bench)
    ask("pref", name="supernova_look_for_new", kind="words", value="never")
    for step in (transfers.one_by_one, transfers.at_once, transfers.paused, transfers.cancelled, transfers.killed,
                 transfers.cut_line, transfers.changing, transfers.moved):
        step()
        bench.alive(f"Files › Transfers, {step.__name__.replace('_', ' ')}")
        transfers.slowed(0)
    transfers.machine.close()
