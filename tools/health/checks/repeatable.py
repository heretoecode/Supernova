"""Check 78: repeatable builds: the same source, built twice from nothing, gives the same APK.

If it doesn't, nobody can prove that the APK on the television came from the code on GitHub, and every update looks
bigger than it is. The files in the two are compared one by one, and what differs is named.
The minute of the build, which About shows, is the one thing that may differ.
"""
import hashlib
import re
import shutil
import zipfile

import javatests


def timeless(name, data):
    """A code file without the minute it was built, which build.gradle puts in on purpose, nor its own sums. Pure."""
    if not name.endswith(".dex"):
        return data
    return data[:8] + re.sub(rb"20\d\d-\d\d-\d\d \d\d:\d\d", b"the minute it was", data[32:])


def contents(file):
    """{file inside: (its fingerprint, its place in the APK)}."""
    with zipfile.ZipFile(file) as opened:
        return {one.filename: (hashlib.sha256(timeless(one.filename, opened.read(one.filename))).hexdigest(), at)
                for at, one in enumerate(opened.infolist())}


def differences(first, second):
    """{what: the files}. Pure."""
    both = [name for name in first if name in second]
    told = {"only in the first": sorted(set(first) - set(second)),
            "only in the second": sorted(set(second) - set(first)),
            "not the same inside": sorted(name for name in both if first[name][0] != second[name][0]),
            "in another place": sorted(name for name in both if first[name] != second[name]
                                       and first[name][0] == second[name][0])}
    return {what: names for what, names in told.items() if names}


def built(report, number):
    made = javatests.APP / "build/outputs/apk/noamazon/release"
    # Everything made again, and nothing taken from a store of earlier work
    fine, said = javatests.gradle("assembleNoamazonRelease", "--rerun-tasks", "--no-build-cache", timeout=3000,
                                  log=report.folder / f"build{number}.log")
    files = sorted(made.glob("*.apk"))
    if not fine or len(files) != 1:
        raise SystemExit(f"Build {number} failed: {said[-1500:]}")
    return shutil.copyfile(files[0], report.folder / f"{number}.apk")


def run(report):
    first, second = built(report, 1), built(report, 2)
    inside = contents(first)
    found = differences(inside, contents(second))
    if found == {"not the same inside": ["assets/dexopt/baseline.prof"]}:
        # It holds the sums of the code files, so the minute is in it as well
        found = {}
    report.did(f"{len(inside)} files of two builds")
    same = hashlib.sha256(first.read_bytes()).digest() == hashlib.sha256(second.read_bytes()).digest()
    report.measured["the two APKs are the same"] = same
    if found:
        report.find("Two builds of the same code", "; ".join(f"{len(names)} files {what}, such as {names[0]}"
                                                            for what, names in found.items()),
                    area="engine", key="repeatable", evidence={what: names[:60] for what, names in found.items()})
    elif not same and list(inside) != list(contents(second)):
        report.find("Two builds of the same code", "the files inside are the same, but the APK round them isn't",
                    area="engine", key="repeatable|wrapping")
    for file in (first, second):
        # 28 MB each, and worth nothing once they are compared
        file.unlink()


def rehearsal(folder):
    import sys
    from unittest import mock

    def made(report, number):
        file = report.folder / f"{number}.apk"
        with zipfile.ZipFile(file, "w") as into:
            into.writestr(zipfile.ZipInfo("classes.dex"), str(number))
        return file
    return [mock.patch.object(sys.modules[__name__], "built", made)]
