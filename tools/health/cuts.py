#!/usr/bin/env python3
"""Pulled out from under it (0.161.1, check 15): the app ended by Android, killed at work, and the plug pulled.

1. "Don't keep activities": each page, away to Android's home screen and back by the list of the apps used last, which
   is also how the TV wakes: the same page is there again. In the player the film stands where it stood.
2. The same with the app's process ended while it was away, on each page and in the player.
3. Killed in the middle of a scan, a backup, users-and-tags writing, a huge library's writing and a copy.
4. The plug pulled: the emulator itself is killed in the same places and started again.
After each: every database is checked by SQLite, the library is whole again after a scan, no half backup is listed,
and a copy goes on from where it was and is the same as its original.
"""
import argparse
import hashlib
import json
import os
import subprocess
import time
from pathlib import Path

import network
import remote
import walk as walking
from remote import adb, ask, focus, press, settled, shell

ROOTS = "file:///storage/emulated/0/Movies/Supernova"
BACKUPS = "/sdcard/Supernova"
#: The pages that open in front of the main one.
ONWARD = {"Settings": "SettingsActivity", "Search": "VideoSearchActivity", "Details": "VideoDetailsActivity",
          "The player": "PlayerActivity"}
#: Details draws every tab for its first eight seconds, then hides the empty ones: standing on one of those before
#: that, there is nothing to come back to.
TABS_SETTLE = 10


def came_back(name, before, after, page, page_now):
    """Whether it is the same page again; the app's own word for its page is the main one's. Pure, for its test."""
    return before[0] == after[0] and (name in ONWARD or page == page_now)


class Cuts:
    def __init__(self, out, videos):
        self.out = out
        self.videos = videos
        self.walk = walking.Walk(out, False)
        self.results = []

    def note(self, what, **facts):
        self.results.append({"what": what, **facts})
        print(what, json.dumps(facts, ensure_ascii=False), flush=True)

    # ---- away and back ----

    def places(self):
        """Every page with something on it in the middle of being used: what opens it, and its name."""
        def page(name, *keys):
            def go():
                self.walk.place(name)
                settled()
                press(*keys, pause=0.6)
            return go

        def details():
            self.walk.place("home")
            ask("open", words="Lighthouse")
            time.sleep(TABS_SETTLE)
            press("down", "right", pause=0.6)

        def player():
            self.walk.place("home")
            ask("open", words="Orchard")
            time.sleep(3)
            press("ok", pause=3)
            if focus().startswith("people.watch"):
                press("ok")
            time.sleep(9)

        return [("Home", page("home", "down", "down", "right", "right")),
                ("Movies", page("movies", "down", "down", "right", "right")),
                ("TV Shows", page("tv", "down", "right")),
                ("Files", page("network", "down", "right", "down")),
                ("Files › Transfers", page("network", "down", "right", "right", "right", "down")),
                ("Settings", page("settings", "down", "right", "right", "down", "down")),
                ("Search", page("search", "ok", "left", "ok")),
                ("Details", details),
                ("The player", player)]

    def away(self, how, ending):
        for name, go in self.places():
            go()
            now, _ = settled()
            before, page = (remote.front()[1], focus(now)), now.get("page", "")
            play = remote.playing() if name == "The player" else None
            if before[0] not in ONWARD.get(name, before[0]):
                self.walk.problem(f"{how}: {name}", f"it was never opened; {before} is in front")
            press("home", pause=3)
            pid = remote.alive()
            if ending:
                shell("am kill " + remote.APP)
                time.sleep(2)
            gone = not remote.alive()
            back = remote.recent()
            came = remote.in_front()
            time.sleep(4)
            now, _ = settled()
            after = (remote.front()[1], focus(now))
            self.note(f"{how}: {name}", before=before, after=after, page=[page, now.get("page", "")],
                      same=before == after, ended=gone if ending else pid != remote.alive(), tasks=back,
                      **({"player": [play, remote.playing()]} if play else {}))
            if not came:
                self.walk.problem(f"{how}: {name}", "it didn't come back with something under the remote")
            elif not came_back(name, before, after, page, now.get("page", "")):
                self.walk.problem(f"{how}: {name}", f"came back to {after} on {now.get('page', '')}")
            self.walk.started = remote.alive()
            remote.open_again()
            remote.in_front()

    def cards(self):
        """Two cards of the TV's own home screen, one after the other: each opens its own title (R423)."""
        for words in ("Lighthouse", "Orchard", "Orchard"):
            press("home", pause=2)
            print(ask("card", words=words), flush=True)
            time.sleep(6)
            said, _ = remote.words()
            right = any(words in one for one in said)
            self.note(f"The card of {words}", front=remote.front()[1], right=right, words=" | ".join(said)[:200])
            if not right:
                self.walk.problem(f"The card of {words}", "another page is in front: " + " | ".join(said)[:200])
        press("home", pause=2)

    # ---- cut off at work ----

    def checked(self, what, library=True):
        """The app started again: its databases, its library after a scan, its backups."""
        started = remote.open_app()
        time.sleep(8)
        bases = remote.job("check", limit=180)
        broken = {name: said for name, said in bases.items()
                  if name not in ("job", "ms") and not str(said).startswith("ok, ")}
        facts = {"started_ms": started, "databases": broken or "all ok"}
        if library:
            ask("setup", roots=ROOTS)
            facts["library"] = walking.wait_for_library(self.videos, limit=240)
            if facts["library"].get("videos", 0) < self.videos:
                self.walk.problem(what, "the library is not whole again: " + str(facts["library"]))
        if broken:
            self.walk.problem(what, "a database is damaged: " + str(broken))
        self.note(what, **facts)

    def backups(self, what):
        """Every backup in the folder opens; what a cut left behind is not among them."""
        listed = shell(f"find {BACKUPS} -type f 2>/dev/null").splitlines()
        for file in listed:
            local = self.out / "backup.zip"
            adb("pull", file, local)
            if not file.endswith(".zip"):
                self.note(what + ": left behind", file=file)
                continue
            whole = subprocess.run(["unzip", "-tq", str(local)], capture_output=True).returncode == 0
            if not whole:
                self.walk.problem(what, "a half backup is listed: " + file)
        self.note(what + ": backups", files=len(listed))

    def jobs(self):
        """What is cut, and how long after it began."""
        return [("a scan", lambda: ask("setup", roots=ROOTS), (1, 3)),
                ("a backup", lambda: ask("backup"), (0.4, 0.9)),
                ("users and tags", lambda: ask("people"), (0.2, 0.5)),
                ("a huge library being written", lambda: ask("fill", many="2000,100,40"), (2,))]

    def kill(self):
        shell("kill -9 $(pidof " + remote.APP + ")")
        time.sleep(1)

    def unplug(self):
        """No goodbye: the machine is gone, with whatever it had not written yet."""
        subprocess.run("pkill -9 -f qemu-system", shell=True)
        time.sleep(3)
        for lock in Path("avd/shield.avd").glob("*.lock"):
            subprocess.run(["rm", "-rf", str(lock)])
        subprocess.run([str(Path(__file__).with_name("start.sh"))], check=True, env=os.environ, timeout=600)
        adb("root")
        adb("wait-for-device", timeout=120)
        time.sleep(10)

    def cut(self, how, stop, times):
        for name, begin, delays in self.jobs():
            for delay in delays[:times]:
                remote.open_app()
                time.sleep(6)
                begin()
                time.sleep(delay)
                stop()
                what = f"{how} {delay} s into {name}"
                self.checked(what)
                if name == "a backup":
                    self.backups(what)

    # ---- a copy ----

    def copy(self, how, stop, address, original):
        """Cut a third of the way in; it must go on by itself and end the same as the original."""
        remote.open_app()
        time.sleep(6)
        print(ask("copy", address=address), flush=True)
        for _ in range(60):
            time.sleep(1)
            now = ask("copies").get("copies", [])
            if now and now[-1]["size"] and now[-1]["done"] > now[-1]["size"] / 3:
                break
        before = now[-1] if now else {}
        stop()
        remote.open_app()
        first = None
        for _ in range(120):
            time.sleep(3)
            now = ask("copies").get("copies", [])
            if now and first is None:
                first = now[-1]
            if now and now[-1]["state"] == "FINISHED":
                break
        last = now[-1] if now else {}
        same = ""
        if last.get("file"):
            there = shell(f"sha256sum '{last['file']}'", timeout=300).split(" ")[0]
            same = there == hashlib.sha256(original.read_bytes()).hexdigest()
        self.note(f"{how} during a copy", before=before, first=first, last=last, same=same)
        if same is not True:
            self.walk.problem(f"{how} during a copy", "it did not end the same as the original: " + str(last))


def share(folder, seconds=240):
    """The test machine's own share, with a film big enough to be cut in two, slowed so there is time to."""
    network.shares(folder)
    film = Path(folder) / "The Long Voyage (2001).mkv"
    if not film.exists():
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", f"testsrc2=s=1280x720:r=24:d={seconds}",
                        "-f", "lavfi", "-i", f"sine=f=220:d={seconds}", "-c:v", "libx264", "-preset", "ultrafast", "-b:v",
                        "8M", "-minrate", "8M", "-maxrate", "8M", "-bufsize", "8M", "-nal-hrd", "cbr", "-c:a", "aac",
                        str(film)], check=True)
    line = network.Line(1445, 445)
    line.speed = 12_000_000
    address = f"smbj://{network.HOST}:1445/films/"
    print(ask("share", address=address, user=network.USER, password=network.PASSWORD, name="The test machine"))
    return line, address + "The Long Voyage (2001).mkv", film


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--videos", type=int, default=75)
    parser.add_argument("--share", required=True, help="A folder on this machine to share")
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    Path(arguments.share).mkdir(parents=True, exist_ok=True)
    adb("root")
    adb("wait-for-device", timeout=120)
    remote.open_app()
    time.sleep(8)
    cuts = Cuts(arguments.out, arguments.videos)
    try:
        cuts.cards()
        shell("settings put global always_finish_activities 1")
        cuts.away("Don't keep activities", False)
        shell("settings put global always_finish_activities 0")
        cuts.away("Ended while away", True)
        for line in walking.told(walking.diary(arguments.out / "away.zip"), ("focus_", "action", "app_start")):
            print("  the app:", line, flush=True)
        line, address, film = share(arguments.share)
        cuts.copy("Killed", cuts.kill, address, film)
        cuts.cut("Killed", cuts.kill, 2)
        second = film.with_name("The Second Voyage (2002).mkv")
        second.write_bytes(film.read_bytes())
        cuts.copy("Unplugged", cuts.unplug, address.replace("The Long Voyage (2001)", "The Second Voyage (2002)"),
                  second)
        cuts.cut("Unplugged", cuts.unplug, 1)
    finally:
        diary = walking.diary(arguments.out / "report.zip")
        report = {"results": cuts.results, "problems": cuts.walk.problems, "failures": walking.failures(diary)}
        (arguments.out / "cuts.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
        for problem in cuts.walk.problems:
            print("PROBLEM", problem["where"], "-", problem["what"], flush=True)
        for failure in report["failures"]:
            print("FAILED", failure, flush=True)


if __name__ == "__main__":
    main()
