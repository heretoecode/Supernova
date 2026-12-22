#!/usr/bin/env python3
"""Start-up profiles (0.160.5 item 2): which of the app's code a start and a scroll use, so Android readies it ahead.

    python3 tools/health/startup.py collect --out health
        on the debug build, after `walk.py --only-library`: starts and scrolls the app, then writes
        health/baseline-prof.txt and health/startup-prof.txt
    python3 tools/health/startup.py measure --out health
        on the release build: cold starts without and with the profile
    python3 tools/health/startup.py --read log
        the two files back out of the job's log, into src/main/baselineProfiles/

Android notes which methods run while the app is used; the build turns the list into assets/dexopt/baseline.prof, the
app hands it to Android on its first start, and Android compiles those methods ahead of the next ones.
"""
import argparse
import base64
import gzip
import json
import re
import statistics
import time
from pathlib import Path

import remote
from remote import ask, focus, press, settled, shell

ROOT = Path(__file__).resolve().parent.parent.parent
KEPT_IN = ROOT / "src" / "main" / "baselineProfiles"
FILES = ("baseline-prof.txt", "startup-prof.txt")
LINE = 3000
STARTS = 10
# Only in the emulator's debug build, or Android's own.
NOT_OURS = ("Lleakcanary/", "Lshark/", "Lcurtains/", "Lcom/squareup/leakcanary/", "Lradiography/", "Landroid/",
            "Ljava/", "Ljavax/", "Ldalvik/", "Llibcore/", "Lsun/", "Ljdk/", "Lcom/android/",
            "Lcom/archos/mediacenter/video/diagnostics/HealthProbe")
RULE = re.compile(r"^[HSP]*\[*(L[^;]+;)")


def rules(text):
    """The profile's lines about code the released app has, each once, in order."""
    kept = set()
    for line in text.splitlines():
        found = RULE.match(line.strip())
        if found and not found.group(1).startswith(NOT_OURS) and "[L" not in line.split("->")[0]:
            kept.add(line.strip())
    return sorted(kept, key=lambda line: (RULE.match(line).group(1), line))


def noted():
    """Android writes what it noted when told to (SIGUSR1), then says it in words."""
    for process in remote.alive():
        shell(f"kill -USR1 {process}")
    time.sleep(8)
    said = shell(f"pm dump-profiles --dump-classes-and-methods {remote.APP}", timeout=180)
    text = shell(f"cat /data/misc/profman/{remote.APP}-primary.prof.txt", timeout=60)
    if "->" not in text:
        base = shell("pm path " + remote.APP).splitlines()[0].partition(":")[2]
        found = shell(f"find /data/misc/profiles -path '*{remote.APP}*' -name '*.prof' -size +0").splitlines()
        print("dump-profiles said:", said[-300:], "| profiles:", found, flush=True)
        text = "\n".join(shell(f"profman --dump-classes-and-methods --profile-file={path} --apk={base} "
                               f"--dex-location={base}", timeout=180) for path in found)
    return text


def forget():
    shell(f"am force-stop {remote.APP}")
    shell(f"find /data/misc/profiles -path '*{remote.APP}*' -name '*.prof' -exec truncate -s 0 {{}} \\;")
    shell(f"rm -f /data/misc/profman/{remote.APP}*")


def collect(out):
    remote.adb("root")
    time.sleep(3)
    remote.adb("wait-for-device")
    print("adb is", shell("id -un"), flush=True)
    forget()
    for _ in range(3):
        print("start", remote.open_app(), "ms", flush=True)
        settled()
        time.sleep(3)
    keep(out / "startup-prof.txt", rules(noted()))
    from walk import Walk
    walk = Walk(out, False)
    walk.place("home")
    press("down", "right", "right", "right", "down", "right", "right", "down", "right", "up", "up")
    walk.film()
    walk.show()
    for name in ("movies", "tv"):
        walk.place(name)
        press("down", *["down"] * 6, *["right"] * 4, *["up"] * 6)
        settled()
    walk.tabbed("network")
    walk.place("home")
    keep(out / "baseline-prof.txt", rules(noted()))


def keep(path, lines):
    methods = sum("->" in line for line in lines)
    print(path.name, len(lines), "lines,", methods, "methods; focus on", focus(), flush=True)
    path.write_text("\n".join(lines) + "\n")
    packed = base64.b64encode(gzip.compress(path.read_bytes(), 9)).decode()
    parts = [packed[at:at + LINE] for at in range(0, len(packed), LINE)]
    for number, part in enumerate(parts, 1):
        print(f"PROFILE {path.name} {number}/{len(parts)} {part}", flush=True)


def read(log):
    pieces = {}
    for name, number, count, part in re.findall(r"PROFILE (\S+) (\d+)/(\d+) (\S+)", log.read_text(errors="replace")):
        pieces.setdefault((name, int(count)), {})[int(number)] = part
    KEPT_IN.mkdir(parents=True, exist_ok=True)
    for (name, count), parts in pieces.items():
        if name not in FILES or len(parts) != count:
            raise SystemExit(f"{name}: {len(parts)} of {count} parts")
        packed = "".join(parts[number] for number in range(1, count + 1))
        (KEPT_IN / name).write_bytes(gzip.decompress(base64.b64decode(packed)))
        print("written", KEPT_IN / name)


def starts(words):
    times = [remote.open_app() for _ in range(STARTS + 1)][1:]
    state = shell(f"dumpsys package dexopt | grep -A6 '{remote.APP}'")
    print(words, times, "| Android:", " ".join(re.findall(r"status=\S+|reason=\S+", state)), flush=True)
    return times


def measure(out):
    print("first start", remote.open_app(), "ms", flush=True)
    time.sleep(20)
    app = remote.APP
    report = {}
    print(shell(f"cmd package compile -m verify -f {app}", timeout=300), flush=True)
    report["without"] = starts("without the profile")
    said = shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE "
                 f"{app}/androidx.profileinstaller.ProfileInstallReceiver")
    print("handing the profile over:", said[-200:], flush=True)
    report["handed_over"] = "result=1" in said
    time.sleep(5)
    print(shell(f"cmd package compile -m speed-profile -f {app}", timeout=300), flush=True)
    report["with"] = starts("with the profile")
    for name in ("without", "with"):
        report["median_" + name] = statistics.median(report[name])
    (out / "startup.json").write_text(json.dumps(report, indent=1) + "\n")
    print("START-UP", json.dumps(report), flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("what", nargs="?", choices=["collect", "measure"])
    parser.add_argument("--out", type=Path, default=Path("health"))
    parser.add_argument("--read", type=Path, metavar="LOG")
    chosen = parser.parse_args()
    if chosen.read:
        read(chosen.read)
        return
    chosen.out.mkdir(parents=True, exist_ok=True)
    if chosen.what == "collect":
        ask("state")
        collect(chosen.out)
    else:
        measure(chosen.out)


if __name__ == "__main__":
    main()
