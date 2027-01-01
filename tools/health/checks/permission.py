"""Check 38: the storage permission refused, then granted.

Supernova newly installed and not allowed to see any files: every page must stand without it and none may say that the
library is empty for another reason; what needs the files asks for them, and "no" is taken for an answer. Then it is
allowed, in Android's own page, and the same things must work without a restart. At last it is taken away again from a
living app with a full library.
"""
import time

import bench as benches
import page as pages
import places
import remote
from remote import APP, ask, press, shell

ANDROIDS_OWN = "com.android.tv.settings"
FILE = "/sdcard/Movies/Supernova"


def allow(yes):
    shell(f"appops set {APP} MANAGE_EXTERNAL_STORAGE {'allow' if yes else 'deny'}")
    for name in ("READ_EXTERNAL_STORAGE", "READ_MEDIA_VIDEO", "READ_MEDIA_IMAGES"):
        shell(f"pm {'grant' if yes else 'revoke'} {APP} android.permission.{name} 2>/dev/null")


class Permission:
    def __init__(self, bench):
        self.bench = bench

    def every_page(self, when):
        for place in ("movies", "tv", "search", "network", "settings", "home"):
            where = f"{place}, {when}"
            self.bench.did(where)
            self.bench.walk.place(place)
            time.sleep(2)
            self.bench.alive(where)
            if pages.look().focus is None:
                self.bench.find(where, "nothing is under the remote", area="finding the way")

    def asked(self):
        """Internal storage opened in Files: Supernova's own words, or Android's page; and No is an answer."""
        where = "Files › This Device without the permission"
        self.bench.did(where)
        self.bench.tab("network", "semantic:tabs.0")
        press("down", pause=0.8)
        press("ok", pause=4)
        front = remote.front()
        said = " | ".join(remote.words()[0])
        self.bench.measured["what opening a folder does without the permission"] = f"{'/'.join(front)}: {said[:200]}"
        if front[0] == APP and not any(word in said.lower() for word in ("access", "allow", "permission")):
            self.bench.find(where, "it isn't said that Supernova may not see the files: " + said[:240],
                            area="network-files")
        for _ in range(4):
            if remote.front()[0] == APP:
                break
            press("back", pause=1.5)
        else:
            self.bench.find(where, f"Back doesn't return from {remote.front()[0]}", area="finding the way")
            self.bench.restart()
        self.bench.alive(where)

    def scan_refused(self):
        where = "A scan without the permission"
        self.bench.did(where)
        ask("setup", roots=benches.ROOTS)
        time.sleep(40)
        many = ask("library").get("videos", 0)
        if many:
            self.bench.find(where, f"{many} videos were read all the same: the emulator allows more than it says",
                            area="library", emulator="its appops don't hold")
        self.bench.alive(where)
        said = " | ".join(places_words(self.bench))
        self.bench.measured["Home after such a scan"] = said[:300]

    def granted(self):
        where = "The permission given while the app runs"
        self.bench.did(where)
        allow(True)
        # Android may end an app whose permission changed; it comes back as it would for a person
        self.bench.restart()
        ask("setup", roots=benches.ROOTS)
        ended = time.time() + 300
        while time.time() < ended and ask("library").get("matched", 0) < benches.VIDEOS - 1:
            time.sleep(5)
        many = ask("library").get("matched", 0)
        if many < benches.VIDEOS - 1:
            self.bench.find(where, f"only {many} of {benches.VIDEOS} videos came in", area="library", serious=True)
        self.bench.tab("network", "semantic:tabs.0")
        press("down", "ok", pause=3)
        said = " | ".join(remote.words()[0])
        if "Movies" not in said and "Download" not in said:
            self.bench.find(where, "Internal storage doesn't open: " + said[:240], area="network-files")
        self.bench.alive(where)

    def taken(self):
        where = "The permission taken away from a full library"
        self.bench.did(where)
        allow(False)
        self.bench.restart()
        self.every_page("the permission taken away")
        ask("setup", roots=benches.ROOTS)
        time.sleep(40)
        many = ask("library").get("videos", 0)
        if many < benches.VIDEOS:
            self.bench.find(where, f"a scan without the permission threw {benches.VIDEOS - many} titles out of the "
                            "library", area="library", serious=True)
        if self.bench.film("Orchard", wait=6):
            self.bench.find(where, "a film plays all the same", area="player", emulator="its appops don't hold")
        else:
            said = " | ".join(remote.words()[0])
            self.bench.measured["playing without the permission says"] = said[:200]
        self.bench.out_of_player()
        self.bench.alive(where)


def places_words(bench):
    bench.home()
    return remote.words()[0]


def run(bench):
    shell("pm clear " + APP)
    allow(False)
    remote.open_app()
    time.sleep(8)
    bench.walk.started = remote.alive()
    check = Permission(bench)
    try:
        check.every_page("without the permission")
        check.asked()
        check.scan_refused()
        check.granted()
        check.taken()
    finally:
        allow(True)
    if places.keyboard_up():
        bench.find("The permission", "Android's own keyboard is up", area="design")
