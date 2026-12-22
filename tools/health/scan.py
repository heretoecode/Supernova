"""0.160.3 item 4: the deeper code scanners, run on the compiled app and its two libraries after a build.

    python3 tools/health/scan.py --root nova --out nova/Video/build/scanners

Two free scanners read every line: SpotBugs (possible crashes on something missing, waits that can hang, work
shared between threads without care) and PMD (files, streams, cursors and connections left open). Lint's own check
adds screens touched from the wrong thread. The counts are compared with docs/0.160/SCANNERS.json: they may only go
down. Report-only: the run is never failed, it prints "SCANNERS WENT UP" and says where to look.
"""
import argparse
import glob
import hashlib
import json
import os
import re
import subprocess
import sys
import tarfile
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
STORE = Path("docs/0.160/SCANNERS.json")
TOOLS = {
    "spotbugs": (
        "https://github.com/spotbugs/spotbugs/releases/download/4.9.8/spotbugs-4.9.8.tgz",
        "2eb8e0f2b223c22ffa2ce0c1cf1be4127dde19d240b8f7ce69a5fd3ad5c36ff3",
    ),
    "pmd": (
        "https://github.com/pmd/pmd/releases/download/pmd_releases%2F7.17.0/pmd-dist-7.17.0-bin.zip",
        "440f6855769c1a651cebd735133cba188df077881af31bd923766b869482bebd",
    ),
}
# What each SpotBugs kind means in plain words. A kind that is not listed is not counted.
LEFT_OPEN = "left open"
MISSING = "possible crash on something missing"
WAITS = "waits and locks"
WRONG_THREAD = "screen touched from the wrong thread"
KINDS = {
    "OS_OPEN_STREAM": LEFT_OPEN,
    "OS_OPEN_STREAM_EXCEPTION_PATH": LEFT_OPEN,
    "ODR_OPEN_DATABASE_RESOURCE": LEFT_OPEN,
    "OBL_UNSATISFIED_OBLIGATION": LEFT_OPEN,
    "NP_NULL_ON_SOME_PATH": MISSING,
    "NP_NULL_ON_SOME_PATH_EXCEPTION": MISSING,
    "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE": MISSING,
    "NP_ALWAYS_NULL": MISSING,
    "NP_ALWAYS_NULL_EXCEPTION": MISSING,
    "NP_GUARANTEED_DEREF": MISSING,
    "NP_NULL_PARAM_DEREF": MISSING,
    "NP_NULL_PARAM_DEREF_NONVIRTUAL": MISSING,
    "NP_NONNULL_PARAM_VIOLATION": MISSING,
    "NP_UNWRITTEN_FIELD": MISSING,
    "NP_CLOSING_NULL": MISSING,
    "RCN_REDUNDANT_NULLCHECK_WOULD_HAVE_BEEN_A_NPE": MISSING,
    "WA_NOT_IN_LOOP": WAITS,
    "UL_UNRELEASED_LOCK": WAITS,
    "UL_UNRELEASED_LOCK_EXCEPTION_PATH": WAITS,
    "IS2_INCONSISTENT_SYNC": WAITS,
    "DC_DOUBLECHECK": WAITS,
    "LI_LAZY_INIT_UPDATE_STATIC": WAITS,
    "STCAL_INVOKE_ON_STATIC_DATE_FORMAT_INSTANCE": WAITS,
    "TLW_TWO_LOCK_WAIT": WAITS,
}
MODULES = ("Video", "MediaLib", "FileCoreLibrary")


def fetch(name, into):
    """The scanner, downloaded once and checked against its pinned fingerprint."""
    address, wanted = TOOLS[name]
    into.mkdir(parents=True, exist_ok=True)
    archive = into / address.rsplit("/", 1)[-1]
    if not archive.exists():
        urllib.request.urlretrieve(address, archive)
    found = hashlib.sha256(archive.read_bytes()).hexdigest()
    if found != wanted:
        archive.unlink()
        raise SystemExit(f"{name}: the download is not the pinned one ({found})")
    home = into / name
    if not home.exists():
        home.mkdir()
        if archive.suffix == ".zip":
            with zipfile.ZipFile(archive) as packed:
                packed.extractall(home)
        else:
            with tarfile.open(archive) as packed:
                packed.extractall(home, filter="data")
    return next(home.iterdir())


def class_folders(root):
    folders = []
    for module in MODULES:
        for path in sorted((root / module / "build/intermediates/javac").glob("*elease/*/classes")):
            folders.append(path)
    return folders


def libraries():
    gradle = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches"
    jars = [p for p in gradle.glob("modules-2/files-2.1/**/*.jar") if "sources" not in p.name]
    jars += gradle.glob("*/transforms/**/jars/classes.jar")
    platforms = sorted(Path(os.environ["ANDROID_HOME"]).glob("platforms/android-*/android.jar"))
    return [str(p) for p in jars + platforms[-1:]]


def filter_file(into):
    path = into / "kinds.xml"
    kinds = ",".join(sorted(KINDS))
    path.write_text(f'<FindBugsFilter><Match><Bug pattern="{kinds}"/></Match></FindBugsFilter>')
    return path


def run_spotbugs(home, root, out):
    report = out / "spotbugs.xml"
    aux = out / "libraries.txt"
    aux.write_text("\n".join(libraries()))
    command = ["java", "-Xmx3g", "-jar", str(home / "lib/spotbugs.jar"), "-textui", "-effort:max", "-low",
               "-xml:withMessages", "-include", str(filter_file(out)), "-auxclasspathFromFile", str(aux),
               "-output", str(report)] + [str(p) for p in class_folders(root)]
    subprocess.run(command, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return report


def run_pmd(home, root, out):
    report = out / "pmd.txt"
    folders = [root / "Video/src/main/java", root / "MediaLib/src", root / "FileCoreLibrary/src"]
    command = ["bash", str(home / "bin/pmd"), "check", "--no-cache", "--no-fail-on-violation", "--no-progress",
               "-R", str(HERE / "left-open.xml"), "-f", "text", "-r", str(report),
               "-d", ",".join(str(p) for p in folders if p.exists())]
    subprocess.run(command, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return report


def spotbugs_findings(report):
    findings = []
    for bug in ET.parse(report).getroot().iter("BugInstance"):
        group = KINDS.get(bug.get("type"))
        line = bug.find("SourceLine")
        if line is None:
            line = bug.find("Class/SourceLine")
        if group is None or line is None:
            continue
        message = " ".join((bug.findtext("LongMessage") or bug.get("type")).split())
        findings.append((group, line.get("sourcepath", "?"), int(line.get("start") or 0), message))
    return findings


PMD_LINE = re.compile(r"^(\S+\.java):(\d+):\s*(CloseResource):\s*(.*)$")


def pmd_findings(text):
    findings = []
    for line in text.splitlines():
        match = PMD_LINE.match(line)
        if match:
            path = re.sub(r"^.*/(?=com/archos/|httpimage/|org/)", "", match.group(1))
            findings.append((LEFT_OPEN, path, int(match.group(2)), match.group(4)))
    return findings


def thread_findings(pattern):
    findings = []
    for name in glob.glob(pattern):
        for issue in ET.parse(name).getroot().iter("issue"):
            if issue.get("id") in ("WrongThread", "WrongThreadInterprocedural"):
                place = issue.find("location")
                findings.append((WRONG_THREAD, place.get("file", "?"), int(place.get("line") or 0),
                                 issue.get("message", "")))
    return findings


def counts(findings):
    result = {group: 0 for group in (MISSING, LEFT_OPEN, WAITS, WRONG_THREAD)}
    for group, *_ in findings:
        result[group] += 1
    return result


def compare(now, stored):
    """The groups that went up, in words; an empty list when nothing did."""
    problems = []
    for group, number in now.items():
        before = stored.get(group)
        if before is not None and number > before:
            problems.append(f"{group}: {number}, stored {before}")
    return problems


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", required=True, help="the folder that holds Video, MediaLib and FileCoreLibrary")
    parser.add_argument("--out", required=True)
    parser.add_argument("--tools", default=None, help="where the two scanners are kept between runs")
    args = parser.parse_args(argv)
    root = Path(args.root).resolve()
    out = Path(args.out).resolve()
    out.mkdir(parents=True, exist_ok=True)
    tools = Path(args.tools).resolve() if args.tools else out / "tools"
    findings = spotbugs_findings(run_spotbugs(fetch("spotbugs", tools), root, out))
    findings += pmd_findings(run_pmd(fetch("pmd", tools), root, out).read_text(errors="replace"))
    findings += thread_findings(str(root / "Video/build/reports/lint-results*.xml"))
    findings.sort()
    lines = [f"{group} | {path}:{line} | {message}" for group, path, line, message in findings]
    (out / "scanners.txt").write_text("\n".join(lines) + "\n")
    now = counts(findings)
    (out / "scanners.json").write_text(json.dumps(now, indent=2) + "\n")
    store = root / "Video" / STORE
    stored = json.loads(store.read_text())["counts"] if store.exists() else {}
    for group, number in now.items():
        print(f"SCANNER {group}: {number} (stored {stored.get(group, 'not recorded yet')})")
    for problem in compare(now, stored):
        print(f"::warning::SCANNERS WENT UP: {problem}; see scanners.txt in the evidence")
    return 0


if __name__ == "__main__":
    sys.exit(main())
