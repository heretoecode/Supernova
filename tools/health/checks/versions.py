"""Check 47: other versions of Android.

The app is installed as new on an older Android, a newer one and the newest: every main place opens, nothing is under no
remote, a film plays and is left, a setting lives through a restart, a scan finds the library, a backup is written, and
the permission asked for is the one this version knows. What only these Androids write in their log about the app is
kept.
"""
import re
import time

import bench as benches
import places
import remote
from remote import adb, ask, shell

PAGES = ("HOME", "LIBRARY", "DETAILS", "SEARCH", "FILES", "SETTINGS")


def complaints(log):
    """Lines in which Android itself says the app does something it won't allow for much longer. Pure."""
    told = re.compile(r"(SecurityException|not allowed|denied|hidden (api|field|method)|"
                      r"deprecat\w+ .*(removed|blocked)|"
                      r"ForegroundService\w*Exception|BackgroundActivityStart)", re.I)
    found = []
    for line in log.splitlines():
        if remote.APP not in line or "HealthProbe" in line:
            continue
        match = told.search(line)
        plain = re.sub(r"\d+", "#", line.partition(": ")[2])[:160]
        if match and plain not in found:
            found.append(plain)
    return found


def run(bench):
    version = shell("getprop ro.build.version.release") or "?"
    level = shell("getprop ro.build.version.sdk") or "?"
    bench.measured["Android"] = f"{version} (API {level})"
    called = f"Android {version}"
    # The newer Androids come as phones only, and on a phone NOVA first asks for a size; no TV ever sees that question
    ask("pref", name="user_defined_density", kind="number", value="320")
    ask("pref", name="user_defined_density_confirmed", kind="switch", value="true")
    adb("logcat", "-c")
    found = ask("library").get("videos", 0)
    bench.did(f"{called}: the library is read in")
    if found < benches.VIDEOS:
        bench.find(f"{called}: scanning", f"{found} of {benches.VIDEOS} videos are found", area="library", serious=True)
    before = len(bench.findings)
    for place, page in places.visit(bench, lambda one: one.sheet in PAGES):
        bench.did(f"{called}: {place.name}")
        places.judged(bench, place.name, page)
    bench.did(f"{called}: a film")
    if bench.film(wait=14):
        began = remote.playing()[1]
        time.sleep(5)
        if remote.playing()[1] <= began:
            bench.find(f"{called}: the player", "the film stands still", area="player", serious=True)
    else:
        bench.find(f"{called}: the player", "no film plays", area="player", serious=True)
    bench.out_of_player()
    ask("pref", name="supernova_health_mark", kind="words", value="kept")
    ask("backup")
    time.sleep(15)
    bench.did(f"{called}: a backup")
    if not shell("find /sdcard/Download/Supernova/Backups -name '*.zip' 2>/dev/null"):
        bench.find(f"{called}: backup", "no backup is written", area="settings", serious=True)
    bench.restart()
    bench.did(f"{called}: a setting after a restart")
    if benches.prefs().get("supernova_health_mark") != "kept":
        bench.find(f"{called}: settings", "a setting is lost in a restart", area="settings", serious=True)
    told = complaints(adb("logcat", "-d", timeout=120))
    bench.measured["what Android says of the app"] = told[:30]
    if int(level) < 33 if level.isdigit() else False:
        for one in bench.findings[before:]:
            one["what"] += f" (on Android {version}, an ordinary image, not a television's)"
    bench.alive(called)
