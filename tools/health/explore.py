#!/usr/bin/env python3
"""Every page by the remote alone (0.161.1, checks 12 and 18): each row in turn, OK on it, and Back again.

Down a page and across its tabs, whatever takes the focus is pressed once. The walk notes what opened, whether the
page still waits after ten seconds, whether anything has focus there, and whether Back returns to the row it came
from. Without a network (--offline) the same walk finds the pages that wait for ever or have no words for it.
"""
import argparse
import json
import re
import time
from pathlib import Path

import remote
import walk as walking
from remote import ask, focus, press, settled, shell, state

#: Pressed OK, these leave the page for good or for long: they are looked at in tests, not here.
LEFT_ALONE = re.compile(r"restart|scan library|stop scan|open android", re.I)
WAIT = 10
DEEP = 40


#: Tags that many rows share: these rows are told apart by the name they begin with.
SHARED = ("files.row", "files.row.first")


def spot(now):
    """What has focus, told apart from its neighbours: its tag and words, and where it stands."""
    at = now.get("focus") or {}
    return (at.get("tag") or at.get("type", ""), (at.get("words") or at.get("says") or "")[:60])


def name(at):
    return " ".join(part for part in at if part) or "nothing"


def same(one, other):
    """The same row, though what it says may have changed: a switch turned, "Checking…" for "Last: 17 Nov"."""
    if ":" in one[0] or "." in one[0] and one[0] not in SHARED:
        return one[0] == other[0]
    first, second = (at[1].split(" · ")[0] for at in (one, other))
    return first == second and (one[0] == other[0] or one[0] in SHARED and other[0] in SHARED)


def stays(before, said):
    """Whether the page is still the one it was, by its words: most of them are still there."""
    return not before or len(set(before) & set(said)) >= 0.6 * len(set(before))


class Explorer(walking.Walk):
    def __init__(self, out, offline):
        super().__init__(out, False)
        self.offline = offline
        self.opened = []
        self.steps = []

    def look(self, where):
        """What a page that has just opened is like after a moment, and after ten seconds if it still waits."""
        now, _ = settled(6)
        said, waiting = remote.words()
        if waiting:
            time.sleep(WAIT)
            said, waiting = remote.words()
        if waiting:
            self.problem(where, f"still waiting after {WAIT} s; it says: " + " | ".join(said)[:300])
        if not said:
            self.problem(where, "no words on it")
        for one in said:
            if re.search(r"Exception|\bnull\b|java\.|HTTP \d|errno|E[A-Z]{5,}\b", one):
                self.problem(where, "raw words on the screen: " + one[:200])
        return now, said

    def press_ok(self, where, at, page):
        """OK on one row, a look at what it opened, and Back until the page is there again."""
        before = remote.front()
        words, _ = remote.words()
        press("ok", pause=0.8)
        label = f"{where} › {name(at)}"
        if not remote.alive():
            self.living(label)
            return False
        if remote.front()[0] != remote.APP:
            self.opened.append({"from": label, "to": "another app: " + remote.front()[0]})
            press("back", pause=1.5)
            if remote.front()[0] != remote.APP:
                remote.open_again()
            return True
        now, said = self.look(label)
        self.opened.append({"from": label, "to": now.get("page") or now.get("screen"), "windows": now.get("windows"),
                            "focus": name(spot(now)), "says": " | ".join(said)[:400]})
        print("   ", label, "→", self.opened[-1]["to"], now.get("windows"), "|", self.opened[-1]["focus"][:80],
              flush=True)
        if self.offline:
            print("       ", self.opened[-1]["says"][:300].replace("\n", " / "), flush=True)
        if len(self.opened) % 4 == 1:
            remote.screenshot(self.out / "pictures" / f"{len(self.opened):03d}.png")
        if not now.get("focus"):
            self.problem(label, "nothing has focus on what it opened")
        self.steps = []
        for press_back in (True, True, True, True, False):
            now = state()
            if remote.front() == before and now.get("windows") != page and same(at, spot(now)):
                # Back already, with the page it came from still being put away
                time.sleep(3)
                now = state()
            here = now.get("windows") == page and remote.front() == before
            if here and same(at, spot(now)):
                return True
            if remote.front() == before and (now.get("windows") or 0) < (page or 0):
                # A choice was made and its window closed, as "Who's watching" does: one Back more would leave the app
                print("        its window closed with the choice", flush=True)
                return False
            if here and stays(words, remote.words()[0]):
                # Nothing opened, or it closed again: the remote moved on the page itself
                self.opened[-1]["moved_to"] = name(spot(now))
                print("        the remote is on", name(spot(now)), flush=True)
                if spot(now)[0].startswith(walking.BAR):
                    self.problem(label, "the focus went to the top bar unasked")
                return True
            if press_back:
                self.steps.append(f"{now.get('windows')} {remote.front()[1]} {name(spot(now))}")
                press("back", pause=1.0)
        self.problem(label, "Back came to " + name(spot(now)) + " instead, by way of " + " | ".join(self.steps))
        return remote.front() == before

    def rows(self, where, limit=DEEP):
        """Down the page, one row at a time, OK on each new one."""
        seen = set()
        for _ in range(limit):
            now = state()
            at = spot(now)
            if at[0].startswith(walking.BAR):
                self.problem(where, "the focus went to the top bar unasked")
                press("down")
                continue
            if at in seen:
                before = at
                press("right")
                if spot(state()) in seen or spot(state()) == before:
                    return
                continue
            seen.add(at)
            began = remote.front()
            if not LEFT_ALONE.search(name(at)) and not self.press_ok(where, at, now.get("windows")):
                self.place_again(where)
                return
            if remote.front() != began:
                self.place_again(where)
                return
            before = spot(state())
            press("down")
            if spot(state()) == before:
                press("right")
                if spot(state()) == before:
                    return

    def place_again(self, where):
        print("    lost", where, "- back to the top bar", flush=True)
        remote.open_again()
        self.to_bar(where)

    def tabs(self, place, tag):
        """Each tab of Files or Settings, and every row under it."""
        where = walking.NAMES[place]
        opened = set()
        for number in range(9):
            if not self.place(place):
                return
            settled()
            for key in ("down", "up", "up"):
                if focus().startswith(tag):
                    break
                press(key)
            for _ in range(8):
                press("left")
            for _ in range(number):
                press("right")
            tab = state().get("focus", {}).get("words") or focus()
            if tab in opened or not focus().startswith(tag):
                return
            opened.add(tab)
            press("down", pause=0.8)
            print(where, "›", tab, flush=True)
            self.rows(f"{where} › {tab}")

    def go(self):
        for place in ("home", "movies", "tv", "custom"):
            if self.place(place):
                press("down", pause=1.0)
                self.rows(walking.NAMES[place], 14)
        self.tabs("network", walking.TABS)
        self.tabs("settings", walking.SETTINGS_TABS)
        if self.place("search"):
            settled()
            self.rows("Search", 14)
        self.user()

    def user(self):
        """The user icon's own window."""
        self.place("home")
        press("left", pause=0.8)
        if focus() != walking.BAR + "user":
            self.problem("The user icon", "left of Home is " + focus())
            return
        press("ok", pause=1.0)
        self.rows("Who's watching", 12)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--offline", action="store_true", help="Airplane mode for the whole walk")
    arguments = parser.parse_args()
    arguments.out.mkdir(parents=True, exist_ok=True)
    if arguments.offline:
        print(shell("cmd connectivity airplane-mode enable; svc wifi disable; svc data disable"), flush=True)
    remote.open_app()
    time.sleep(8)
    print("Everything gathered for a backup:", remote.job("gather", limit=300), flush=True)
    explorer = Explorer(arguments.out, arguments.offline)
    try:
        explorer.go()
    finally:
        print("And again:", remote.job("gather", limit=300), flush=True)
        if arguments.offline:
            shell("cmd connectivity airplane-mode disable; svc wifi enable; svc data enable")
        report = {"opened": explorer.opened, "problems": explorer.problems,
                  "findings": remote.from_app("findings", "health-findings.json"),
                  "failures": walking.failures(walking.diary(arguments.out / "report.zip"))}
        (arguments.out / "explore.json").write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n")
    print(f"\n{len(explorer.opened)} opened, {len(explorer.problems)} problems")
    for problem in explorer.problems:
        print("PROBLEM", problem["where"], "-", problem["what"])
    for failure in report["failures"]:
        print("FAILED", failure)


if __name__ == "__main__":
    main()
