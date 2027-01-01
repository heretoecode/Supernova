#!/usr/bin/env python3
"""All 80 checks of the test expansion in one table, and how they are spread over GitHub's machines.

    plan.py                    the jobs of a whole run, as JSON for the workflow's matrix
    plan.py --only 1,11,54     the jobs of these checks alone
    plan.py --table            the table, for reading

A check is built once its file stands in checks/; until then it is left out of the runs. Minutes are for one part of a
check, measured on GitHub where a run has been, guessed before that.
"""
import argparse
import json
from dataclasses import dataclass
from pathlib import Path

HERE = Path(__file__).resolve().parent
#: Checks that need a running Android: the usual emulator, one of an older Android, and Android on an ARM machine.
WITH_ANDROID = ("emulator", "older", "arm")
TV = "system-images;android-36;android-tv;x86_64"
#: The Shield's own Android 11, a middle one and the newest; Google has no television picture of these for this machine.
OLDER = ["system-images;android-30;google_apis;x86_64", "system-images;android-34;google_apis;x86_64",
         "system-images;android-37.0;google_apis;x86_64"]
#: GitHub runs this many jobs at once; more would only wait for each other.
AT_ONCE = 20
#: What one emulator job may hold of short checks, besides the ten minutes it takes to start.
FULL = 75
#: Longer than this and a job is GitHub's own to end.
LONGEST = 350


@dataclass(frozen=True)
class Check:
    number: int
    name: str
    tier: int
    on: str
    module: str
    minutes: int = 15
    parts: int = 1
    needs: tuple = ("library",)
    apart: bool = False

    @property
    def built(self):
        return (HERE / "checks" / (self.module + ".py")).exists()


def _table():
    """number, name, tier, where it runs, its file, minutes of a part, parts, what it needs, and whether it must have
    an emulator of its own (it changes the machine under the app, or the app's age)."""
    emulator, files, build = "emulator", "files", "build"
    library, fresh = ("library",), ("library", "fresh")
    root = ("library", "root")
    # The television's picture lets nobody be root: what needs it for sure goes to Android 14, made a television
    rooted = ("library", "root", "rooted")
    pretend = rooted + ("pretend",)
    rows = [
        (1, "Every setting", 1, emulator, "settings", 60, 3, fresh),
        (2, "Every action on every page sheet", 1, emulator, "actions", 60, 3, fresh),
        (3, "Every screen beside its approved picture", 2, emulator, "drift", 35, 1, fresh),
        (4, "Every piece of text", 2, emulator, "texts", 45, 1, fresh),
        (5, "Icons and menus", 2, emulator, "menus", 35, 1, library),
        (6, "Every remote button", 2, emulator, "buttons", 70, 3, fresh),
        (7, "Every pop-up", 2, emulator, "popups", 40, 1, library),
        (8, "Every text box", 2, emulator, "boxes", 30, 1, fresh),
        (9, "Every Undo", 2, emulator, "undo", 30, 1, fresh),
        (10, "What's New", 2, emulator, "whatsnew", 20, 1, library),
        (11, "Focus", 1, emulator, "focus", 60, 2, library),
        (12, "Back from any depth", 3, emulator, "back", 35, 1, library),
        (13, "Ways in from outside", 3, emulator, "outside", 20, 1, library),
        (14, "Held and rapid presses", 3, emulator, "rapid", 45, 2, library),
        (15, "Video formats", 2, emulator, "video", 60, 2, library),
        (16, "Audio formats", 2, emulator, "audio", 35, 1, library),
        (17, "Subtitles", 2, emulator, "subtitles", 45, 1, library),
        (18, "Bad files", 3, emulator, "badfiles", 30, 1, library),
        (19, "Seeking", 2, emulator, "seeking", 30, 1, library),
        (20, "Resume", 2, emulator, "resume", 35, 1, fresh),
        (21, "Up Next", 2, emulator, "upnext", 30, 1, fresh),
        (22, "A slow or dropping connection", 3, emulator, "connection", 45, 1, library),
        (23, "Player panels", 3, emulator, "panels", 35, 1, library),
        (24, "A long film and a whole season", 3, emulator, "marathon", 290, 1, library, True),
        (25, "Scanning", 2, emulator, "scanning", 40, 1, fresh),
        (26, "Providers offline, slow or failing", 3, emulator, "providers", 45, 1, pretend, True),
        (27, "Every sort with a big library", 3, emulator, "sorting", 45, 1, library, True),
        (28, "Watched state", 3, emulator, "watched", 30, 1, fresh),
        (29, "Users and tags", 2, emulator, "people", 45, 1, fresh),
        (30, "Search", 3, emulator, "searching", 35, 1, library, True),
        (31, "Pretend servers", 2, emulator, "servers", 60, 1, fresh),
        (32, "Transfers", 1, emulator, "transfers", 70, 1, fresh),
        (33, "USB", 3, emulator, "usb", 40, 1, rooted, True),
        (34, "Remember password", 2, emulator, "passwords", 30, 1, fresh + ("root",)),
        (35, "Secrets", 1, emulator, "secrets", 40, 1, fresh + ("root",)),
        (36, "Backup and restore", 2, emulator, "backups", 45, 1, fresh),
        (37, "Database", 2, emulator, "databases", 45, 1, fresh + ("root",)),
        (38, "Storage permission", 3, emulator, "permission", 20, 1, ("fresh",)),
        (39, "Every internet address", 3, emulator, "addresses", 40, 1, fresh + ("root", "capture"), True),
        (40, "Libraries, holes and licences", 3, files, "holes", 25, 1, ()),
        (41, "The APK itself", 3, files, "apk", 5, 1, ("signed",)),
        (42, "Android ending the app on every screen", 1, emulator, "ended", 75, 2, library),
        (43, "Low memory, full storage, slow processor", 3, emulator, "poorbox", 60, 1, root, True),
        (44, "Clocks", 2, emulator, "clocks", 40, 1, rooted, True),
        (45, "Languages", 3, emulator, "languages", 60, 2, library),
        (46, "Screen sizes", 3, emulator, "screens", 50, 1, library),
        (47, "Other Android versions", 3, "older", "versions", 45, 3, fresh, True),
        (48, "After a restart", 3, emulator, "restarted", 40, 1, root, True),
        (49, "Everything at once", 3, emulator, "together", 60, 2, fresh),
        (50, "Long random sessions", 3, emulator, "random_keys", 150, 4, library, True),
        (51, "A month in a day", 3, emulator, "month", 240, 1, fresh + rooted[1:], True),
        (52, "Health of the code while it runs", 1, emulator, "running", 75, 1, library, True),
        (53, "Accessibility", 3, emulator, "access", 35, 1, library),
        (54, "The design rules, measured", 1, emulator, "rules", 45, 1, fresh),
        (55, "Installing", 2, "arm", "installing", 60, 1, ("root", "older", "signed"), True),
        (56, "Pretend services", 3, emulator, "services", 50, 1, pretend, True),
        (57, "Android TV features", 3, emulator, "television", 30, 1, root),
        (58, "Mutation testing", 3, build, "mutation", 300, 2, ()),
        (59, "Wobbly tests", 3, build, "wobbly", 330, 1, ()),
        (60, "Coverage", 1, files, "coverage", 5, 1, ()),
        (61, "Artwork while scrolling", 2, emulator, "artwork", 45, 1, library, True),
        (62, "On an ARM machine", 1, "arm", "arm", 110, 3, fresh + ("root",), True),
        (63, "Standby mid-film", 3, emulator, "standby", 25, 1, library),
        (64, "Other inputs", 3, emulator, "inputs", 30, 1, root),
        (65, "Interruptions", 3, emulator, "interruptions", 25, 1, library),
        (66, "Awkward networks", 3, emulator, "networks", 45, 1, pretend, True),
        (67, "Changes from elsewhere", 3, emulator, "elsewhere", 35, 1, pretend, True),
        (68, "The diagnostics report", 3, emulator, "diagnostics", 30, 1, fresh + rooted[1:], True),
        (69, "Supernova's own screensaver", 3, emulator, "screensaver", 130, 1, library, True),
        (70, "Grammar", 3, emulator, "grammar", 35, 1, fresh),
        (71, "Undo after a kill", 3, emulator, "undo_killed", 30, 1, fresh),
        (72, "Users switched rapidly", 3, emulator, "switching", 30, 1, fresh),
        (73, "Fuzzing the readers", 3, build, "fuzzing", 60, 1, ()),
        (74, "The file-name reader", 3, build, "names", 30, 1, ()),
        (75, "Leftovers", 3, files, "leftovers", 10, 1, ()),
        (76, "Deeper code scanners", 3, build, "scanners", 45, 1, ()),
        (77, "What changed in the APK", 3, files, "apk_changes", 5, 1, ("signed",)),
        (78, "Repeatable builds", 3, build, "repeatable", 60, 1, ()),
        (79, "Library updates", 3, files, "updates", 20, 1, ()),
        (80, "Trends", 3, files, "trends", 5, 1, ("reports",)),
    ]
    return {row[0]: Check(*row) for row in rows}


CHECKS = _table()


def parts(check):
    """'11' for a whole check, '1:2/3' for a part of one."""
    if check.parts == 1:
        return [str(check.number)]
    return [f"{check.number}:{part}/{check.parts}" for part in range(1, check.parts + 1)]


def jobs(checks, full=FULL):
    """The checks dealt over as few jobs as fit, the longest first; one that must be alone gets its own machine."""
    made, shared = [], {}
    for check in sorted(checks, key=lambda one: (-one.minutes, one.number)):
        for part in parts(check):
            if check.apart or check.on != "emulator":
                made.append(job([(check, part)]))
                continue
            into = shared.setdefault(check.on, [])
            room = next((load for load in into if sum(one.minutes for one, _ in load) + check.minutes <= full
                         and all(one.number != check.number for one, _ in load)), None)
            if room is None:
                into.append([(check, part)])
            else:
                room.append((check, part))
    made += [job(load) for loads in shared.values() for load in loads]
    return sorted(made, key=lambda one: -one["minutes"])


def job(load):
    # A check that starts the app afresh goes last: those that only need the library find it there
    load = sorted(load, key=lambda one: ("fresh" in one[0].needs, one[0].number))
    minutes = sum(check.minutes for check, _ in load)
    checks = " ".join(part for _, part in load)
    needs = {need for check, _ in load for need in check.needs}
    first, asked = load[0]
    image = OLDER[1] if "rooted" in needs else TV
    if first.on == "older":
        image = OLDER[int(asked.partition(":")[2].partition("/")[0]) - 1]
    return {"image": image, "name": "-".join(str(check.number) + (part.partition(":")[2].replace("/", "of") and "p"
                                                  + part.partition(":")[2].partition("/")[0])
                             for check, part in load),
            "on": load[0][0].on, "checks": checks, "minutes": minutes,
            "limit": min(LONGEST, round(minutes * 1.6) + 40), **{need: True for need in needs}}


def matrix(chosen):
    """The workflow's three matrices: jobs with an Android, jobs with the build tools, and jobs with files alone."""
    every = jobs(chosen)
    return {"android": [one for one in every if one["on"] in ("emulator", "older")],
            "arm": [one for one in every if one["on"] == "arm"],
            "build": [one for one in every if one["on"] == "build"],
            # What needs the other checks' reports runs when they are in, in the workflow's last job
            "files": [one for one in every if one["on"] == "files" and not one.get("reports")]}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--only", default="", help="Check numbers, comma-separated")
    parser.add_argument("--table", action="store_true")
    chosen = parser.parse_args()
    wanted = {int(number) for number in chosen.only.split(",") if number.strip()}
    checks = [check for check in CHECKS.values() if check.built and (not wanted or check.number in wanted)]
    if chosen.table:
        for check in CHECKS.values():
            print(f"{check.number:3d}  tier {check.tier}  {check.on:9s} {check.minutes:4d} min ×{check.parts}  "
                  f"{'built' if check.built else '     '}  {check.name}")
        return
    print(json.dumps(matrix(checks)))


if __name__ == "__main__":
    main()
