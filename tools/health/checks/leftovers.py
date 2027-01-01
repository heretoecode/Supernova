"""Check 75: what is in the source and nothing uses: code, pictures and text.

By name, which is careful rather than clever: a class, method, text, colour or picture counts as left over only when its
name stands nowhere else in the app, the manifest, the resources or the build. Code that only a test still calls is told
apart. The app's libraries use some of its texts and pictures, so they are read too, at the commits the app is built
with. Nothing breaks because of these, so each kind is one finding with its list.
"""
import collections
import json
import os
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
WORD = re.compile(r"[A-Za-z_]\w+")
METHOD = re.compile(r"^ {4}(?:public |protected |private |static |final |synchronized |abstract )*"
                    r"(?:<[^>]+> )?[\w.<>\[\], ?]+ (\w+)\([^;{]*\)(?: throws [\w., ]+)?\s*\{?$")
VALUE = re.compile(r"<(string|color|dimen|style|string-array|integer-array|array|plurals|integer|bool|item) "
                   r'[^>]*?name="([\w.]+)"')
#: Loaded by a name made while the app runs, or there to stand in for one of Android's own.
MADE_UP = re.compile(r"^(region|lang|lb)_|^(pref|preference)s?_.*(key|default)$|^config_")


def read(folder, *endings):
    return {path: path.read_text(errors="replace") for path in Path(folder).rglob("*") if path.suffix in endings}


def bare(code):
    """The code without its remarks: a name only mentioned in one is not used. Pure."""
    return re.sub(r"/\*.*?\*/|(?<![:\"'])//[^\n]*", " ", code, flags=re.S)


def words(texts):
    counted = collections.Counter()
    for text in texts:
        counted.update(WORD.findall(text))
    return counted


def unused_methods(code, used):
    """(class, method) declared and named nowhere else. Pure. used: how often each word stands in the whole app."""
    found = []
    for path, text in code.items():
        lines = text.splitlines()
        for at, line in enumerate(lines):
            method = METHOD.match(line)
            if not method or used[method[1]] != 1 or " native " in line:
                continue
            above = next((one.strip() for one in reversed(lines[max(0, at - 4):at]) if one.strip()), "")
            # Called by Android, a library or the engine, by name
            if above.startswith("@") or line.strip().startswith(("return", "new ", "else", "throw")):
                continue
            if method[1] != path.stem:
                found.append(f"{path.stem}.{method[1]}")
    return sorted(found)


def libraries(folder):
    """The libraries' source, each at the commit the app is built with; None for one that can't be had."""
    ready = os.environ.get("SUPERNOVA_LIBRARIES")
    if ready:
        return [Path(ready) / name for name in ("MediaLib", "FileCoreLibrary")]
    found = []
    for one in json.loads((ROOT / ".github/build/libraries.json").read_text())["libraries"]:
        place = Path(folder) / one["name"]
        asked = [["git", "init", "-q", str(place)],
                 ["git", "-C", str(place), "fetch", "-q", "--depth", "1", one["repository"], one["commit"]],
                 ["git", "-C", str(place), "checkout", "-q", "FETCH_HEAD"]]
        fine = all(subprocess.run(words, capture_output=True, timeout=600).returncode == 0 for words in asked)
        found.append(place if fine else None)
    return found


def run(report):
    sides = {name: read(ROOT / "src" / name, ".java", ".kt", ".xml") for name in ("main", "debug", "test")
             if (ROOT / "src" / name).is_dir()}
    code = {path: bare(text) for path, text in sides["main"].items() if path.suffix in (".java", ".kt")}
    resources = read(ROOT / "res", ".xml")
    values = {path: text for path, text in resources.items() if path.parent.name.startswith("values")}
    plain = {path: re.sub(r"<!--.*?-->", " ", text, flags=re.S) for path, text in resources.items()}
    rest = [(ROOT / name).read_text(errors="replace") for name in
            ("AndroidManifest.xml", "build.gradle", "proguard-project.txt") if (ROOT / name).is_file()]
    there = libraries(report.folder / "libraries")
    if None in there:
        raise SystemExit("A library's source couldn't be had, and without it what it uses would be told as left over")
    others = {path: bare(text) for place in there for path,
              text in read(place, ".java", ".kt", ".xml", ".c", ".cpp").items()}
    rest += others.values()
    outside = words([*plain.values(), *rest, *(text for path, text in sides["main"].items() if path.suffix == ".xml")])
    used = words(code.values()) + outside
    testing = words(sides.get("test", {}).values()) + words(sides.get("debug", {}).values())

    classes = []
    for path, text in code.items():
        elsewhere = used[path.stem] - len(re.findall(rf"\b{path.stem}\b", text))
        if elsewhere <= 0:
            classes.append(path.stem)
    told(report, "classes", sorted(classes), testing, len(code))
    methods = unused_methods(code, used)
    told(report, "methods", methods, testing, sum(1 for text in code.values() for line in text.splitlines()
                                                  if METHOD.match(line)))

    named = {}
    for path, text in values.items():
        if path.parent.name == "values":
            named.update({name: kind for kind, name in VALUE.findall(re.sub(r"<!--.*?-->", " ", text, flags=re.S))})
    java, screens = words(code.values()), words([*(text for path, text in plain.items() if path not in values), *rest])
    within = collections.Counter(one.replace(".", "_") for text in values.values()
                                 for one in re.findall(r'(?:@(?:\+)?\w+/|parent="|<item name=")([\w.]+)', text))
    gone = sorted(f"{kind} {name}" for name, kind in named.items()
                  if not MADE_UP.search(name) and not java[name.replace(".", "_")] and not screens[name]
                  and not within[name.replace(".", "_")] and kind != "item"
                  # A name with a dot in it is two words to the counting above
                  and not ("." in name and any(f"/{name}\"" in text for text in [*plain.values(), *rest])))
    made = put_together([*gone, *(path.name.split(".")[0] for path in resources)], [*code.values(), *others.values()])
    gone = [one for one in gone if one not in made]
    told(report, "texts, colours and sizes", gone, testing, len(named))
    pictures = {path.name.split(".")[0] for folder in (ROOT / "res").iterdir()
                if folder.name.startswith(("drawable", "mipmap", "layout", "raw", "xml", "anim", "menu", "font"))
                for path in folder.iterdir()}
    lone = sorted(one for one in pictures - put_together(pictures, [*code.values(), *others.values()])
                  if not MADE_UP.search(one) and not java[one] and not words_in(plain, one)
                  and not outside[one])
    told(report, "pictures, layouts and other files", lone, testing, len(pictures))


def words_in(texts, name):
    return any(re.search(rf"/{name}\b", text) for text in texts.values())


def put_together(names, code):
    """Those whose first words stand in the code as "audio_": the rest is added while the app runs. Pure."""
    begun = {one for text in code for one in re.findall(r'"([a-z0-9_]+_)"', text)}
    return {name for name in names if any(name.split(" ")[-1].startswith(one) for one in begun)}


def told(report, kind, names, testing, many):
    report.did(f"{many} {kind}")
    only_tests = [one for one in names if testing[re.split(r"[ .]", one)[-1]]]
    names = [one for one in names if one not in only_tests]
    report.measured[kind] = {"there are": many, "nothing uses": len(names),
                             "only a test or the debug build uses": only_tests}
    if names:
        report.find(f"Unused {kind}", f"nothing in the app uses {len(names)} of {many}, such as {', '.join(names[:3])}",
                    area="engine", key=f"unused|{kind}", evidence=names)


def rehearsal(folder):
    import sys
    from unittest import mock
    return [mock.patch.object(sys.modules[__name__], "libraries", lambda _: [])]
