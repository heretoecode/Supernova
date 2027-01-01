"""Check 31: pretend servers behaving badly.

A Windows share and an SFTP server on this machine, given every trouble a real one has: a wrong password, a changed
key, no answer, a restart in the middle of a copy, no room on the television, a folder that may not be read, a folder
that is empty, one of five thousand files, and names of every odd kind. Each time the app must say what is the matter
in words, never turn its ring for ever, lose nothing it had, and work again as soon as the server does.
"""
import re
import time

import connections
import network
import page as pages
import remote
import servers
from remote import ask, press, shell

NAMES = ["Plain Film (2001).mkv", "Émile’s Café – été (2002).mkv", "50% Off & More [Extended] (2003).mkv",
         "雪の夜 (2004).mkv", "Film; signs+and=more (2005).mkv", "Hash #1 of the Ferry (2006).mkv",
         "  two spaces in front.mkv", "dots...everywhere....mkv", "العبّارة (2008).mkv", "emoji 🎬 film (2009).mkv",
         "a" * 240 + ".mkv", "Quote's \"end\" (2010).mkv", "%41%42 not letters (2011).mkv", "question? mark (2012).mkv"]
#: What Windows itself doesn't allow in a name comes by SFTP only.
NOT_ON_WINDOWS = set('?"<>|*:\\')
MANY = 5000
#: A ring that turns for longer than this on a server that doesn't answer never ends, as far as anyone waits, in s.
PATIENCE = 75


def judged(shown, wanted):
    """The names that don't stand in a folder as they are, and those of no file at all. Pure."""
    missing = [name for name in wanted if name not in shown]
    strange = [name for name in shown if name not in wanted]
    return missing, strange


class Servers:
    def __init__(self, bench):
        self.bench = bench
        self.machine = servers.Machine(bench.out / "server")
        self.folder = self.machine.folder

    def files(self):
        odd = self.folder / "Odd names"
        for name in NAMES:
            servers.make(odd / name, 2000, len(name))
        (self.folder / "Nothing here").mkdir(exist_ok=True)
        many = self.folder / "Many"
        many.mkdir(exist_ok=True)
        for number in range(MANY):
            (many / f"Clip {number:04d}.mkv").write_bytes(b"clip")
        servers.make(self.folder / "Big Film (2013).mkv", 90 << 20, 5)
        servers.make(self.folder / "Locked" / "Never Seen.mkv", 2000, 6)
        self.machine.permit()
        # The server's own user may not look into it
        network.run(f"sudo chown root:root '{self.folder}/Locked' && sudo chmod 700 '{self.folder}/Locked'")

    def says(self, where, wanted, limit=PATIENCE):
        """The page stops waiting and says something with one of these words; never a ring for ever."""
        self.bench.did(where)
        # A test has no ring: its row says "Testing…" until there is an answer
        told, began = [], time.time()
        while time.time() - began < limit:
            now = connections.words()
            if not told or told[-1][1] != now[-160:]:
                told.append([round(time.time() - began, 1), now[-160:]])
            if "Testing…" not in now and time.time() - began > 2:
                break
            time.sleep(0.5)
        self.bench.measured[where + ", what the page said"] = told[:12]
        took = connections.waits(0, limit)
        said = connections.words()
        if took is None:
            self.bench.find(where, f"a loading ring still turns after {limit} s", area="files", key="ring|" + where)
        if wanted and not any(word.lower() in said.lower() for word in wanted):
            self.bench.find(where, "it isn't said what is the matter: " + said[:300], area="files",
                            key="unsaid|" + where)
        self.bench.alive(where)
        return said

    def browse(self, kind, folder):
        """Into a folder of the connection, by its row."""
        if not connections.row(self.bench, f"The {kind.upper()} machine") or not connections.button("Open"):
            self.bench.find("Files › Connections", f"the {kind.upper()} row was not reached", area="finding the way")
            return False
        connections.waits(1)
        if folder and pages.reach("files.item:" + folder, limit=20) is None:
            self.bench.find(f"Files › the {kind.upper()} machine", f"the folder {folder} isn't there: "
                            + connections.words()[:200], area="files")
            return False
        if folder:
            press("ok", pause=1.5)
        return True

    def folders(self, kind):
        """The odd names, the empty folder, the locked one and the huge one."""
        machine = f"Files › the {kind.upper()} machine"
        if self.browse(kind, "Odd names"):
            connections.waits(1)
            shown = set()
            for _ in range(len(NAMES) + 4):
                shown |= set(connections.names())
                press("down", pause=0.4)
            here = [name for name in NAMES if kind == "sftp" or not NOT_ON_WINDOWS & set(name)]
            missing, strange = judged(shown, here)
            self.bench.did(f"{len(here)} odd names by {kind.upper()}")
            for name in missing:
                self.bench.find(f"{machine} › Odd names", f"“{name[:60]}” isn't there under its own name", area="files",
                                key=f"name|{name}", evidence={"shown": sorted(strange)[:20]})
        if self.browse(kind, "Nothing here"):
            self.says(f"{machine}, an empty folder", ("empty", "no videos", "nothing"))
        if self.browse(kind, "Locked"):
            self.says(f"{machine}, a folder it may not read", ("permission", "allowed", "can't", "couldn't", "access"))
        if self.browse(kind, "Many"):
            self.many(machine, kind)
        press(*["back"] * 3, pause=0.8)

    def many(self, machine, kind):
        where = f"{machine}, a folder of {MANY}"
        self.bench.did(where)
        took = connections.waits(1, 120)
        self.bench.measured[f"{MANY} files by {kind}, s"] = took
        if took is None or not connections.names():
            self.bench.find(where, "it isn't shown within two minutes", area="files")
            return
        # As many as come from a key held down for some seconds
        shell("input keyevent" + " DPAD_DOWN" * 90, timeout=120)
        if not any(int(name[5:9]) > 50 for name in connections.names() if name.startswith("Clip ")):
            self.bench.find(where, "holding Down doesn't get down the list", area="files")
        self.bench.alive(where)

    def wrong_password(self, kind):
        name = f"A wrong {kind.upper()} login"
        self.machine.join(kind, name, "not-the-password")
        time.sleep(3)
        where = f"Files › Connections, a wrong password by {kind.upper()}"
        if connections.row(self.bench, name) and connections.button("Test"):
            self.bench.did(where)
            told = self.row(name, "before Test was pressed", 20)
            self.bench.measured[where + ", its row second by second"] = told[:12]
            # The line at the top asks for a login too, for the other connection: only the row's own words count
            if "connected" in told[-1][1].lower():
                self.bench.find(where, f"Test says “{told[-1][1]}”", area="files", serious=True,
                                evidence={"its row second by second": told[:12], "log": self.log()})
        # Both have one address: the right login comes back
        self.machine.join(kind)
        time.sleep(3)

    def silent(self, kind):
        """No answer at all, and then nobody there."""
        line = self.machine.lines[kind]
        before = ask("library").get("videos")
        for how in ("doesn't answer", "is switched off"):
            remote.adb("logcat", "-c")
            if how == "doesn't answer":
                line.state = line.HANGING
                line.drop()
            else:
                line.state = line.UP
                line.go()
            if connections.row(self.bench, f"The {kind.upper()} machine"):
                taken, passed = line.taken, line.passed
                stood = connections.answer(f"The {kind.upper()} machine")
                if not connections.button("Test"):
                    continue
                self.tested(f"Files › Connections, the {kind.upper()} server {how}", kind, stood)
                self.bench.measured[f"{kind.upper()} {how}, [calls, bytes] on its line during the test"] = [
                    line.taken - taken, line.passed - passed]
            self.opened_again(kind, how)
        line.back()
        if ask("library").get("videos") != before:
            self.bench.find(f"The {kind.upper()} server switched off", f"the library had {before} videos and has "
                            f"{ask('library').get('videos')}", area="library", serious=True)
        if connections.row(self.bench, f"The {kind.upper()} machine") and connections.button("Test"):
            self.says(f"Files › Connections, the {kind.upper()} server is back", ("connected",))

    def tested(self, where, kind, stood):
        """What Test answers in the connection's own row: an answer from before counts for nothing (run 20)."""
        self.bench.did(where)
        told = self.row(f"The {kind.upper()} machine", stood, 25)
        self.bench.measured[where + ", its row second by second"] = told[:12]
        now = told[-1][1]
        if not any(word in now.lower() for word in ("can't reach", "couldn't", "no answer", "switched on")):
            self.bench.find(where, f"Test says “{now}”", area="files", key="unsaid|" + where,
                            evidence={"its row second by second": told[:12], "log": self.log(),
                                      "the app's lines": remote.shell("cat /proc/net/tcp /proc/net/tcp6 | grep -i "
                                                                      "'0202000A:05A5'").splitlines()[:12]})
        self.bench.alive(where)

    def row(self, name, stood, least):
        """A connection's own line after Test, each change with its second; at least so long, as it may say the same."""
        told, began = [["before Test", stood]], time.time()
        while time.time() - began < PATIENCE:
            now = connections.answer(name)
            if told[-1][1] != now:
                told.append([round(time.time() - began, 1), now])
            if time.time() - began > least and "Testing…" not in now:
                break
            time.sleep(0.4)
        return told

    def log(self):
        """What the app and its file library wrote of servers lately."""
        lines = remote.adb("logcat", "-d", "-v", "time", timeout=90).splitlines()
        return [line[:230] for line in lines if re.search(r"smbj|sshj|jcifs|RawLister|FileUtils|Connection", line)
                and "CompositionEngine" not in line][-40:]

    def opened_again(self, kind, how):
        """A connection looked into before, and out of reach now: Open says so there, and never turns to another tab."""
        where = f"Files › Connections, opened again when the {kind.upper()} server {how}"
        if not connections.row(self.bench, f"The {kind.upper()} machine") or not connections.button("Open"):
            self.bench.skip(where, "its Open was not reached")
            return
        trail = []
        until = time.time() + PATIENCE
        while time.time() < until:
            here = pages.look()
            now = [here.focus.name() if here.focus else "nothing", here.texts()[14:22]]
            if not trail or trail[-1][1:] != now:
                trail.append([round(time.time() - until + PATIENCE, 1), *now])
            if here.find(lambda view: "can't be opened" in view.says_all()) or "Internal storage" in here.texts():
                break
            time.sleep(1)
        self.bench.did(where)
        self.bench.measured[where] = trail[:12]
        if "Internal storage" in pages.look().texts():
            self.bench.find(where, "Files turns to This Device and says nothing", area="files", key="thrown out",
                            evidence={"second by second": trail[:12]})
        self.bench.alive(where)
        press("back", pause=0.8)

    def new_key(self):
        """The SFTP server has been set up anew, and shows another key."""
        network.run("sudo sh -c 'rm -f /etc/ssh/ssh_host_*' && sudo ssh-keygen -A > /dev/null && "
                    "sudo systemctl restart ssh")
        self.machine.lines["sftp"].drop()
        where = "Files › Connections, the SFTP server shows another key"
        before = remote.alive()
        if connections.row(self.bench, "The SFTP machine"):
            here = pages.look()
            after = [["before", here.focus.says_all()[:80] if here.focus else "nothing"]]
            connections.button("Open")
            for _ in range(8):
                here = pages.look()
                after.append([here.focus.name() if here.focus else "nothing", here.texts()[10:24], remote.front()[1],
                              remote.alive()])
                time.sleep(1)
            self.bench.measured["after a new key, second by second"] = after
            said = self.says(where, ())
            self.bench.measured["after a new key"] = said[:400]
            if "Big Film" not in said and not any(word in said.lower() for word in ("key", "changed", "identity")):
                log = [line[:220] for line in remote.adb("logcat", "-d", "-v", "time", timeout=90).splitlines()
                       if re.search(r"sshj|jsch|sftp|HostKey|host key|FolderBrowser", line, re.I)][-25:]
                self.bench.find(where, "it neither opens nor says that the key has changed: " + said[:300],
                                area="files", evidence={"process": [before, remote.alive()], "log": log,
                                                        "on the page": pages.look().texts()[:40]})

    def copied(self, kind, how, trouble):
        """A copy with trouble in the middle of it: it ends as the same file, or says why not."""
        name = "Big Film (2013).mkv"
        where = f"A copy by {kind.upper()}, {how}"
        self.bench.did(where)
        asked = ask("copy", address=self.machine.address(kind) + name.replace(" ", "%20"))
        self.bench.measured[where + ", the answer to Copy"] = asked
        servers.until(lambda: servers.copies().get(name, {}).get("done", 0) > 8 << 20, 60, 0.5)
        trouble()
        one = servers.until(lambda: (lambda c: c if c.get("state") in ("FINISHED", "STOPPED", "NEEDS_OK") else None)(
            servers.copies().get(name, {})), 240) or servers.copies().get(name, {})
        self.bench.alive(where)
        if one.get("state") == "FINISHED":
            if servers.on_device(one["file"]) != servers.sha(self.folder / name):
                self.bench.find(where, "the copy says it is finished and isn't the same as the file", area="transfers",
                                serious=True)
        elif not one.get("why") and not one.get("hold"):
            self.bench.find(where, f"it ended as {one.get('state')} and doesn't say why", area="transfers",
                            evidence={"the copy": one, "all copies": servers.copies(), "the answer to Copy": asked})
        ask("change", id=one.get("id", 0), what="cancel")
        shell(f"rm -f '{one.get('file', '/none')}'")
        return one

    def copies(self):
        for kind in ("smb", "sftp"):
            line = self.machine.lines[kind]

            def restarted(line=line):
                line.go()
                time.sleep(15)
                line.back()

            self.copied(kind, "the server restarted in the middle", restarted)
        try:
            one = self.copied("sftp", "no room left on the television", connections.full)
            if one.get("state") == "FINISHED":
                self.bench.skip("a copy with no room left", "it was finished before the room ran out")
            elif not any(word in str(one).lower() for word in ("room", "space", "full")):
                self.bench.find("A copy, no room left on the television", "it doesn't say that there is no room: "
                                f"{one.get('why')} {one.get('hold')}", area="transfers")
        finally:
            connections.emptied()

    def close(self):
        network.run(f"sudo rm -rf '{self.folder}/Locked'")
        self.machine.close()


def run(bench):
    check = Servers(bench)
    try:
        check.files()
        for kind in ("smb", "sftp"):
            check.machine.join(kind)
            time.sleep(6)
        for kind in ("smb", "sftp"):
            check.folders(kind)
            check.wrong_password(kind)
            check.silent(kind)
        check.copies()
        # Last, as nothing of this server opens or is copied once its key is another
        check.new_key()
    finally:
        check.close()
