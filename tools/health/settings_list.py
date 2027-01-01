#!/usr/bin/env python3
"""Every setting, as the app's own code lists them (the test expansion): the tabs, their rows, names and choices.

Read from SettingsLayout.java, so a new setting is tested without anyone adding it here.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "src" / "main" / "java"
LAYOUT = SOURCE / "com/archos/mediacenter/video/leanback/settings/SettingsLayout.java"
WORD = r'"((?:[^"\\]|\\.)*)"'
#: A word in the code, or the name of a constant in another class that holds it.
KEY = WORD + r"|([\w.]+\.[A-Z_]+)"


def constant(name, layout):
    """What a constant such as HomeScreen.ON holds: its class is found through the imports, or by its full name."""
    owner, _, field = name.rpartition(".")
    if "." not in owner:
        whole = re.search(rf"import ([\w.]+\.{owner});", layout)
        owner = whole.group(1) if whole else f"com.archos.mediacenter.video.leanback.settings.{owner}"
    for file in [SOURCE / (owner.replace(".", "/") + ".java"),
                 *ROOT.parent.glob("*/src/main/java/" + owner.replace(".", "/") + ".java")]:
        if file.exists():
            found = re.search(rf"\b{field}\s*=\s*{WORD}", file.read_text(errors="replace"))
            if found:
                return found.group(1)
    return None


def joined(words):
    return "".join(re.findall(WORD, words))


def read(layout=None):
    """{tab number: {"name", "rows": [(section, key)]}}, {key: (title, about)}, {key: [(value, name)]}."""
    layout = LAYOUT.read_text() if layout is None else layout
    code = re.sub(r"(?m)^\s*//.*$", "", layout)
    numbers = [int(one) for one in re.search(r"int\[\] TABS = \{([^}]*)\}", code).group(1).split(",")]
    names = re.findall(WORD, re.search(r"TAB_NAMES = \{([^}]*)\}", code).group(1))
    tabs = {number: {"name": name, "rows": []} for number, name in zip(numbers, names)}
    for page in re.finditer(r"(?m)^\s*page\((\d+),(.*?)\);", code, re.S):
        for section in re.finditer(WORD + r"\s*,\s*new String\[\] \{(.*?)\}(?=\s*[,)]|\s*$)", page.group(2), re.S):
            for word, name in re.findall(KEY, section.group(2)):
                key = word or constant(name, layout) or name
                tabs[int(page.group(1))]["rows"].append((section.group(1), key))
    titles = {}
    for call in re.finditer(r"copy\((" + KEY + r"),\s*" + WORD + r",\s*((?:" + WORD + r"\s*\+?\s*)+)\);", code):
        key = call.group(2) or constant(call.group(3), layout) or call.group(3)
        titles[key] = (call.group(4), joined(call.group(5)))
    choices = {}
    for call in re.finditer(r"(?m)^\s*choices\((.*?)\);", code, re.S):
        words = [word or constant(name, layout) or name for word, name in re.findall(KEY, call.group(1))]
        choices[words[0]] = list(zip(words[1::2], words[2::2]))
    for name, begins, ends in re.findall(r"CHOICES\.put\(([\w.]+),\s*halfHours\((\d+),\s*(\d+)\)\)", code):
        times = [f"{half // 2 % 24:02d}:{half % 2 * 30:02d}" for half in range(int(begins) * 2, int(ends) * 2)]
        choices[constant(name, layout) or name] = [(one, one) for one in times]
    return tabs, titles, choices


def choices_of(key, choices):
    """A pattern such as supernova_segment_{type} speaks for all of its kind."""
    for named, values in choices.items():
        if re.fullmatch(re.sub(r"\\\{\w+\\\}", r"\\w+", re.escape(named)), key):
            return values
    return []


def pairs(values, chance):
    """
    Few rounds in which every value of each setting meets every value of each other one at least once: far fewer than
    all combinations. `values` is {setting: [value, …]}. Pure, for its test.
    """
    names = list(values)
    wanted = {((a, x), (b, y)) for at, a in enumerate(names) for b in names[at + 1:] for x in values[a]
              for y in values[b]}
    rounds = []
    while wanted:
        best, most = None, -1
        first = min(wanted)
        for _ in range(30):
            tried = {name: chance.choice(values[name]) for name in names}
            tried.update(dict(first))
            met = sum(1 for one, other in wanted if tried[one[0]] == one[1] and tried[other[0]] == other[1])
            if met > most:
                best, most = tried, met
        rounds.append(best)
        wanted = {pair for pair in wanted if not all(best[name] == value for name, value in pair)}
    return rounds


if __name__ == "__main__":
    every, copies, named = read()
    for number, tab in every.items():
        print(number, tab["name"])
        for section, key in tab["rows"]:
            print("   ", section, "|", key, "|", copies.get(key, ("",))[0], "|", choices_of(key, named))
