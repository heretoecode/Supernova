"""Check 36: backup and restore.

Users, tags, watched films, places and settings are made; Back up now saves them; the app is wiped as if newly
installed, and the backup is put back through Settings › System › Restore. What comes back is compared piece by piece
with what was saved. Then a backup written by 0.159.3 is put back, and five damaged ones, each of which must be refused
in words, with nothing here changed.
"""
import io
import time
import zipfile
from pathlib import Path

import cinema
import page as pages
import remote
import walk as walking
from bench import prefs
from remote import adb, ask, focus, press, shell

FOLDER = "/sdcard/Download/Supernova/Backups"
OLD = Path(__file__).resolve().parents[3] / "src/test/resources/backup-0.159.3/backup.zip"
NOW, RESTORE = "settings.preference.supernova_backup_now", "settings.preference.supernova_restore"
#: Settings as an owner might leave them, away from how they come: name, kind, value.
CHANGED = [("supernova_start_earlier", "words", "30"), ("preview_subtitles_by_default", "switch", "true"),
           ("prefer_original_audio_track", "switch", "false"), ("supernova_sdh_subtitles", "words", "prefer")]
#: What belongs to this moment or this television, and is rightly not brought back.
OWN = ("last", "tried", "stamp", "time", "_at", "version", "cache", "count", "session", "setup", "scan", "migrat",
       "restore", "reopen", "onboarding", "backup", "epoch", "revision", "viewer", "folder", "roots", "seen", "report")


#: How the app says that a backup isn't put back.
REFUSED = ("couldn't", "Couldn’t", "can't be", "damaged", "isn't a", "Didn't finish", "Didn’t finish")


def backups():
    return shell(f"ls -t {FOLDER} 2>/dev/null").split("\n")


def state():
    """What a backup must bring back."""
    told = remote.from_app("titles", "health-titles.json")
    kept = remote.from_app("person", "health-people.json", what="told")
    films = told.get("films", []) + told.get("episodes", [])
    return {"places": {one["file"]: one["resume"] for one in films if one.get("resume")},
            "watched": sorted(one["file"] for one in films if one.get("watched")),
            "users": sorted((one["name"], one["kind"]) for one in kept.get("users", [])),
            "tags": sorted(row.get("name", "") for row in kept.get("kept", {}).get("tags", [])),
            "titles of users": len(kept.get("kept", {}).get("title_users", [])),
            "titles with tags": len(kept.get("kept", {}).get("title_tags", [])),
            "settings": {name: value for name, value in prefs().items() if not any(one in name.lower() for one in OWN)}}


def lost(before, after):
    """What a restore didn't bring back: [words]. Pure."""
    wrong = []
    for name in before:
        if name in ("places", "settings"):
            gone = [f"{key.rpartition('/')[2]}: {value} → {after[name].get(key)}" for key, value in before[name].items()
                    if (abs(after[name].get(key, 0) - value) > 1500 if name == "places" else after[name].get(key)
                        != value)]
        else:
            gone = [f"{before[name]} → {after[name]}"] if before[name] != after[name] else []
        if gone:
            wrong.append(f"{name}: " + "; ".join(gone[:8])[:500])
    return wrong


class Backups:
    def __init__(self, bench):
        self.bench = bench

    def row(self, tag):
        if self.bench.tab("settings", "settings.tab.5") and pages.reach(tag, limit=50) is not None:
            press("ok", pause=1.5)
            return True
        self.bench.find("Settings › System", f"{tag} was not reached", area="finding the way")
        return False

    def lived_in(self):
        ask("people")
        for film, second in (("The Copper Orchard", 40), ("The Silent Ferry", 60)):
            if walking.opened(film):
                press("ok", pause=3)
                if cinema.started(40):
                    cinema.choose("place", second * 1000)
                    time.sleep(8)
                self.bench.out_of_player()
        for name, kind, value in CHANGED:
            ask("pref", name=name, kind=kind, value=value)
        time.sleep(4)

    def saved(self):
        """Back up now; the new file's name."""
        before = set(backups())
        self.bench.did("Back up now")
        if not self.row(NOW):
            return ""
        until = time.time() + 120
        while time.time() < until:
            new = [name for name in backups() if name and name not in before]
            if new:
                time.sleep(4)
                return new[0]
            time.sleep(2)
        self.bench.find("Settings › System › Back up now", "no backup is in the folder after two minutes: "
                        + " | ".join(remote.words()[0])[:300], area="settings", serious=True)
        return ""

    def put_back(self, where):
        """Restore › the newest › Restore this backup › Restore. True when it says that it is done."""
        if not self.row(RESTORE):
            return False
        time.sleep(3)
        press("ok", pause=3)
        if pages.reach("backup.review.restore", limit=10) is None:
            return False
        press("ok", pause=1.5)
        ask_first = pages.reach(lambda view: view.focusable and view.says_all().strip() == "Restore", limit=8)
        if ask_first is None:
            self.bench.find(where, "it isn't asked whether to restore", area="settings")
            return False
        press("ok", pause=3)
        until = time.time() + 240
        while time.time() < until:
            said = " | ".join(remote.words()[0])
            if "Restart now" in said:
                if pages.reach(lambda view: view.focusable and "Restart now" in view.says_all(), limit=12):
                    press("ok", pause=8)
                self.bench.restart()
                return True
            if any(word in said for word in REFUSED):
                return False
            time.sleep(2)
        return False

    def why(self, name):
        """The same steps taken by the app's own code, with the failure that Settings keeps to itself."""
        return {"the app's own code says": remote.job("restore", limit=200, file=f"{FOLDER}/{name}")}

    def round_trip(self):
        self.lived_in()
        before = state()
        name = self.saved()
        if not name:
            return
        self.bench.measured["the backup, bytes"] = int(shell(f"stat -c %s '{FOLDER}/{name}'").strip() or 0)
        self.bench.fresh()
        where = "A backup put back on a fresh install"
        self.bench.did(where)
        if not self.put_back(where):
            self.bench.find(where, "the restore never says that it is done: " + " | ".join(remote.words()[0])[:300],
                            area="settings", serious=True, evidence=self.why(name))
            return
        self.bench.library()
        time.sleep(15)
        for words in lost(before, state()):
            self.bench.find(where, "not brought back, " + words, area="settings", serious=True,
                            key="restore|" + words.partition(":")[0])
        self.bench.alive(where)

    def older(self):
        where = "A backup of 0.159.3 put back"
        self.bench.did(where)
        shell(f"rm -f {FOLDER}/*.zip")
        adb("push", str(OLD), f"{FOLDER}/Supernova-old.zip")
        if not self.put_back(where):
            self.bench.find(where, "it isn't put back: " + " | ".join(remote.words()[0])[:300], area="settings",
                            evidence=self.why("Supernova-old.zip"))
        self.bench.alive(where)

    def damaged(self):
        for called, body in broken(OLD.read_bytes()).items():
            where = f"A damaged backup, {called}"
            self.bench.did(where)
            shell(f"rm -f {FOLDER}/*.zip")
            file = self.bench.folder / "damaged.zip"
            file.write_bytes(body)
            adb("push", str(file), f"{FOLDER}/Supernova-damaged.zip")
            before = state()
            if self.put_back(where):
                self.bench.find(where, "it is put back as if nothing were wrong with it", area="settings",
                                serious=True)
            said = " | ".join(remote.words()[0])
            if not any(word in said.lower() for word in ("couldn", "damaged", "can't", "can’t", "isn", "not a",
                                                         "could not", "no backups")):
                self.bench.find(where, "it isn't said that the backup can't be used: " + said[:300], area="settings")
            for words in lost(before, state()):
                self.bench.find(where, "it changed something here: " + words, area="settings", serious=True)
            press("back", "back", pause=1)
            self.bench.alive(where)


def broken(good):
    """{what is wrong: the file} made from a good backup. Pure."""
    swapped = io.BytesIO()
    with zipfile.ZipFile(io.BytesIO(good)) as from_, zipfile.ZipFile(swapped, "w") as into:
        for name in from_.namelist():
            body = from_.read(name)
            into.writestr(zipfile.ZipInfo(name), body[:len(body) // 2] if name.endswith(".json") else body)
    middle = bytearray(good)
    middle[len(good) // 2:len(good) // 2 + 64] = bytes(64)
    other = io.BytesIO()
    with zipfile.ZipFile(other, "w") as into:
        into.writestr(zipfile.ZipInfo("holiday.txt"), "nothing of Supernova's")
    return {"cut short": good[:len(good) // 2], "with a hole in it": bytes(middle), "empty": b"",
            "its lists cut in half": swapped.getvalue(), "someone else's zip": other.getvalue()}


def run(bench):
    bench.fresh()
    shell(f"mkdir -p {FOLDER}")
    check = Backups(bench)
    try:
        check.round_trip()
        check.older()
        check.damaged()
        print("the remote ends on", focus())
    finally:
        shell(f"rm -f {FOLDER}/*.zip")
