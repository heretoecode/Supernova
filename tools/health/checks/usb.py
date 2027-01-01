"""Check 33: USB drives.

Android's own pretend drive (`sm set-virtual-disk`), which comes and goes like a real one. It is filled with films,
added to the library and scanned; pulled out at rest, in the middle of a scan and in the middle of a film, and put back;
made read-only under a copy; and given a file too big for FAT32. Pulling a drive may never take the app down or forget
its titles' places, and the app must say in words what is wrong.
"""
import re
import time

import cinema
import media
import remote
import servers
from remote import adb, ask, press, shell

FILMS = 24


def disk():
    return shell("sm list-disks").split("\n")[0].strip()


def volume():
    """(id, state, name of its folder) of the drive, or None."""
    found = re.search(r"(public:\S+) (\w+) (\S+)", shell("sm list-volumes public"))
    return found.groups() if found else None


def until(finished, limit=60):
    return servers.until(finished, limit)


class Drive:
    def __init__(self):
        self.name = ""

    def plug(self, new=False):
        shell("sm set-virtual-disk true")
        until(disk)
        if new:
            shell(f"sm partition {disk()} public", timeout=120)
        until(lambda: (volume() or ("", "", ""))[1] == "mounted")
        at = volume()
        if at and at[1] != "mounted":
            shell(f"sm mount {at[0]}")
            at = volume()
        self.name = at[2] if at and at[1] == "mounted" else ""
        return self.name

    @property
    def folder(self):
        return f"/storage/{self.name}"

    def pull(self):
        """Out without asking, as a hand does it: the disk itself goes."""
        shell("sm set-virtual-disk false")
        time.sleep(4)


def read():
    """{name of the file: its place in ms} of the drive's films in the library."""
    told = remote.from_app("titles", "health-titles.json")
    return {one["file"].rpartition("/")[2]: one.get("resume", 0) for kind in ("films", "episodes", "unmatched")
            for one in told.get(kind, []) if "On a Drive" in one.get("file", "")}


class Usb:
    def __init__(self, bench, drive):
        self.bench = bench
        self.drive = drive

    def scan(self, wait=True):
        ask("setup", roots=f"file:///storage/emulated/0/Movies/Supernova,file://{self.drive.folder}")
        if not wait:
            return None
        self.on_movies()
        return until(lambda: len(read()) >= FILMS and read(), 180)

    def on_movies(self):
        """The app's own list is read afresh only while a library page stands in front."""
        if remote.front()[1] != "PlayerActivity":
            self.bench.home()
            self.bench.walk.place("movies")
            time.sleep(4)

    def why(self):
        """What lies on the drive, and what Android itself knows of it."""
        listed = "content query --uri content://media/external/video/media --projection _data"
        return {"on the drive": shell(f"ls -la /mnt/media_rw/{self.drive.name}/Films | head -5")[:600],
                "as an app sees it": shell(f"ls -la {self.drive.folder}/Films | head -5")[:600],
                "Android's own list": shell(f"{listed} | grep -c 'On a Drive'"),
                "volumes": shell("sm list-volumes all")[:600],
                "the library": ask("library")}

    def added(self):
        self.bench.did("A drive added to the library")
        found = self.scan() or read()
        if len(found) < FILMS:
            self.bench.find("A USB drive", f"{len(found)} of its {FILMS} films came into the library", area="library",
                            serious=True, evidence=self.why())
        self.bench.tab("network", "semantic:tabs.0")
        said = " | ".join(remote.words()[0])
        if not re.search(r"drive|sd card|usb", said, re.I):
            self.bench.find("Files › This Device", "the drive isn't listed: " + said[:200], area="network-files")

    def pulled(self, where, before):
        """Out while something goes on; the app stays up, and with the drive back everything is as it was."""
        self.bench.did(where)
        self.on_movies()
        known = read()
        before()
        self.drive.pull()
        time.sleep(10)
        if remote.alive() != self.bench.walk.started and re.search(
                r"(?i)vold.*(SIGINT|SIGTERM|SIGKILL|Interrupt|Terminat|Kill)", adb("logcat", "-d", timeout=60)):
            # Android ends every app that still has a file of a drive open when the drive goes
            self.bench.did(where + ": Android itself ended the app, which had a file of it open")
            self.bench.measured[where] = "Android ended the app"
            self.bench.restart()
        self.bench.alive(where)
        said = " | ".join(remote.words()[0])
        in_player = remote.front()[1] == "PlayerActivity"
        if in_player and "Couldn't" not in said and "Try again" not in said:
            found = until(lambda: "Try again" in " | ".join(remote.words()[0]) or remote.front()[1] != "PlayerActivity",
                          90)
            if not found:
                self.bench.find(where, "the film neither ends nor says that the drive has gone", area="player",
                                serious=True)
        cinema.close(self.bench)
        self.bench.home()
        self.drive.plug()
        if not self.drive.name:
            self.bench.skip(where + ", put back", "the emulator didn't bring its drive back")
            return
        found = self.scan() or read()
        gone = sorted(set(known) - set(found))
        if gone:
            self.bench.find(where + ", put back", f"{len(gone)} titles are not there again: " + ", ".join(gone[:4]),
                            area="library", serious=True)
        lost = [name for name, place in known.items() if place and not found.get(name)]
        if lost:
            self.bench.find(where + ", put back", "the places in " + ", ".join(lost[:4]) + " are lost", area="library",
                            serious=True)

    def films(self):
        name = "On a Drive 03 (2003).mkv"
        cinema.play(name, self.drive.folder + "/Films")
        cinema.choose("place", 25_000)
        time.sleep(5)

    def copies(self, machine):
        """Onto a drive that can't be written, and a file that FAT32 can't hold."""
        folder = f"file://{self.drive.folder}/Copies"
        for key in ("movies", "shows"):
            ask("pref", name=f"supernova_copy_folder_{key}", kind="words", value=folder)
        ask("change", id="", what="settings")
        huge = machine.folder / "Far Too Big (2020).mkv"
        with huge.open("wb") as into:
            into.truncate((4 << 30) + 4096)
        small = servers.make(machine.folder / "Small Enough (2021).mkv", 8 << 20, 5)
        machine.permit()
        machine.join("smb")
        time.sleep(4)
        self.one_copy(machine, huge, "A file over 4 GB, to FAT32")
        root = f"/mnt/media_rw/{self.drive.name}"
        shell(f"mount -o remount,ro {root}")
        self.one_copy(machine, small, "A copy to a read-only drive")
        shell(f"mount -o remount,rw {root}")

    def one_copy(self, machine, file, where):
        self.bench.did(where)
        ask("copy", address=machine.address("smb") + file.name.replace(" ", "%20"))
        ended = until(lambda: (servers.copies().get(file.name) or {}).get("state") in ("FINISHED", "STOPPED",
                                                                                       "NEEDS_OK")
                      and servers.copies()[file.name], 150)
        one = ended or servers.copies().get(file.name, {})
        self.bench.measured[where] = {name: one.get(name) for name in ("state", "why", "hold", "tries")}
        if one.get("state") == "FINISHED":
            self.bench.find(where, "it says that it is finished, which can't be", area="transfers", serious=True)
        elif not one.get("why") and not one.get("hold"):
            self.bench.find(where, f"no reason is given: {one.get('state')}", area="transfers")
        self.bench.alive(where)


def run(bench):
    drive = Drive()
    if not drive.plug(new=True):
        bench.skip("USB drives", "this emulator has no pretend drive: " + shell("sm list-disks; sm list-volumes")[:200])
        return
    film = media.make(media.Sample("one", media.H264, size=(640, 360), seconds=60), bench.folder)
    here = bench.folder / "drive"
    here.mkdir(exist_ok=True)
    for number in range(FILMS):
        (here / f"On a Drive {number:02d} ({2000 + number}).mkv").write_bytes(film.read_bytes())
    media.push(*sorted(here.iterdir()), to=f"/mnt/media_rw/{drive.name}/Films")
    machine = servers.Machine(bench.folder / "server")
    check = Usb(bench, drive)
    try:
        check.added()
        check.pulled("The drive pulled out at rest", lambda: None)
        check.pulled("The drive pulled out mid-film", check.films)
        check.pulled("The drive pulled out mid-scan", lambda: (check.scan(wait=False), time.sleep(1.5)))
        press("home", pause=2)
        bench.restart()
        check.copies(machine)
    finally:
        machine.close()
        for key in ("movies", "shows"):
            ask("pref", name=f"supernova_copy_folder_{key}", kind="gone")
        drive.pull()
