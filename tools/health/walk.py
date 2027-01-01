#!/usr/bin/env python3
"""The health check's walk (0.160.3 items 1 and 3): every page with the remote's keys, in the app's order.

On each page it moves about, notes where the focus went and what the page cost in memory, takes a picture, presses Back
and measures again. Afterwards the heap is searched for pages that were kept, and the probe lists every disk, database
or network use on the screen's own thread. It reports; it never decides (tools/health/limits.py does).
"""
import argparse
import io
import json
import re
import subprocess
import time
import zipfile
from pathlib import Path

import drawing
import remote
from remote import ask, focus, memory, press, settled, shell, state

BAR = "semantic:topnav."
TABS = "semantic:tabs."
PLAY = "semantic:details.action.play"
SETTINGS_TABS = "settings.tab."
PLACES = ["home", "movies", "tv", "custom", "network", "search", "settings"]
NAMES = {"home": "Home", "movies": "Movies", "tv": "TV Shows", "custom": "Your own page", "network": "Files",
         "search": "Search", "settings": "Settings"}
CLOCK = ("event", "utc_ms", "elapsed_ms", "sequence", "pid", "process", "session", "app_session", "app_version",
         "severity", "trace", "trace_origin")
WANDER = ["down", "right", "right", "down", "right", "left", "down", "down", "up"]
#: What a page may weigh, as in the app's own report (#284).
MOST_MB = 450


class Walk:
    def __init__(self, out, heaps, searches=1):
        self.out = out
        self.heaps = heaps
        self.searches = searches
        self.stops = []
        self.problems = []
        self.dumps = []
        self.started = remote.alive()
        (out / "pictures").mkdir(parents=True, exist_ok=True)

    def problem(self, where, what):
        print("PROBLEM", where, "-", what, flush=True)
        self.problems.append({"where": where, "what": what})

    def living(self, where):
        """The app is still the one the walk began with; if not, it crashed or was killed on this page."""
        now = remote.alive()
        if now != self.started:
            remote.still_there()
            self.problem(where, f"the app went away (process {self.started} became {now or 'none'})")
            shell("am start -W -n " + remote.MAIN, timeout=120)
            time.sleep(5)
            self.started = remote.alive()

    def to_bar(self, where):
        """Back goes to the top bar from anywhere on a page; from deeper pages it takes a few."""
        if not remote.in_front(4):
            # One Back too many on Home closes it: these presses would all go to Android's own home screen
            remote.open_again()
            remote.in_front()
        for _ in range(8):
            if focus().startswith(BAR):
                return True
            press("back", pause=1.0)
            if not remote.alive() or not state():
                self.living(where)
        self.problem(where, "eight presses of Back did not reach the top bar; focus is on " + focus())
        return False

    def place(self, name):
        """Along the top bar to a place, and wait for its page."""
        self.to_bar(name)
        for _ in range(len(PLACES) + 1):
            at = focus()
            if at == BAR + "home":
                break
            # 0.161: the user icon stands left of Home
            press("right" if at == BAR + "user" else "left")
        for _ in range(PLACES.index(name)):
            before = focus()
            press("right")
            if focus() == before:
                # Run 22 ended one place short: a press that does nothing is a finding of its own, not a lost page.
                self.problem(NAMES[name], "a press along the top bar did nothing at " + before)
                press("right")
        if not arrived(BAR + name):
            self.problem(NAMES[name], "the top bar never reached it; focus is on " + focus())
            return False
        # The library pages open by themselves once the remote rests on them; the tools wait for OK
        if name in ("settings", "network", "search"):
            press("ok")
        else:
            time.sleep(1.5)
        return True

    def wander(self, where, keys):
        """Presses the keys one by one; each must leave the focus somewhere, and never in the top bar unasked."""
        path = []
        for key in keys:
            press(key)
            now = state()
            at = focus(now)
            path.append(f"{key} → {at}"[:110])
            if now and not now.get("focus"):
                self.problem(where, f"nothing has focus after {key}")
            if at.startswith(BAR) and key != "up":
                self.problem(where, f"{key} jumped to the top bar")
                press("down")
        return path

    def stop(self, where, keys=WANDER, picture=True):
        """What a page costs while open: how long it took to settle, its memory, a picture and the focus path."""
        now, took = settled()
        record = {"where": where, "settled_s": took, "texts": now.get("texts", 0), "page": now.get("page", "")}
        if picture:
            name = f"{len(self.stops):02d}-{where.lower().replace(' › ', '-').replace(' ', '-')}.png"
            remote.screenshot(self.out / "pictures" / name)
            record["picture"] = name
        if now.get("texts", 0) == 0:
            self.problem(where, "the page has no words on it")
        record["path"] = self.wander(where, keys)
        record["memory"] = memory()
        if self.searches > 1:
            if state():
                print(f"{where} at rest: {drawing.at_rest()} frames in 5 s", flush=True)
            else:
                try:
                    drawing.caught()
                except subprocess.TimeoutExpired as late:
                    print("  caught: no answer from Android itself:", late, flush=True)
        self.living(where)
        self.stops.append(record)
        print(where, took, record["memory"], flush=True)
        print("    " + " | ".join(record["path"]), flush=True)
        return record

    def left(self, where):
        """Back on Home: what is still held once the page is gone."""
        self.place("home")
        settled()
        time.sleep(3)
        after = memory()
        for record in self.stops:
            if record["where"].split(" › ")[0] == where and "after" not in record:
                record["after"] = after
        if self.heaps:
            target = f"/data/local/tmp/after-{len(self.dumps):02d}.hprof"
            shell(f"am dumpheap -g {remote.APP} {target}", timeout=180)
            finished(target)
            self.dumps.append({"after": where, "file": target})

    def tabbed(self, name, tabs=TABS):
        """A page with tabs (Files, Settings): each tab opened from the row, and its rows walked."""
        where = NAMES[name]
        if not self.place(name):
            return
        settled()
        opened = False
        for key in ("down", "up", "up"):
            if focus().startswith(tabs):
                break
            press(key)
        for _ in range(8):
            now = state()
            at = focus(now)
            if not at.startswith(tabs):
                # Right of the last tab is the page's own button (Scan library): the end of the row
                if not opened:
                    self.problem(where, "the tab row does not have focus; it is on " + at)
                break
            opened = True
            name = now["focus"].get("words") or at.removeprefix(tabs)
            self.stop(f"{where} › {name}", ["down", "down", "down", "down", "up"])
            for _ in range(12):
                if focus().startswith(tabs):
                    break
                press("up")
            press("right")
            if focus() == at:
                break
        self.left(where)

    def film(self):
        """The first film's Details, its tabs, then the player and back."""
        self.place("movies")
        settled()
        press("down", pause=0.8)
        for _ in range(4):
            if "Lighthouse" in focus() or "vid" in focus():
                break
            press("down", pause=0.8)
        press("ok", pause=2.0)
        self.stop("Film Details", ["right", "right", "left", "down", "right", "right", "down", "down", "up"])
        self.player("Film player")
        self.left("Film Details")

    def show(self):
        self.place("tv")
        settled()
        press("down", "down", pause=0.8)
        press("ok", pause=2.0)
        self.stop("Show Details", ["down", "right", "right", "down", "down", "right", "up"])
        self.player("Episode player")
        self.left("Show Details")

    def player(self, where):
        """Plays the test clip: starts, pauses, seeks, opens the settings panel and leaves."""
        for key in ("up", "up", "up", "left", "left", "left"):
            if focus() == PLAY:
                break
            press(key)
        if focus() != PLAY:
            self.problem(where, "Play was not reached; focus is on " + focus())
            return
        press("ok", pause=1.0)
        started = time.time()
        for _ in range(40):
            if "PlayerActivity" in shell("dumpsys activity activities | grep -m1 topResumedActivity"):
                break
            time.sleep(0.5)
        else:
            self.problem(where, "the player never opened; focus is on " + focus())
            return
        time.sleep(12)
        record = {"where": where, "opened_s": round(time.time() - started - 12, 1), "memory": memory()}
        remote.screenshot(self.out / "pictures" / f"{len(self.stops):02d}-player.png")
        press("ok", pause=1.5)
        remote.screenshot(self.out / "pictures" / f"{len(self.stops):02d}-player-controls.png")
        record["path"] = self.wander(where, ["right", "right", "left", "up", "down", "down"])
        press("play", "play", pause=1.5)
        record["playback"] = shell("dumpsys media_session | grep -m3 'state=PlaybackState'")
        self.stops.append(record)
        self.living(where)
        for _ in range(6):
            if "PlayerActivity" not in shell("dumpsys activity activities | grep -m1 topResumedActivity"):
                break
            press("back", pause=1.5)
        else:
            self.problem(where, "Back never left the player")

    def evening(self, rounds=3):
        """Home → Details → Movies → play and back, round after round (#284): what each stop weighs, in MB."""
        for number in range(1, rounds + 1):
            weights = {}

            def weigh(where):
                settled()
                time.sleep(2)
                weights[where] = memory().get("total", 0)

            self.place("home")
            press("down", "right", pause=0.8)
            weigh("Home")
            ask("open", words="Lighthouse")
            time.sleep(3)
            weigh("Details")
            self.place("movies")
            press("down", "down", "right", pause=0.8)
            weigh("Movies")
            if not opened("Orchard"):
                self.problem(f"Evening {number}", f"the film's page never came; {remote.front()} is in front")
            press("ok", pause=3)
            if focus().startswith("people.watch"):
                press("ok", pause=3)
            time.sleep(9)
            if remote.front()[1] == "PlayerActivity":
                weights["Playing"] = memory().get("total", 0)
            else:
                self.problem(f"Evening {number}", f"nothing played; {remote.front()} is in front, on {focus()}")
                print("    on the page:", json.dumps(remote.words()[0], ensure_ascii=False)[:900], flush=True)
            for _ in range(6):
                if remote.front()[1] != "PlayerActivity":
                    break
                press("back", pause=1.5)
            self.place("home")
            weigh("Home again")
            print("evening", number, json.dumps(weights), flush=True)
            for where in heavy(weights):
                self.problem(f"Evening {number}", f"{where} weighs {weights[where]} MB (limit {MOST_MB})")

    def go(self):
        self.evening()
        self.stop("Home")
        self.left("Home")
        for name in ("movies", "tv", "custom"):
            if self.place(name):
                self.stop(NAMES[name])
            self.left(NAMES[name])
        self.film()
        self.show()
        self.tabbed("network")
        # More than once when a freeze is being looked for (#340): it came once in five long walks
        for _ in range(self.searches):
            if not self.place("search"):
                break
            self.stop("Search", ["ok", "left", "ok", "down", "ok", "right", "right", "right", "right", "right", "right"])
            self.left("Search")
        self.tabbed("settings", SETTINGS_TABS)


def heavy(weights):
    """The stops over the limit the app's own report holds each page to. Pure, for its test."""
    return [where for where, weight in weights.items() if weight > MOST_MB]


def opened(words, limit=20):
    """The title's own Details are in front and hold the remote; OK pressed any sooner opened a film on Movies."""
    until = time.time() + limit
    answer = ask("open", words=words)
    while answer.get("failed") and time.time() < until:
        # The library is read afresh after a film has been watched; until then the app finds nothing in it (#340)
        time.sleep(1)
        answer = ask("open", words=words)
    until = time.time() + limit
    while time.time() < until:
        there = remote.front()[1] == "VideoDetailsActivity" and focus().startswith("semantic:details.action")
        if there and any(words in line for line in remote.words()[0]):
            return True
        time.sleep(0.5)
    print(f"  {words}: {answer}", flush=True)
    return False


def arrived(place, limit=5):
    """The remote's press has been dealt with; a busy emulator takes a moment."""
    until = time.time() + limit
    while time.time() < until:
        if focus() == place:
            return True
        time.sleep(0.3)
    return False


def finished(dump, limit=60):
    """The app stands still while its memory is written down; the walk goes on once the file has stopped growing."""
    before, until = "", time.time() + limit
    while time.time() < until:
        time.sleep(2)
        size = shell(f"stat -c %s {dump} 2>/dev/null")
        if size and size != "0" and size == before and state():
            return True
        before = size
    return False


def diary(saved):
    """The app's own diagnostics report, kept beside the walk; its events, a line each."""
    for _ in range(3):
        came = remote.job("report", limit=120)
        if not came.get("saved"):
            print("  no report:", came, flush=True)
            time.sleep(5)
            continue
        saved.write_bytes(remote.app_file("health-report.zip"))
        if zipfile.is_zipfile(saved):
            with zipfile.ZipFile(saved) as report:
                return pages(report)
        print("  not a report:", saved.read_bytes()[:200], "the app is", remote.alive() or "gone", flush=True)
        saved.unlink()
        time.sleep(5)
    return ""


def pages(report):
    """All of the diary the report holds, oldest first: a full file is set aside as events.jsonl.1, .2 and on."""
    names = [name for name in report.namelist() if re.fullmatch(r"events\.jsonl(\.\d+)?", name)]
    names.sort(key=lambda name: -int(name.rpartition(".")[2]) if name[-1].isdigit() else 0)
    return "\n".join(report.read(name).decode(errors="replace").rstrip("\n") for name in names)


def told(diary, kinds):
    """The diary's events of these kinds, a line each. Pure, for its test."""
    lines = []
    for line in diary.splitlines():
        try:
            event = json.loads(line)
        except ValueError:
            continue
        if str(event.get("event", "")).startswith(kinds):
            lines.append(json.dumps({key: value for key, value in event.items() if key != "session_id"},
                                    ensure_ascii=False)[:420])
    return lines


def failures(events):
    """What the app itself wrote down as failed: each kind once, with how often and its last facts."""
    kinds = {}
    for line in events.splitlines():
        try:
            event = json.loads(line)
        except ValueError:
            continue
        name = str(event.get("event", ""))
        if not re.search(r"fail|refused|crash|error", name):
            continue
        facts = {key: value for key, value in event.items() if key not in CLOCK}
        times = kinds.get(name, (0, ""))[0] + 1
        kinds[name] = (times, json.dumps(facts, ensure_ascii=False)[:300])
    return [f"{name} ×{times}: {facts}" for name, (times, facts) in kinds.items()]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--roots", help="The library's folders, comma-separated, set before the walk")
    parser.add_argument("--videos", type=int, default=0, help="How many videos the scan should find")
    parser.add_argument("--no-heaps", action="store_true")
    parser.add_argument("--only-library", action="store_true", help="Set the library up and stop")
    parser.add_argument("--fill", help="A huge library on top (check 8): films,shows,episodes of each")
    parser.add_argument("--searches", type=int, default=1, help="How many times to go through Search")
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    report = {"first_start_ms": remote.open_app()}
    time.sleep(8)
    if arguments.roots:
        print(ask("setup", roots=arguments.roots), flush=True)
        report["library"] = wait_for_library(arguments.videos)
    if arguments.fill:
        report["filled"] = fill(arguments.fill)
    if arguments.only_library:
        return
    report["cold_start_ms"] = [remote.open_app() for _ in range(3)]
    time.sleep(6)
    if report.get("library", {}).get("videos", 0) < arguments.videos:
        print("Started again:", ask("library"), flush=True)
        why_empty()
    remote.from_outside = bool(arguments.fill)
    walk = Walk(arguments.out, not arguments.no_heaps, arguments.searches)
    try:
        walk.go()
        if arguments.fill:
            # Before the memory is written down: the app stands still for that
            kept = drawing.queue(300)
            print("the screen's own thread:\n" + kept, flush=True)
            for ms in drawing.silences(kept):
                walk.problem("The screen", f"answered nothing for {ms} ms")
            whole_heap(arguments.out)
    finally:
        report.update(stops=walk.stops, problems=walk.problems, dumps=walk.dumps,
                      findings=remote.from_app("findings", "health-findings.json"))
        events = diary(arguments.out / "report.zip")
        report["failures"] = failures(events)
        if arguments.fill:
            for line in told(events, ("library_", "memory", "app_", "freeze", "launch"))[-80:]:
                print("  the app:", line, flush=True)
        (arguments.out / "walk.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")


def whole_heap(out):
    """Back on Home after a huge library's walk: the heap as it is after a clean-up, for holders.py to say who has it."""
    there = "/data/local/tmp/big.hprof"
    shell(f"am dumpheap -g {remote.APP} {there}", timeout=300)
    finished(there, limit=240)
    remote.adb("pull", there, str(out / "big.hprof"), timeout=600)
    shell("rm " + there)


def fill(many):
    """Thousands of titles straight into the library, then users and tags for them once the app has read it again."""
    filled = remote.job("fill", limit=900, many=many)
    print("filled:", filled, flush=True)
    remote.open_app()
    for _ in range(30):
        time.sleep(4)
        people = remote.job("people", limit=300)
        if not people.get("failed"):
            break
    print("people:", people, flush=True)
    return {"library": filled, "people": people}


def wait_for_library(videos, limit=600):
    """Until every made-up video is in and matched, or nothing has changed for a while."""
    started = changed = time.time()
    last = {}
    while time.time() - started < limit:
        time.sleep(5)
        now = ask("library")
        if now != last:
            changed = time.time()
            last = now
            print("library", now, flush=True)
        # A slow machine may take minutes over the files before the first one shows
        patience = 60 if now.get("videos", 0) else 300
        if videos and now.get("matched", 0) >= videos - 1 or time.time() - changed > patience:
            break
    if last.get("videos", 0) < videos:
        why_empty()
    return dict(last, seconds=round(time.time() - started))


def why_empty():
    """Said in the run's log when the made-up library is not all in: what Android knows, and the scan's own words."""
    known = shell("content query --uri content://media/external/file --projection _data "
                  "--where \"_data LIKE '%/Movies/Supernova/%.mkv'\" | wc -l", timeout=60)
    print("Android's own index has", known.strip(), "of the videos", flush=True)
    print(shell(f"appops get {remote.APP} MANAGE_EXTERNAL_STORAGE").strip(), flush=True)
    log = remote.adb("logcat", "-d", "-v", "time", timeout=120).splitlines()
    words = ("VideoStoreImport", "LocalImport", "local import", "full import", "part import", "copyData", "FATAL",
             "AndroidRuntime", "ANR in", "am_crash", "tombstoned", "has died", "Killing", "libc    ", "DEBUG   ")
    told = [line for line in log if any(word in line for word in words) and "libart.so" not in line]
    for line in told[-120:]:
        print("  ", line[:300], flush=True)
    frozen(log)
    if not remote.job("report", limit=120).get("saved"):
        return
    with zipfile.ZipFile(io.BytesIO(remote.app_file("health-report.zip"))) as report:
        lines = pages(report).splitlines()
    for line in [line for line in lines if "local_import" in line or '"scan_' in line][-40:]:
        print("  ", line[:900], flush=True)


def frozen(log):
    """An app that is there but doesn't answer is asked for its threads (Android writes them to its own folder)."""
    running = shell("pidof " + remote.APP).strip()
    print("the app's process:", running or "gone", flush=True)
    own = [line[:200] for line in log if running and f"({running:>5})" in line and " GC " not in line]
    print("   " + "\n   ".join(own)[-6000:], flush=True)
    if not running:
        return
    remote.adb("root", timeout=60)
    remote.adb("wait-for-device", timeout=60)
    time.sleep(3)
    shell(f"kill -3 {running}")
    time.sleep(6)
    threads = shell("cat $(ls -t /data/anr/* | head -1)", timeout=60)
    for block in threads.split("\n\n"):
        if '"main"' in block or "com.archos" in block:
            print("\n".join(block.splitlines()[:32])[:3000], flush=True)


if __name__ == "__main__":
    main()
