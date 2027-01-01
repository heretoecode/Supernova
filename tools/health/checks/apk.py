"""Check 41: the APK itself.

The newest signed one: nothing of the debug build in it, no switch left on that only testing needs, no old name of
NOVA's or Archos's left in a text, a name other apps see or a file, nothing in it that is only for building. And its
size beside the signed versions kept before it, so that slow growth shows as well as a jump (the jump is check 77's).
"""
import re

import apk
import kept

OLD = re.compile(r"\b(nova|archos|courville)\b", re.I)
#: Where NOVA is thanked, its name belongs.
CREDIT = re.compile(r"fork|based on|©|copyright|thank|credit|licen[cs]e|source code|made by|upstream", re.I)
BUILDING = re.compile(r"\.(java|kt|map|patch|orig|bak|psd|xcf|md)$"
                      r"|(^|/)(test|tests|fixtures?|\.git|Thumbs\.db|\.DS_Store)(/|$)",
                      re.I)
#: The file's whole size may grow this much over all the versions kept.
CREEP = 1.10


def leftovers(texts):
    """Texts that still say NOVA or Archos and don't thank them. Pure."""
    return {name: words for name, words in sorted(texts.items()) if OLD.search(words) and not CREDIT.search(words)}


def inside(report, version, file):
    facts = apk.facts(file)
    report.did(f"{version}: the manifest")
    for switch, value in facts["switches"].items():
        if switch in ("debuggable", "testOnly", "shell") and value not in ("false", "0x0"):
            report.find(f"The signed {version}", f"the switch {switch} is on", area="engine", serious=True,
                        key=f"apk|switch|{switch}")
    debug = apk.debug_names(file)
    report.did(f"{version}: the code")
    if debug:
        report.find(f"The signed {version}", f"parts of the debug build are in it: {', '.join(sorted(debug))}",
                    area="engine", serious=True, key="apk|debug")
    old = leftovers(apk.texts(file))
    report.did(f"{version}: the texts")
    if old:
        report.find("The app's texts",
                    f"{len(old)} still call it by an old name, such as “{next(iter(old.values()))[:80]}”",
                    area="docs", key="apk|old texts", evidence=old)
    names = sorted(one for one in facts["authorities"] | facts["permissions"] if OLD.search(one.replace(".", " ")))
    if names:
        report.find("Names other apps see", f"an old name is in {', '.join(names[:4])}", area="engine",
                    key="apk|old names", evidence=names)
    building = sorted(name for name in facts["files"] if BUILDING.search(name))
    report.did(f"{version}: {len(facts['files'])} files")
    if building:
        report.find(f"The signed {version}", f"{len(building)} files in it are only for building or testing, such as "
                    f"{building[0]}", area="engine", key="apk|building", evidence=building[:60])
    report.measured["the biggest files, KB"] = {
        name: size // 1024 for name, size in sorted(facts["files"].items(), key=lambda one: -one[1])[:12]}


def grown(sizes):
    """What to say of sizes, newest first, when the file crept up; "" when it didn't. Pure."""
    if len(sizes) < 3 or sizes[0][1] <= sizes[-1][1] * CREEP:
        return ""
    more = 100 * sizes[0][1] / sizes[-1][1] - 100
    return f"{sizes[0][0]} is {more:.0f} % bigger than {sizes[-1][0]}, {len(sizes) - 1} versions before"


def run(report):
    signed = kept.signed(kept.aside(report.folder) / "signed")
    if not signed:
        raise SystemExit("No signed APK is kept any more")
    inside(report, *signed[0])
    sizes = [(version, file.stat().st_size) for version, file in signed]
    report.did(f"The size of {len(sizes)} versions")
    report.measured["size of each version, KB"] = {version: size // 1024 for version, size in sizes}
    creep = grown(sizes)
    if creep:
        report.find("The size of the app", creep, area="engine", key="apk|creep", evidence=report.measured)


def rehearsal(folder):
    return pretend(folder)


def pretend(folder):
    """Two small APKs, as the two checks that read them take them: the second with a new permission and a picture."""
    import zipfile
    from unittest import mock
    files = []
    for number, version in enumerate(("0.2", "0.1")):
        file = folder / f"Supernova_{version}.apk"
        inside = {"classes.dex": b"dex" * (900 if number else 1000), "res/a.png": b"a"}
        if not number:
            inside["assets/new.bin"] = b"new" * 4000
        with zipfile.ZipFile(file, "w") as into:
            for name, held in inside.items():
                # With a date of its own: the clock is a pretend one while this is tested
                into.writestr(zipfile.ZipInfo(name), held)
        files.append((version, file))

    def answers(*words):
        tree = ('E: manifest (line=1)\n  E: uses-permission (line=2)\n'
                '    A: http://schemas.android.com/apk/res/android:name(0x01010003)='
                '"android.permission.%s" (Raw: "x")\n')
        if words[1] == "resources":
            return '    resource 0x7f010001 string/a\n      () "Kettles of NOVA"\n'
        return tree % ("CAMERA" if "0.2" in str(words[-1]) else "INTERNET")
    return [mock.patch.object(kept, "signed", lambda *_, **__: files), mock.patch.object(apk, "aapt2", answers)]
