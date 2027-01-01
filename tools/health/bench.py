#!/usr/bin/env python3
"""The robot's workbench (the test expansion): what every check has in common.

A check says what it covered, what it left out and why, and what it found. Each finding keeps how it was come to (the
last keys and the seed), a picture and the whole page, so that it can be replayed and turned into an issue. A finding
the emulator causes by itself is marked as such, with the reason.
"""
import json
import random
import re
import time
from pathlib import Path

import monkey
import page as pages
import remote
import walk as walking
from remote import adb, ask, focus, press, settled, shell

ROOTS = "file:///storage/emulated/0/Movies/Supernova"
VIDEOS = 75
#: One fault can show in a hundred places: this many are kept with a picture, the rest are counted.
PICTURED = 40


def swallowed(log):
    """[(where in the app's code, what, the log)] of each error of ours that Android's binder caught. Pure.

    Ours by the code it names: the app may have been started again since, as another process.
    """
    found, lines = {}, log.splitlines()
    for at, line in enumerate(lines):
        if "Caught a RuntimeException from the binder" not in line:
            continue
        parts = line.split()
        if len(parts) < 5:
            continue
        mine = [other for other in lines[at:at + 60] if other.split()[2:4] == parts[2:4]]
        frame = next((re.search(r"at ((?:com\.archos|app\.supernova)[^ ]*)", one)[1] for one in mine
                      if re.search(r"at (?:com\.archos|app\.supernova)", one)), "")
        what = re.search(r"([\w.]+(?:Exception|Error))", mine[1] if len(mine) > 1 else "")
        if frame and frame not in found:
            found[frame] = (frame, what[1] if what else "An error", "\n".join(mine[:30]))
    return list(found.values())


class Report:
    """What a check covered and found. Needs no emulator, so checks of the files alone use it too."""

    def __init__(self, out, number, name, seed=1, shard=(1, 1)):
        self.out = Path(out)
        self.number = number
        self.name = name
        self.seed = seed
        self.shard = shard
        self.chance = random.Random(seed * 1000 + number)
        self.covered = []
        self.skipped = []
        self.findings = []
        self.measured = {}
        self.began = time.time()
        self.folder = self.out / f"{number:02d}"
        self.folder.mkdir(parents=True, exist_ok=True)

    def did(self, what):
        """One more thing tested, whatever came of it."""
        self.covered.append(what)

    def skip(self, what, why):
        print("SKIPPED", what, "-", why, flush=True)
        self.skipped.append({"what": what, "why": why})

    def find(self, where, what, area="", key="", emulator="", serious=False, evidence=None):
        """A fault. `key` names it apart from where it shows, so that one fault in ten places is one finding."""
        key = key or f"{where}|{re.sub(r'[0-9]+', '#', what)}"
        known = next((one for one in self.findings if one["key"] == key), None)
        if known:
            known["times"] += 1
            if where not in known["places"] and len(known["places"]) < 12:
                known["places"].append(where)
            return known
        print("FINDING", where, "-", what, f"(the emulator's own doing: {emulator})" if emulator else "", flush=True)
        found = {"key": key, "where": where, "what": what, "area": area, "times": 1, "places": [where],
                 "seed": self.seed, "serious": serious, "emulator": emulator, "evidence": evidence or {}}
        found.update(self.proof(len(self.findings)))
        self.findings.append(found)
        return found

    def proof(self, number):
        return {}

    def share(self, things):
        """This job's part of a long list; every job of the check takes another part."""
        mine, of = self.shard
        return [thing for at, thing in enumerate(things) if at % of == mine - 1]

    def save(self, failed=""):
        report = {"check": self.number, "name": self.name, "seed": self.seed, "shard": list(self.shard),
                  "seconds": round(time.time() - self.began), "covered": len(self.covered),
                  "covered_what": self.covered[:3000], "skipped": self.skipped, "measured": self.measured,
                  "findings": self.findings, "failed": failed}
        name = f"report-{self.number:02d}-{self.shard[0]}of{self.shard[1]}.json"
        (self.out / name).write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
        print(f"CHECK {self.number} {self.name}: {len(self.covered)} covered, {len(self.findings)} found, "
              f"{len(self.skipped)} skipped, {report['seconds']} s", "STOPPED: " + failed if failed else "", flush=True)
        return report


class Bench(Report):
    """The same with an emulator in front of it."""

    def __init__(self, out, number, name, seed=1, shard=(1, 1)):
        super().__init__(out, number, name, seed, shard)
        self.walk = walking.Walk(self.folder, False)
        self.walk.problem = self.lost_way
        self.crashes = 0
        self.someone_else = False

    def lost_way(self, where, what):
        """The walk's own complaints become findings of this check."""
        self.find(where, what, area="finding the way")

    def proof(self, number):
        proof = {"steps": list(remote.trail), "front": "/".join(remote.front())}
        if number < PICTURED:
            name = f"finding-{number:02d}"
            remote.screenshot(self.folder / f"{name}.png")
            proof["picture"] = f"{self.number:02d}/{name}.png"
            tree = pages.look().told
            (self.folder / f"{name}.json").write_text(json.dumps(tree, ensure_ascii=False))
        return proof

    # ---- the app ----

    def fresh(self, library=True, videos=VIDEOS):
        """As newly installed, allowed what the owner allows it, with the made-up library read in."""
        shell("pm clear " + remote.APP)
        for permission in ("READ_MEDIA_VIDEO", "READ_MEDIA_IMAGES", "POST_NOTIFICATIONS", "READ_EXTERNAL_STORAGE"):
            shell(f"pm grant {remote.APP} android.permission.{permission} 2>/dev/null")
        shell(f"appops set {remote.APP} MANAGE_EXTERNAL_STORAGE allow")
        remote.like_a_tv()
        remote.open_app()
        time.sleep(8)
        if library:
            self.library(videos)
        self.walk.started = remote.alive()

    def library(self, videos=VIDEOS):
        """The made-up library, read in if it isn't yet."""
        if ask("library").get("matched", 0) >= videos - 1:
            return
        ask("setup", roots=ROOTS)
        known = walking.wait_for_library(videos)
        if known.get("videos", 0) < videos:
            raise SystemExit(f"The made-up library never came in: {known}")

    def restart(self):
        ms = remote.open_app()
        remote.in_front()
        time.sleep(4)
        self.walk.started = remote.alive()
        return ms

    def alive(self, where):
        """The app is still the one that was started; a crash or freeze becomes a finding, and it is started again."""
        now = remote.alive()
        if now and now == self.walk.started:
            return True
        remote.still_there()
        log = adb("logcat", "-d", "-v", "threadtime", timeout=120)
        faults = monkey.faults(log)[self.crashes:]
        self.crashes += len(faults)
        for fault in faults:
            self.find(where, f"{fault['kind']}: {fault['what']} {fault['frame']}", area="crash", serious=True,
                      key="crash|" + (fault["frame"] or fault["what"]), evidence={"log": fault["log"]})
        if not faults:
            why = shell(f"dumpsys activity exit-info {remote.APP} | grep -m3 -E 'reason=|description='")
            starved = "the emulator ran out of memory and Android ended it" if "LOW_MEMORY" in why else ""
            self.find(where, "the app went away: " + " ".join(why.split())[:300], area="crash", serious=True,
                      emulator=starved)
        self.restart()
        return False

    def swallowed(self):
        """Errors of the app's own that Android caught and only wrote in its log: nothing crashes, something is lost."""
        for where, what, lines in swallowed(adb("logcat", "-d", "-v", "threadtime", timeout=120)):
            self.find("Behind the scenes", f"{what} at {where}, which Android swallowed", area="crash",
                      key="swallowed|" + where, evidence={"log": lines})

    def film(self, words="Orchard", wait=9):
        """A title of the made-up library, playing."""
        if not walking.opened(words):
            return False
        press("ok", pause=3)
        if focus().startswith("people.watch"):
            press("ok", pause=3)
        until = time.time() + 30
        while time.time() < until and remote.playing()[0] != "playing":
            time.sleep(1)
        time.sleep(max(0, wait - 3))
        return remote.playing()[0] == "playing"

    def out_of_player(self):
        for _ in range(6):
            if remote.front()[1] != "PlayerActivity":
                return True
            press("back", pause=1.5)
        self.find("The player", "Back never left it", area="player")
        remote.open_again()
        return False

    def first_user(self):
        """The one the library was made for watches again: a guest, chosen by chance, has neither Files nor Settings."""
        if self.someone_else:
            ask("person", what="watch_as", who="1")
            self.someone_else = False
            time.sleep(6)
            remote.in_front()

    def home(self):
        remote.open_again()
        remote.in_front()
        self.first_user()
        self.walk.place("home")
        settled()

    def tab(self, place, tag):
        """A page's tab opened, with the remote on it: tab("settings", "settings.tab.3")."""
        # Settings, Files and Search are left for another page first: place() would find their own tab row, not the bar
        remote.open_again()
        remote.in_front()
        self.first_user()
        if not self.walk.place(place):
            return False
        settled()
        kind = tag.rpartition(".")[0] + "."
        for key in ("down", "up", "up", "up"):
            if focus().startswith(kind):
                break
            press(key)
        for _ in range(9):
            at = focus()
            if at == tag:
                settled()
                return True
            if not at.startswith(kind):
                break
            press("right" if number_of(at) < number_of(tag) else "left")
        self.find(place, f"the tab {tag} was never reached; the remote is on {focus()}", area="finding the way")
        return False

    def look(self, wait=True):
        if wait:
            settled(5)
        return pages.look()


def number_of(tag):
    """The place in its row of "settings.tab.5" or "semantic:tabs.2"."""
    return int(re.sub(r"[^0-9]", "", tag.rpartition(".")[2]) or 0)


def prefs():
    """The app's settings as it keeps them, by name."""
    return remote.from_app("prefs", "health-prefs.json")


def watched():
    """What the focus and the frames did since the last time of asking."""
    return remote.from_app("watched", "health-watch.json")
