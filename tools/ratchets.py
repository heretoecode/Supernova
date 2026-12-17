"""0.159.1 item 11: counts that may only go down.

The giant files' line counts are checked by tools/test_ratchets.py on every conformance run. The build's warning
count (javac "warning:" and Kotlin "w: " lines in the build log) and lint's warning count are checked by the
conformance workflow after the build, with:

    python3 tools/ratchets.py --build-log build/supernova155-conformance.log --lint 'build/reports/lint-results*.xml'

A stored count of null means "not recorded yet": the run prints the count and passes.
"""
import argparse
import glob
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

STORE = Path("docs/0.159/RATCHETS.json")
WARNING = re.compile(r"(^|\s)(warning:|w: )")


def load(root):
    return json.loads((Path(root) / STORE).read_text())


def line_count(path):
    with open(path, encoding="utf-8", errors="replace") as handle:
        return sum(1 for _ in handle)


def giant_file_problems(root):
    problems = []
    for name, stored in load(root)["giant_files"].items():
        path = Path(root) / name
        if not path.exists():
            continue
        now = line_count(path)
        if now > stored:
            problems.append(f"{name} grew: {now} lines, stored {stored}")
    return problems


def build_warnings(log_text):
    seen = set()
    for line in log_text.splitlines():
        if WARNING.search(line):
            seen.add(line.strip())
    return len(seen)


def lint_warnings(pattern):
    total = 0
    for name in glob.glob(pattern):
        root = ET.parse(name).getroot()
        total += sum(1 for issue in root.iter("issue") if issue.get("severity") == "Warning")
    return total


def compare(label, now, stored):
    if stored is None:
        print(f"{label}: {now} (not recorded yet; store this number)")
        return []
    print(f"{label}: {now} (stored {stored})")
    if now > stored:
        return [f"{label} went up: {now}, stored {stored}"]
    return []


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=".")
    parser.add_argument("--build-log")
    parser.add_argument("--lint")
    args = parser.parse_args(argv)
    stored = load(args.root)
    problems = giant_file_problems(args.root)
    if args.build_log:
        text = Path(args.build_log).read_text(errors="replace")
        problems += compare("Build warnings", build_warnings(text), stored["build_warnings"])
    if args.lint:
        problems += compare("Lint warnings", lint_warnings(args.lint), stored["lint_warnings"])
    for problem in problems:
        print("RATCHET: " + problem)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
