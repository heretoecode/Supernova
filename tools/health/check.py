#!/usr/bin/env python3
"""Runs checks of the test expansion, one after the other, on the emulator already started:

    check.py --out health 11 54            these two
    check.py --out health 1:2/3            the second third of what check 1 goes through
    check.py --out health --seed 7 50      with another seed, or the one a finding names, to replay it

A check that stops halfway keeps what it had found, and the next one still runs.
"""
import argparse
import importlib
import sys
import time
import traceback
from pathlib import Path

import bench
import plan
import remote


def run(check, shard, out, seed):
    module = importlib.import_module("checks." + check.module)
    kind = bench.Bench if check.on in plan.WITH_ANDROID else bench.Report
    if kind is bench.Bench:
        remote.trail.clear()
        remote.still_there()
    failed = ""
    try:
        if kind is bench.Bench:
            ready(check, out)
    except SystemExit as stopped:
        # The checks after this one in the same job still get their turn
        failed = str(stopped)
    report = kind(out, check.number, check.name, seed, shard)
    if failed:
        report.save(failed)
        return False
    try:
        module.run(report)
        if kind is bench.Bench:
            report.alive("At the end")
            report.swallowed()
    except SystemExit as stopped:
        failed = str(stopped)
    except Exception:
        failed = traceback.format_exc()[-3000:]
    if not failed and not report.covered and not report.skipped:
        failed = "It tested nothing at all"
    report.save(failed)
    return not failed


def ready(check, out):
    """The app open, with the library it needs."""
    remote.like_a_tv()
    if not remote.alive():
        remote.open_app()
        time.sleep(8)
    helper = bench.Bench(out, 0, "getting ready")
    if "fresh" in check.needs:
        helper.fresh("library" in check.needs)
    elif "library" in check.needs:
        remote.open_again()
        remote.in_front()
        helper.library()
    if "root" in check.needs:
        remote.adb("root")
        remote.adb("wait-for-device", timeout=120)
        time.sleep(3)
        rooted = remote.shell("id -u") == "0"
        print("root:", "yes" if rooted else "this Android lets nobody be root", flush=True)
        if "rooted" in check.needs and not rooted:
            raise SystemExit("This check needs to be root, and can't be on this Android")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("checks", nargs="+", help="Check numbers, each with an optional part: 11, or 1:2/3")
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--seed", type=int, default=1)
    chosen = parser.parse_args()
    chosen.out.mkdir(parents=True, exist_ok=True)
    fine = True
    for asked in chosen.checks:
        number, _, part = asked.partition(":")
        check = plan.CHECKS[int(number)]
        shard = tuple(map(int, part.split("/"))) if part else (1, 1)
        fine = run(check, shard, chosen.out, chosen.seed) and fine
    return 0 if fine else 1


if __name__ == "__main__":
    sys.exit(main())
