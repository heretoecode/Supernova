"""Check 79: newer versions of the libraries, those that put a known hole right first.

A library that could be newer is not a fault, so this makes no findings; it writes updates.md, in the order to look at
them: what closes a hole (check 40 opens the finding), then a new first number, then the rest. Previews are left out
unless the app has one already. NOVA's own versions are compared with the library they come from.
"""
import concurrent.futures
import json
import re
import subprocess
import urllib.error
import urllib.request
import xml.etree.ElementTree as xml

from checks import holes

GOOGLE = ("androidx.", "com.google.android.", "com.android.")
EARLY = re.compile(r"(?i)alpha|beta|[.-]?rc\d*|[.-]m\d+$|snapshot|dev|pre|eap|preview|test")


def numbers(version):
    return tuple(int(one) for one in re.findall(r"\d+", version or "")[:4])


def newest(version, every):
    """The newest of `every` that is newer than `version`, or "". Pure."""
    early = bool(EARLY.search(version))
    later = [one for one in every if numbers(one) > numbers(version) and (early or not EARLY.search(one))
             # A date in place of a number is an old habit, not a newer version
             and not (numbers(one)[0] > 10000 > numbers(version)[0])]
    return max(later, key=numbers, default="")


def like(tag, tags):
    """Tags written the same way as this one: VER-2-15-0 and not VER-2-15-0-docs. Pure."""
    def shape(one):
        return re.sub(r"[\d]+(?:[._-]\d+)*", "#", one)
    return [one for one in tags if shape(one) == shape(tag)]


def from_maven(name):
    group, _, artifact = name.partition(":")
    home = "https://dl.google.com/android/maven2" if group.startswith(GOOGLE) else "https://repo1.maven.org/maven2"
    address = f"{home}/{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
    with urllib.request.urlopen(urllib.request.Request(address, headers={"User-Agent": "library-check"}),
                                timeout=30) as told:
        return [one.text for one in xml.fromstring(told.read()).iter("version")]


def from_git(address):
    listed = subprocess.run(["git", "ls-remote", "--tags", "--refs", address], capture_output=True, text=True,
                            timeout=90)
    return [line.rpartition("refs/tags/")[2] for line in listed.stdout.splitlines()]


def looked_up(one):
    """(name, version, newest or "", why it couldn't be told)."""
    name, version, tags = one
    try:
        every = like(version, from_git(tags)) if tags else from_maven(name)
    except (OSError, urllib.error.URLError, subprocess.TimeoutExpired, xml.ParseError) as gone:
        return name, version, "", str(gone)[:100]
    return name, version, newest(version, every), "" if every else "nothing is listed there"


def wanted():
    told = []
    for name, query in holes.libraries():
        if "package" in query:
            told.append((query["package"]["name"], query["version"], ""))
    for one in json.loads((holes.ROOT / ".github/build/engine-supernova159.lock.json").read_text())["sources"]:
        if one["tag"] and not re.fullmatch(r"[0-9a-f]{40}", one["tag"]):
            told.append((one["name"], one["tag"], one["repository"]))
    return told


def written(found, closing):
    """updates.md. Pure. closing: {library: [holes' names]}."""
    def order(one):
        return (one[0] not in closing, numbers(one[1])[:1] == numbers(one[2])[:1], one[0])
    lines = ["# Newer versions of the libraries", "", "| Library | In the app | Newest | Closes |",
             "| --- | --- | --- | --- |"]
    for name, version, newer, _ in sorted((one for one in found if one[2]), key=order):
        lines.append(f"| {name} | {version} | {newer} | {', '.join(closing.get(name, []))} |")
    return "\n".join(lines) + "\n"


def run(report):
    with concurrent.futures.ThreadPoolExecutor(8) as at_once:
        found = list(at_once.map(looked_up, wanted()))
    try:
        closing = {name.split(" ")[0]: [one["id"] for one in those] for name, those in holes.known()[1].items()}
    except (urllib.error.URLError, TimeoutError) as gone:
        closing = {}
        report.skip("Which updates close a hole", f"the public list didn't answer: {gone}")
    for name, version, _, why in found:
        report.skip(name, why) if why else report.did(f"{name} {version}")
    report.measured["newer versions"] = {name: f"{version} to {newer}" + (", closes a hole" if name in closing else "")
                                         for name, version, newer, _ in found if newer}
    (report.folder / "updates.md").write_text(written(found, closing))


def rehearsal(folder):
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    return [*holes.rehearsal(folder),
            mock.patch.object(here, "from_maven", lambda name: ["1.0", "99.1", "100.0-beta1"]),
            mock.patch.object(here, "from_git", lambda address: ["v98.1", "n98.1"])]
