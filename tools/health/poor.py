#!/usr/bin/env python3
"""A film over a bad line (0.161.1, check 16): a Windows share and SFTP on this machine, reached through a Line.

While it plays, the line is slowed to 1 Mb/s, every connection is dropped, the server hangs, and it goes away and
comes back. Every two seconds the player's own word (playing, paused, waiting for data) and what stands on the screen
are written down. Then Files opens the same folder on a server that hangs, and on one that has gone.
"""
import argparse
import json
import time
from pathlib import Path

import cuts
import network
import remote
import walk as walking
from remote import ask, focus, press, settled

STATES = {0: "nothing", 1: "stopped", 2: "paused", 3: "playing", 6: "waiting for data", 7: "failed"}
#: A second or two may pass before a stop shows; then the picture has to move again within this long.
AGAIN = 45


def watch(seconds, step=2):
    """[(second, state, position, words on the screen)], a line whenever the state or the words change."""
    seen, last = [], None
    began = time.time()
    while time.time() - began < seconds:
        state, position = remote.playing()
        said, waiting = remote.words()
        now = (STATES.get(state, str(state)), " | ".join(said)[:200], waiting)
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


class Poor:
    def __init__(self, out):
        self.walk = walking.Walk(out, False)
        self.out = out
        self.results = []

    def film(self, words, line, kind):
        ask("open", words=words)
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
        self.part(kind, "every connection dropped", line, AGAIN)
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

    def folder(self, line, kind):
        """Files, the connection's own folder, while the server hangs and once it has gone."""
        for how in ("hangs", "is gone"):
            if how == "hangs":
                line.state = line.HANGING
            else:
                line.go()
            line.drop()
            self.walk.place("network")
            settled()
            press("down", "right", pause=0.8)
            for _ in range(8):
                if kind in " ".join(remote.words()[0]) and kind in (remote.state().get("focus") or {}).get("words", ""):
                    break
                press("down", pause=0.6)
            press("ok", pause=2)
            for second in (0, 5, 15, 40):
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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--share", required=True)
    arguments = parser.parse_args()
    Path(arguments.share).mkdir(parents=True, exist_ok=True)
    (arguments.out / "pictures").mkdir(parents=True, exist_ok=True)
    remote.open_app()
    time.sleep(8)
    windows, _, _ = cuts.share(arguments.share)
    windows.speed = 0
    sftp = network.Line(2222, 22)
    address = f"sshj://{network.HOST}:2222{Path(arguments.share).resolve()}/"
    print(ask("share", address=address, user=network.USER, password=network.PASSWORD, name="Over SFTP"), flush=True)
    time.sleep(5)
    print("library:", walking.wait_for_library(77, limit=240), flush=True)
    poor = Poor(arguments.out)
    try:
        poor.film("1445/films/The%20Long", windows, "Windows share")
        poor.film("2222", sftp, "SFTP")
        poor.folder(windows, "The test machine")
        poor.folder(sftp, "Over SFTP")
    finally:
        report = {"results": poor.results, "problems": poor.walk.problems,
                  "failures": walking.failures(walking.diary(arguments.out / "report.zip"))}
        (arguments.out / "poor.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
        for problem in poor.walk.problems:
            print("PROBLEM", problem["where"], "-", problem["what"], flush=True)
        for failure in report["failures"]:
            print("FAILED", failure, flush=True)


if __name__ == "__main__":
    main()
