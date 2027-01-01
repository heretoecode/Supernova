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
PASSING = "/data/local/tmp/for-the-drive"


def disk():
    return shell("sm list-disks").split("\n")[0].strip()


def volume():
    """(id, state, name of its folder) of the drive, or None."""
    found = re.search(r"(public:\S+) (\w+) (\S+)", shell("sm list-volumes public"))
    return found.groups() if found else None


def until(finished, limit=60):
    return servers.until(finished, limit)


#: Where Android keeps the pretend drive, and a copy of it as it was filled.
IMAGE, KEPT = "/data/misc/vold/virtual_disk", "/data/local/tmp/health-drive.img"


class Drive:
    def __init__(self):
        self.name = ""
        self.filled = ""

    def fill(self, files):
        """The films onto the drive, by way of the television's own storage: adb can't always write to a drive itself."""
        media.push(*files, to=PASSING)
        folder = f"/mnt/media_rw/{self.name}/Films"
        self.filled = shell(f"mkdir -p {folder}; cp {PASSING}/* {folder}/ 2>&1; rm -rf {PASSING}; sync; "
                            f"ls {folder} | wc -l; df -h {folder} | tail -1", timeout=180)
        # Android throws the pretend drive's contents away as it is switched off: this is what is put back
        shell(f"cp {IMAGE} {KEPT}", timeout=180)
        return self.filled

    def back(self):
        """Plugged in again: the same drive, with the same name and all that was on it."""
        shell("sm set-virtual-disk true")
        until(disk)
        shell(f"sm partition {disk()} public", timeout=120)
        at = until(volume)
        if not at:
            return ""
        shell(f"sm unmount {at[0]}", timeout=60)
        shell(f"dd if={KEPT} of={IMAGE} bs=1048576 conv=notrunc; sync", timeout=180)
        shell(f"sm mount {at[0]}", timeout=60)
        until(lambda: (volume() or ("", "", ""))[1] == "mounted", 30)
        at = volume()
        self.name = at[2] if at and at[1] == "mounted" else ""
        return self.name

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
        return {"what the copying said": self.drive.filled[:600],
                "on the drive": shell(f"ls -la /mnt/media_rw/{self.drive.name}/Films | head -5")[:600],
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
        """Out while something goes on; with the drive back everything is as it was.

        That the app ends at rest as well is this way of pulling: Android starts its whole storage anew when a pretend
        drive is switched, and ends whoever has a file of the device's own open, a log for one (run 22).
        """
        self.bench.did(where)
        self.on_movies()
        known = read()
        before()
        self.bench.measured[where + ", open files on it"] = self.open_files()
        self.drive.pull()
        time.sleep(10)
        said = [line[:240] for line in adb("logcat", "-d", timeout=60).splitlines()
                if re.search(r"(?i)\bvold\b.*(SIGINT|SIGTERM|SIGKILL|Interrupt|Terminat|Kill|referenc|open file)", line)]
        if remote.alive() != self.bench.walk.started and said:
            # Android ends whatever still uses a drive as it goes; its own words say which file, map or mount it was
            self.bench.did(where + ": Android itself ended the app")
            self.bench.measured[where + ", Android's own words"] = said[-12:]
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
        for _ in range(3):
            if self.drive.back():
                break
            self.drive.pull()
        if not self.drive.name:
            self.bench.skip(where + ", put back", "the emulator didn't bring its drive back: "
                            + shell("sm list-disks; sm list-volumes all; dmesg | tail -5").replace("\n", " | ")[:500])
            return
        found = self.scan() or read()
        self.bench.measured[where + ", titles before and after"] = [len(known), len(found)]
        gone = sorted(set(known) - set(found))
        if gone:
            self.bench.find(where + ", put back", f"{len(gone)} titles are not there again: " + ", ".join(gone[:4]),
                            area="library", serious=True)
        lost = [name for name, place in known.items() if place and not found.get(name)]
        if lost:
            self.bench.find(where + ", put back", "the places in " + ", ".join(lost[:4]) + " are lost", area="library",
                            serious=True)

    def open_files(self):
        """What the app holds open on the drive: for these Android ends the whole app when the drive goes."""
        number = (remote.alive() or ["0"])[0]
        return shell(f"ls -l /proc/{number}/fd 2>/dev/null | grep -E '{self.drive.name}|media_rw'").splitlines()[:10]

    def films(self):
        name = "On a Drive 03 (2003).mkv"
        cinema.play(name, self.drive.folder + "/Films")
        cinema.choose("place", 25_000)
        time.sleep(5)

    def copies(self, machine):
        """Onto a drive that can't be written, and a file that FAT32 can't hold."""
        # As the app keeps it: a path, not an address
        folder = f"{self.drive.folder}/Copies"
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

    def own_folders(self):
        """Copies go where they always went again."""
        for key in ("movies", "shows"):
            ask("pref", name=f"supernova_copy_folder_{key}", kind="gone")

    def followed(self, name, trail):
        """The copy's state now; every change of it goes into the trail."""
        one = servers.copies().get(name) or {}
        now = [one.get(what) for what in ("state", "why", "hold")]
        if not trail or trail[-1][1:4] != now:
            trail.append([time.strftime("%H:%M:%S"), *now, one.get("done")])
        return one.get("state")

    def seen(self):
        """The drive and its folder by the app's own eyes, and by Android's."""
        folder = self.drive.folder
        return shell(f"run-as {remote.APP} ls -ld {folder} {folder}/Copies 2>&1; ls -ld {folder} {folder}/Copies 2>&1; "
                     f"df {folder} 2>&1 | tail -1; sm list-volumes public").splitlines()

    def one_copy(self, machine, file, where):
        self.bench.did(where)
        trail = []
        ask("copy", address=machine.address("smb") + file.name.replace(" ", "%20"))
        ended = until(lambda: self.followed(file.name, trail) in ("FINISHED", "STOPPED", "NEEDS_OK")
                      and servers.copies()[file.name], 150)
        one = ended or servers.copies().get(file.name, {})
        self.bench.measured[where] = {name: one.get(name) for name in ("state", "why", "hold", "tries", "root", "file")}
        self.bench.measured[where + ", step by step"] = trail[:20]
        self.bench.measured[where + ", the drive as the app sees it"] = self.seen()
        if one.get("why") == "DRIVE_AWAY" and (volume() or ("", "", ""))[1] == "mounted":
            self.bench.find(where, "it waits for a drive that is plugged in", area="transfers", key="away|" + where,
                            evidence={"step by step": trail[:20], "as the app sees it": self.seen()})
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
    print("onto the drive:", drive.fill(sorted(here.iterdir())), flush=True)
    machine = servers.Machine(bench.folder / "server")
    check = Usb(bench, drive)
    try:
        check.added()
        # The copies go first: they need the drive in its place, whatever the pulling does
        check.copies(machine)
        check.own_folders()
        press("home", pause=2)
        bench.restart()
        check.pulled("The drive pulled out at rest", lambda: None)
        check.pulled("The drive pulled out mid-film", check.films)
        check.pulled("The drive pulled out mid-scan", lambda: (check.scan(wait=False), time.sleep(1.5)))
    finally:
        machine.close()
        check.own_folders()
        drive.pull()
        shell(f"rm -f {KEPT}")
