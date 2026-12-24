#!/usr/bin/env python3
"""A film over a bad line (0.161.1, check 16): a Windows share and SFTP on this machine, reached through a Line.

While it plays, the line is slowed to 1 Mb/s, every connection is dropped, the server hangs, and it goes away and
comes back. Every two seconds the player's own word (playing, paused, waiting for data) and what stands on the screen
are written down. Then Files opens the same folder on a server that hangs, and on one that has gone.
"""
import argparse
import hashlib
import json
import re
import time
from pathlib import Path

import cuts
import network
import remote
import walk as walking
from remote import ask, focus, press, settled

#: A second or two may pass before a stop shows; then the picture has to move again within this long.
AGAIN = 45

#: After a drop the film first shows the half minute it holds; only then does the line matter to it.
HELD = 35

#: Long enough for every trouble, one after another.
FILM = 420

#: What the app wrote and what its player said, without what Android says of windows, sound and buttons.
OURS = re.compile(r"StreamOverHttp|Smbj|Jcifs|Sshj|Sftp|avos|Player")
NOISE = re.compile(r"MediaSession|CoreBack|WindowManager|PlayerSettings|MediaFocus|bluetooth|s_gl|SurfaceController"
                   r"|capabilities|spatializer|passthrough|save bookmark|MediaPlayerWrapper|ActivityTask|VRI\[|^\s+at ")

#: The names the two servers get in Files.
SERVERS = ("The test machine", "Over SFTP")


def watch(seconds, step=2):
    """[(second, state, position, words on the screen)], a line whenever the state or the words change."""
    seen, last = [], None
    began = time.time()
    while time.time() - began < seconds:
        state, position = remote.playing()
        said, waiting = remote.words()
        now = (state, " | ".join(said)[:200], waiting)
        if now != last:
            print(f"    {time.time() - began:5.0f} s  {now[0]} at {position:.0f} s, rings {waiting}: {now[1]}",
                  flush=True)
            last = now
        seen.append((round(time.time() - began), now[0], position, now[1]))
        time.sleep(step)
    return seen


def moved(seen, least=4):
    """Whether the film went on in the last half of what was seen. Pure, for its test."""
    late = [position for _, state, position, _ in seen[len(seen) // 2:] if state == "playing"]
    return len(late) > 1 and late[-1] - late[0] >= least


def found(words, limit=300):
    """Opens the title's Details once the scan has brought it in."""
    until, answer = time.time() + limit, {}
    while time.time() < until:
        now = ask("open", words=words)
        if now != answer:
            print(f"    {limit - until + time.time():5.0f} s  {words}:", now, flush=True)
        answer = now
        if "opened" in now:
            return True
        time.sleep(5)
    return False


def said(log):
    """The log's lines of the app's own player and servers. Pure, for its test."""
    return [line for line in log.splitlines() if OURS.search(line) and not NOISE.search(line)]


class Poor:
    def __init__(self, out):
        self.walk = walking.Walk(out, False)
        self.out = out
        self.results = []

    def film(self, words, line, kind):
        # The library is read again only while one of its pages is in front
        self.walk.place("home")
        if not found(words):
            self.walk.problem(kind, "its film never came into the library")
            self.told(kind)
            return
        time.sleep(4)
        if focus() != walking.PLAY:
            self.walk.problem(kind, "Play was not reached: " + focus())
            return
        press("ok", pause=1)
        self.part(kind, "a good line", line, 25)
        line.speed = 1_000_000 // 8
        self.part(kind, "1 Mb/s", line, 60, goes_on=False)
        line.speed = 0
        self.part(kind, "good again", line, AGAIN)
        line.drop()
        self.part(kind, "every connection dropped", line, HELD + AGAIN)
        line.state = line.HANGING
        self.part(kind, "the server hangs", line, 40, goes_on=False)
        line.state = line.UP
        self.part(kind, "it answers again", line, AGAIN)
        line.go()
        self.part(kind, "the server is gone", line, 40, goes_on=False)
        line.back()
        self.part(kind, "it is back", line, AGAIN + 15)
        remote.screenshot(self.out / "pictures" / f"poor-{kind.lower().replace(' ', '-')}-end.png")
        press("back", pause=2)
        if "PlayerActivity" in remote.front()[1]:
            press("back", pause=2)
        self.walk.living(kind)
        self.told(kind)

    def told(self, kind):
        """What the app wrote down of it: the film, its openings and the scans that should have found it."""
        diary = walking.diary(self.out / f"report-{len(self.results):02d}.zip")
        for line in walking.told(diary, ("stream_", "player_", "open_", "playback_", "network_", "scan")):
            print(f"  {kind}, the app:", line, flush=True)
        log = remote.shell("logcat -d -v time", timeout=60)
        for line in said(log)[-250:]:
            print(f"  {kind}, the log:", line[:230], flush=True)

    def part(self, kind, what, line, seconds, goes_on=True):
        print(f"  {kind}: {what}", flush=True)
        taken, passed = line.taken, line.passed
        seen = watch(seconds)
        fine = moved(seen)
        self.results.append({"over": kind, "line": what, "went_on": fine, "new_connections": line.taken - taken,
                             "mb": round((line.passed - passed) / 1e6, 1), "seen": seen[-6:]})
        if goes_on and not fine:
            self.walk.problem(kind, f"after \"{what}\" the film did not go on within {seconds} s: {seen[-1]}")
        remote.screenshot(self.out / "pictures" / f"poor-{len(self.results):02d}.png")

    def row(self, name):
        """The remote on the connection's own row of Files › Connections."""
        self.walk.place("network")
        settled()
        press("down", *["left"] * 5, "right", pause=0.5)
        if focus() != walking.TABS + "1":
            return False
        for _ in range(8):
            press("down", pause=0.6)
            on = remote.state().get("focus") or {}
            # A connection's row is a card with an Open button: the button says "Open", its card says of what
            row = next((words for words in on.get("around", []) if any(one in words for one in SERVERS)),
                       on.get("words", ""))
            print("    the remote is on", on.get("words", ""), "of", row, flush=True)
            if name in row:
                return True
        return False

    def folder(self, line, kind):
        """Files, the connection's own folder, while the server hangs and once it has gone."""
        for how in ("hangs", "is gone"):
            if how == "hangs":
                line.state = line.HANGING
            else:
                line.go()
            line.drop()
            if not self.row(kind):
                self.walk.problem(f"Files, the server {how}", f"{kind} has no row on Files › Connections")
                return
            press("ok", pause=2)
            for second in (0, 5, 15, 40, 60):
                time.sleep(second and 5 if second < 15 else 12)
                said, waiting = remote.words()
                print(f"  Files, the server {how}, rings {waiting}:", " | ".join(said)[:300], flush=True)
            if waiting:
                self.walk.problem(f"Files, the server {how}", "still waiting: " + " | ".join(said)[:200])
            press("back", "back", pause=1)
            if how == "hangs":
                line.state = line.UP
            else:
                line.back()


    def copy(self, line, address, original, limit=1500):
        """A copy to this device whose line drops, hangs and goes away on the way: it goes on by itself, and is whole."""
        def hang():
            line.state = line.HANGING
            time.sleep(40)
            line.state = line.UP

        def gone():
            line.go()
            time.sleep(40)
            line.back()

        troubles = [(0.2, "every connection dropped", line.drop), (0.4, "the server hangs for 40 s", hang),
                    (0.6, "the server is gone for 40 s", gone)]
        print(ask("copy", address=address), flush=True)
        seen, last, until = [], {}, time.time() + limit
        while time.time() < until:
            time.sleep(1)
            copies = ask("copies").get("copies", [])
            last = copies[-1] if copies else last
            now = (last.get("state"), last.get("why"), last.get("hold"), last.get("tries"))
            if not seen or seen[-1] != now:
                seen.append(now)
                print("    the copy:", now, last.get("done"), "of", last.get("size"), flush=True)
            if last.get("state") == "FINISHED":
                break
            if troubles and last.get("size") and last["done"] > last["size"] * troubles[0][0]:
                _, what, begin = troubles.pop(0)
                print("   ", what, "at", last["done"], flush=True)
                begin()
        there = remote.shell(f"sha256sum '{last.get('file')}'", timeout=300).split(" ")[0]
        same = there == hashlib.sha256(original.read_bytes()).hexdigest()
        self.results.append({"copy": seen, "last": last, "same": same, "troubles_left": len(troubles)})
        if not same or troubles:
            self.walk.problem("A copy over a bad line", f"same {same}, {len(troubles)} troubles not met: {last}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--share", required=True)
    arguments = parser.parse_args()
    Path(arguments.share).mkdir(parents=True, exist_ok=True)
    (arguments.out / "pictures").mkdir(parents=True, exist_ok=True)
    remote.open_app()
    time.sleep(8)
    windows, address_of_film, film = cuts.share(arguments.share, FILM)
    windows.speed = 0
    sftp = network.Line(2222, 22)
    # A film of its own, outside the Windows share: one name on both would be two versions of one title
    apart = Path(arguments.share + "-sftp")
    apart.mkdir(exist_ok=True)
    (apart / "The Far Shore (2003).mkv").write_bytes(film.read_bytes())
    network.run(f"chmod -R a+rX '{apart}'")
    address = f"sshj://{network.HOST}:2222{apart.resolve()}/"
    print(ask("share", address=address, user=network.USER, password=network.PASSWORD, name="Over SFTP"), flush=True)
    poor = Poor(arguments.out)
    try:
        poor.film("The Long Voyage", windows, "Windows share")
        poor.film("The Far Shore", sftp, "SFTP")
        windows.speed = 12_000_000
        poor.copy(windows, address_of_film, film)
        windows.speed = 0
        poor.folder(windows, SERVERS[0])
        poor.folder(sftp, SERVERS[1])
    finally:
        diary = walking.diary(arguments.out / "report.zip")
        report = {"results": poor.results, "problems": poor.walk.problems,
                  "failures": walking.failures(diary)}
        (arguments.out / "poor.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
        for problem in poor.walk.problems:
            print("PROBLEM", problem["where"], "-", problem["what"], flush=True)
        for failure in report["failures"]:
            print("FAILED", failure, flush=True)


if __name__ == "__main__":
    main()
