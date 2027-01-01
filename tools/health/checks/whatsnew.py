"""Check 10: What's New and the release history, in the app beside the file they are made of.

The version About names is the one installed; What's New shows all of its notes; Earlier versions has every version of
the file, newest first, each with its notes; no line is cut, left empty or shown with a program's marks in it.
"""
import json
import re
from pathlib import Path

import page as pages
import places
import remote
from checks import texts
from remote import press, shell

HISTORY = Path(__file__).resolve().parents[3] / "assets" / "foundation" / "release-history.json"


def notes(entry):
    """The lines of a version as they are written, without headings. Pure."""
    return [plain(line) for line in entry["notes"] if not line.startswith("#")]


def split(current):
    """The version in hand, and the point releases before it whose notes stand in the same entry. Pure."""
    parts = []
    for line in current["notes"]:
        head = re.match(r"## (\d[\d.]*)", line)
        if head or not parts:
            parts.append({"version": head.group(1) if head else current["version"], "notes": []})
        parts[-1]["notes"].append(line)
    return parts


def plain(line):
    return re.sub(r"^[-•·\s]+|\*\*|`", "", line).strip()


def missing(entry, said):
    """The notes of a version that are nowhere in what was read on the screen. Pure, for its test."""
    said = [flat(one) for one in said]
    return [line for line in notes(entry) if line and not any(flat(line)[:60] in one for one in said)]


def flat(words):
    return re.sub(r"[^a-z0-9]+", " ", words.lower().replace("’", "'")).strip()


def order(versions):
    """The versions that stand before a newer one."""
    numbers = [[int(part) for part in version.split(".")] for version in versions]
    return [versions[at] for at in range(1, len(numbers)) if numbers[at] > numbers[at - 1]]


def read(bench, where):
    """All the words of the right-hand side, scrolled from its top to its foot."""
    said = []
    for _ in range(900):
        page = pages.look()
        texts.judge(bench, where, page)
        said += [view.text for view in page.everything if view.text.strip()]
        if not any(view.told.get("tag") == "about.rightScroll" and view.told.get("more_below")
                   for view in page.shown()):
            break
        press("down", pause=0.3)
    return said


def run(bench):
    history = json.loads(HISTORY.read_text())
    if not bench.tab("settings", "settings.tab.7"):
        return
    installed = re.search(r"versionName=(\S+)", shell(f"dumpsys package {remote.APP}"))
    page = bench.look()
    named = page.find("about.version")
    bench.did("the version's name")
    if installed and named and not any(part in named.says_all() for part in (installed.group(1),
                                                                            installed.group(1).partition("-")[0])):
        bench.find("Settings › About", f"it says {named.says_all()}, and {installed.group(1)} is installed",
                   area="settings")
    now, *before = split(history["current"])
    for key, entries in (("whatsnew", [now]), ("earlier", [*before, *history["history"]])):
        name = {"whatsnew": "What's New", "earlier": "Earlier versions"}[key]
        if pages.reach("about.left." + key, limit=12) is None:
            bench.find("Settings › About", f"{name} can't be reached", area="settings", key="reach|" + key)
            continue
        press("right", pause=1)
        said = read(bench, "About › " + name)
        shown = [view.tag.removeprefix("about.release.") for view in pages.look().everything
                 if view.tag.startswith("about.release.")]
        for version in order(shown):
            bench.find("About › " + name, f"{version} stands after an older version", area="settings", key="order")
        for entry in entries:
            bench.did(f"{name}: {entry['version']}")
            gone = missing(entry, said)
            if gone:
                bench.find("About › " + name, f"{len(gone)} notes of {entry['version']} are not shown, such as "
                           f"“{gone[0][:80]}”", area="settings", key="missing|" + key, evidence={"missing": gone[:20]})
        press("left", pause=0.8)
    press("back", pause=1)
    places.leave(bench)
