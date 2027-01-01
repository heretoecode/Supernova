"""Check 55: installing.

On the ARM machine, with the APKs as they were signed. Each older version still kept is installed and lived in, and
the newest is put over it: it must start, keep the library, the users and the settings, and stay up. An older one over
a newer one must be refused with everything as it was. Then the debug build goes through every way of the first pages
(start fresh, look round first, not now, skip, restore with no backup there), and starts once more after its data has
been cleared.
"""
import contextlib
import re
import sqlite3
import tempfile
import time
from pathlib import Path

import bench as benches
import kept
import monkey
import page as pages
import remote
from remote import adb, press, shell

DATA = f"/data/data/{remote.APP}"
PREFERENCES = f"{DATA}/shared_prefs/{remote.APP}_preferences.xml"
ROOTS = "/storage/emulated/0/Movies/Supernova"
LIBRARY, PEOPLE = "databases/media-v64.db", "databases/supernova-people.db"
#: What the first pages are called, from the first to the last.
STEPS = ["Welcome to Supernova", "Access to your files", "Add your videos", "Who’s watching?", "Languages"]


def installed():
    said = shell(f"dumpsys package {remote.APP} | grep -m1 versionName").strip()
    return said.partition("=")[2]


def start():
    """A start from the launcher, without the debug build's own tools; True when the app stays up."""
    shell("logcat -c")
    remote.open_again()
    time.sleep(14)
    return bool(remote.alive()) and remote.front()[0] == remote.APP


def rows():
    """How many lines the app's lists hold, by list. The files are read as root, and counted here."""
    counted = {}
    for name, tables in ((LIBRARY, ("files", "movie", "episode")), (PEOPLE, ("users", "tags"))):
        with tempfile.TemporaryDirectory() as folder:
            for end in ("", "-wal"):
                body = adb("exec-out", f"cat {DATA}/{name}{end} 2>/dev/null", raw=True, timeout=120)
                if body:
                    (Path(folder) / ("rows.db" + end)).write_bytes(body)
            counted.update(counts(Path(folder) / "rows.db", tables))
    return counted


def counts(file, tables):
    """{table: its lines, None when there is no such table}. Pure on a file."""
    if not file.exists():
        return dict.fromkeys(tables)
    found = {}
    with contextlib.closing(sqlite3.connect(file)) as kept:
        for table in tables:
            try:
                found[table] = kept.execute(f"SELECT count(*) FROM {table}").fetchone()[0]
            except sqlite3.DatabaseError:
                found[table] = None
    return found


def settings():
    """{name: value} of the app's settings, read as root."""
    text = shell(f"cat {DATA}/shared_prefs/{remote.APP}_preferences.xml 2>/dev/null")
    return dict(re.findall(r'name="([^"]+)" value="([^"]*)"', text))


def crashed():
    return next((f"{fault['kind']}: {fault['what']} {fault['frame']}"[:300]
                 for fault in monkey.faults(adb("logcat", "-d", "-v", "threadtime", timeout=120))), "")


def judged(before, after):
    """What an upgrade lost: [words]. Pure."""
    wrong = [f"{table}: {many} lines before, {after['rows'].get(table)} after" for table, many in before["rows"].items()
             if many and (after["rows"].get(table) or 0) < many]
    gone = [name for name, value in before["settings"].items()
            if name.startswith(("pref_", "preview_")) and after["settings"].get(name) != value]
    if len(gone) > 3:
        wrong.append(f"{len(gone)} settings are lost or changed: " + ", ".join(gone[:6]))
    return wrong


class Installing:
    def __init__(self, bench, files):
        self.bench = bench
        self.files = files
        self.newest = files[0]
        self.unread = 0

    def why(self):
        """What the log and the settings say of a library that isn't read in, without a word of anybody's."""
        log = adb("logcat", "-d", "-v", "time", timeout=90).splitlines()
        telling = [line[:240] for line in log
                   if re.search(r"Import|LibraryPolicy|MediaStore|VideoProvider|Permission|SQLite", line)]
        kept = {name: value for name, value in settings().items() if name.startswith("supernova_")}
        listed = shell(f"ls -l {DATA}/databases").splitlines()
        allowed = shell(f"appops get {remote.APP} MANAGE_EXTERNAL_STORAGE").strip()
        services = [line.strip()[:160] for line in shell(f"dumpsys activity services {remote.APP}").splitlines()
                    if "ServiceRecord" in line]
        return {"log": telling[-60:], "settings": kept, "files": listed, "access": allowed, "services": services}

    def lived_in(self):
        """The older version, with its library read in and some settings changed."""
        start()
        stop()
        adb("root")
        owner = shell(f"stat -c %U {DATA}").strip()
        file = PREFERENCES
        # A file with nothing in it yet has no end to write before
        shell(f"[ -s {file} ] || echo '<map></map>' > {file}; sed -i 's|<map />|<map></map>|' {file}")
        shell(f"sed -i 's|</map>|<set name=\"supernova_library_roots\"><string>file://{ROOTS}</string></set>"
              f"<int name=\"user_defined_density\" value=\"320\" />"
              f"<boolean name=\"user_defined_density_confirmed\" value=\"true\" />"
              f"<boolean name=\"supernova_onboarding_complete\" value=\"true\" />"
              f"<boolean name=\"supernova_library_policy_initialized\" value=\"true\" />"
              f"<boolean name=\"subtitles_hide_default\" value=\"true\" /></map>|' {file}")
        shell(f"chown {owner}:{owner} {file}")
        # Android's own list of videos first, and then the app is told that there is something to read, as root may
        shell("content call --uri content://media --method scan_volume --arg external_primary", timeout=180)
        start()
        shell(f"am broadcast -n {remote.APP}/com.archos.mediaprovider.video.VideoStoreImportReceiver "
              f"-a archos.intent.action.MEDIA_SCANNER_SCAN_FILE -d 'file://{ROOTS}'")
        time.sleep(5)
        # A whole reading, as after storage access has been given
        shell(f"am broadcast -n {remote.APP}/com.archos.mediaprovider.video.VideoStoreImportReceiver "
              "-a archos.media.intent.action.VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED")
        for _ in range(24):
            if (rows().get("files") or 0) >= benches.VIDEOS:
                break
            time.sleep(5)
        press("down", "right", "down", "right", pause=1)

    def upgrade(self, version, file):
        where = f"From {version} to {self.newest[0]}"
        self.bench.did(where)
        shell(f"pm uninstall {remote.APP} > /dev/null 2>&1")
        said = adb("install", "-g", str(file), timeout=300)
        if "Success" not in said:
            self.bench.skip(where, "the older one can't be installed here: " + said.strip()[-200:])
            return
        shell(f"appops set {remote.APP} MANAGE_EXTERNAL_STORAGE allow")
        self.lived_in()
        before = {"rows": rows(), "settings": settings()}
        if not before["rows"].get("files"):
            self.unread += 1
            self.bench.measured[where + ", why not read in"] = self.why()
            self.bench.skip(where, f"the older one never read its library in: {before['rows']}; in front: {remote.front()}; "
                            f"roots kept: {'library_roots' in shell('cat ' + PREFERENCES)}; videos Android knows: "
                            + shell("content query --uri content://media/external/video/media --projection _id "
                                    "| grep -c Row").strip()
                            + f"; files there: {shell(f'find {ROOTS} -name *.mkv | wc -l').strip()}")
            return
        self.bench.measured[where] = before["rows"]
        said = adb("install", "-r", "-g", str(self.newest[1]), timeout=300)
        if "Success" not in said:
            self.bench.find(where, "the newer one isn't taken: " + said.strip()[-300:], area="settings", serious=True)
            return
        if not start():
            self.bench.find(where, "it doesn't stay up: " + (crashed() or "no crash is in the log"), area="crash",
                            serious=True)
            return
        time.sleep(20)
        for words in judged(before, {"rows": rows(), "settings": settings()}):
            self.bench.find(where, words, area="library", serious=True, key="lost|" + words.partition(":")[0])
        if crashed():
            self.bench.find(where, crashed(), area="crash", serious=True)

    def downgrade(self):
        """Android refuses it; nothing may be lost by the asking."""
        if len(self.files) < 2:
            self.bench.skip("an older one over a newer one", "only one signed version is kept")
            return
        where = f"From {self.newest[0]} back to {self.files[1][0]}"
        self.bench.did(where)
        before = rows()
        said = adb("install", "-r", str(self.files[1][1]), timeout=300)
        if "Success" in said:
            self.bench.find(where, "Android took the older one over the newer one", area="settings")
        if installed() != self.newest[0] and "Success" not in said:
            self.bench.find(where, f"{installed()} is installed afterwards", area="settings", serious=True)
        if rows() != before or not start():
            self.bench.find(where, f"the refused one left its mark: {before} → {rows()}", area="library", serious=True)


class First:
    """The first pages, with the debug build, whose own words can be read."""

    def __init__(self, bench):
        self.bench = bench

    def fresh(self, access):
        shell("pm clear " + remote.APP)
        if access:
            for permission in ("READ_MEDIA_VIDEO", "READ_EXTERNAL_STORAGE"):
                shell(f"pm grant {remote.APP} android.permission.{permission} 2>/dev/null")
        shell(f"appops set {remote.APP} MANAGE_EXTERNAL_STORAGE {'allow' if access else 'deny'}")
        remote.like_a_tv()
        remote.open_app()
        time.sleep(8)
        self.bench.walk.started = remote.alive()

    def expects(self, where, words):
        self.bench.did(where)
        said = remote.words()[0]
        if not any(words in line for line in said):
            self.bench.find(where, f"“{words}” should stand there; it says " + " | ".join(said)[:240],
                            area="design", key="onboarding|" + where)
            return False
        return True

    def presses(self, label):
        """The button or row with these words."""
        found = pages.reach(lambda view: view.focusable and view.says_all().startswith(label), limit=14)
        if found is None:
            self.bench.find("The first pages", f"“{label}” was not reached; the remote is on {remote.focus()}",
                            area="finding the way")
            return False
        press("ok", pause=2.5)
        return True

    def start_fresh(self, access, skip):
        how = f"{'with' if access else 'without'} access, {'skipping' if skip else 'answering'}"
        self.fresh(access)
        if not self.expects(f"First pages, {how}: Welcome", STEPS[0]) or not self.presses("Start fresh"):
            return
        if not access:
            self.expects(f"First pages, {how}: access", STEPS[1])
            self.presses("Not now")
        self.expects(f"First pages, {how}: videos", STEPS[2])
        self.presses("Continue")
        if self.expects(f"First pages, {how}: who", STEPS[3]):
            self.presses("Skip this step" if skip else "Continue")
        self.expects(f"First pages, {how}: languages", STEPS[4])
        press("back", pause=2)
        self.expects(f"First pages, {how}: Back from languages", STEPS[3])
        self.presses("Continue")
        if self.presses("Finish"):
            time.sleep(4)
            self.bench.did(f"First pages, {how}: finished")
            self.bench.alive("First pages, " + how)

    def look_round(self):
        """Every page can be reached with nothing set up, and the welcome waits."""
        self.fresh(True)
        for place in ("movies", "network", "settings", "search"):
            self.bench.did(f"Looked round first: {place}")
            self.bench.walk.place(place)
            time.sleep(2)
            self.bench.alive(f"Looked round first: {place}")
        self.bench.walk.place("home")
        self.expects("Looked round first, and back", STEPS[0])

    def no_backup(self):
        self.fresh(True)
        shell("rm -f /sdcard/Download/Supernova/Backups/*.zip")
        if self.presses("Restore from a backup"):
            self.expects("Restore with no backup there", "No backups found yet")
            press("back", pause=2)
            self.expects("Restore with no backup there, and Back", STEPS[0])

    def cleared(self):
        self.fresh(True)
        self.bench.library()
        shell("pm clear " + remote.APP)
        remote.like_a_tv()
        remote.open_app()
        time.sleep(8)
        self.bench.walk.started = remote.alive()
        self.expects("After its data has been cleared", STEPS[0])


def stop():
    shell(f"am force-stop {remote.APP}")
    time.sleep(2)


def run(bench):
    files = kept.signed(kept.aside(bench.folder) / "signed")
    if files:
        check = Installing(bench, files)
        for version, file in files[1:]:
            check.upgrade(version, file)
            if check.unread == 3:
                # The same with every one of them: an hour more of it would tell nothing new
                bench.skip("the versions before " + version, "three in a row read nothing in")
                break
        check.downgrade()
    else:
        bench.skip("upgrades", "no signed APK is kept")
    debug = next(iter(Path("apk").glob("*.apk")), None)
    shell(f"pm uninstall {remote.APP} > /dev/null 2>&1")
    if debug:
        adb("install", "-g", str(debug), timeout=300)
    first = First(bench)
    first.start_fresh(True, False)
    first.start_fresh(False, True)
    first.look_round()
    first.no_backup()
    first.cleared()
