#!/usr/bin/env python3
"""Every job's reports in one (the test expansion): what ran, what it found, and what is new since the last run.

    gather.py --in reports --out summary [--before last/summary.json] [--build 0.162.2]

It leaves summary.json, summary.md for people, and issues.json: one issue ready to open for each fault, new ones first.
It opens none itself. What was found twice by different checks stays two findings, but shows each other's numbers.
"""
import argparse
import json
from pathlib import Path

import plan

AREAS = {"player": "player", "playback": "player", "home": "home-details-search", "details": "home-details-search",
         "search": "home-details-search", "library": "home-details-search", "files": "network-files",
         "transfers": "network-files", "servers": "network-files", "settings": "settings",
         "diagnostics": "diagnostics", "engine": "engine", "design": "design"}


def read(folder):
    """The reports, the parts of one check put together."""
    checks = {}
    for file in sorted(Path(folder).rglob("report-*.json")):
        told = json.loads(file.read_text())
        number = told["check"]
        if number == 0:
            continue
        whole = checks.setdefault(number, {
            "check": number, "name": told["name"], "parts": 0, "seconds": 0, "covered": 0, "skipped": [],
            "findings": [],
            "measured": {}, "failed": []})
        whole["parts"] += 1
        whole["seconds"] = max(whole["seconds"], told["seconds"])
        whole["covered"] += told["covered"]
        whole["skipped"] += told["skipped"]
        whole["measured"].update(told["measured"])
        if told["failed"]:
            whole["failed"].append(told["failed"])
        for found in told["findings"]:
            merge(whole["findings"], dict(found, check=number, job=file.parent.name))
    return [checks[number] for number in sorted(checks)]


def merge(findings, found):
    known = next((one for one in findings if one["key"] == found["key"]), None)
    if known is None:
        findings.append(found)
        return
    known["times"] += found["times"]
    known["places"] += [place for place in found["places"] if place not in known["places"]]


def compared(checks, before):
    """Marks each finding new or known, and tells which known ones have gone. Pure, for its test."""
    known = {(one["check"], found["key"]) for one in before.get("checks", []) for found in one["findings"]}
    ran = {one["check"] for one in checks if not one["failed"]}
    now = set()
    for one in checks:
        for found in one["findings"]:
            found["new"] = (one["check"], found["key"]) not in known
            now.add((one["check"], found["key"]))
    return sorted(key for key in known - now if key[0] in ran)


def missing(checks, chosen):
    """The parts that should have reported and did not: a machine that fell over must not look like a clean sheet."""
    came = {one["check"]: one["parts"] for one in checks}
    return [f"{check.number} {check.name}: {came.get(check.number, 0)} of {check.parts} parts reported"
            for check in chosen if came.get(check.number, 0) < check.parts]


def issue(found, name, build):
    """An issue as it would be opened: no pictures and nothing private, for the repository is public."""
    steps = " → ".join(found.get("steps", [])[-30:])
    times = "once" if found["times"] == 1 else f"{found['times']} times"
    body = [f"**Where:** {'; '.join(found['places'][:8])}", f"**What:** {found['what']}",
            f"**Seen:** {times}, on {build or 'this build'}, by health check {found['check']} ({name}).",
            f"**Replay:** `tools/health/check.py --out health --seed {found['seed']} {found['check']}`"]
    if steps:
        body.append(f"**The last keys before it:** {steps}")
    if found.get("evidence"):
        body.append("**Evidence:**\n```\n" + shortened(found["evidence"]) + "\n```")
    if found.get("picture"):
        body.append(f"A picture and the whole page's views are in the run's artifact `{found['job']}` "
                    f"(`{found['picture']}`).")
    body.append("**The emulator's own doing:** " + found["emulator"] if found["emulator"]
                else "Nothing points to the emulator itself as the cause.")
    where = found["places"][0]
    labels = ["bug", "health-run"] + ([AREAS[found["area"]]] if found["area"] in AREAS else [])
    return {"title": f"{where}: {found['what']}"[:160], "body": "\n\n".join(body), "labels": labels,
            "check": found["check"], "key": found["key"], "new": found.get("new", True), "serious": found["serious"],
            "emulator": bool(found["emulator"])}


def shortened(evidence, most=3000):
    if isinstance(evidence, dict) and isinstance(evidence.get("log"), str):
        evidence = evidence["log"]
    told = evidence if isinstance(evidence, str) else json.dumps(evidence, indent=1, ensure_ascii=False)
    return told[:most]


def in_words(checks, gone, silent, build):
    found = [(one, finding) for one in checks for finding in one["findings"]]
    ours = [pair for pair in found if not pair[1]["emulator"]]
    lines = [f"# The full health run{' of ' + build if build else ''}", "",
             f"{len(checks)} checks ran and tested {sum(one['covered'] for one in checks)} things. They found "
             f"{len(ours)} faults, {sum(1 for _, one in ours if one.get('new'))} of them new, and "
             f"{len(found) - len(ours)} things that are the emulator's own doing.", ""]
    if silent:
        lines += ["## Didn't report", ""] + [f"- {line}" for line in silent] + [""]
    stopped = [one for one in checks if one["failed"]]
    if stopped:
        lines += ["## Stopped halfway", ""]
        lines += [f"- {one['check']} {one['name']}: {why.strip().splitlines()[-1][:300]}"
                  for one in stopped for why in one["failed"]] + [""]
    for title, wanted in (("New since the last run", True), ("Known already", False)):
        those = sorted((pair for pair in ours if bool(pair[1].get("new")) == wanted),
                       key=lambda pair: (not pair[1]["serious"], pair[1]["check"]))
        if those:
            lines += [f"## {title}", "", "| Check | Where | What | Times |", "| --- | --- | --- | --- |"]
            lines += [f"| {one['check']} | {cell('; '.join(finding['places'][:4]))} | "
                      f"{'**Serious.** ' if finding['serious'] else ''}{cell(finding['what'])} | {finding['times']} |"
                      for one, finding in those] + [""]
    if gone:
        lines += [f"## No longer found: {len(gone)}", ""] + [f"- {number}: {cell(key)}" for number, key in gone] + [""]
    lines += ["## Every check", "", "| Check | Tested | Skipped | Found | Minutes |", "| --- | --- | --- | --- | --- |"]
    lines += [f"| {one['check']} {one['name']} | {one['covered']} | {len(one['skipped'])} | {len(one['findings'])} | "
              f"{round(one['seconds'] / 60)} |" for one in checks]
    return "\n".join(lines) + "\n"


def cell(words):
    return str(words).replace("|", "/").replace("\n", " ")[:240]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--in", dest="folder", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--before", type=Path)
    parser.add_argument("--build", default="")
    parser.add_argument("--only", default="")
    chosen = parser.parse_args()
    checks = read(chosen.folder)
    before = json.loads(chosen.before.read_text()) if chosen.before and chosen.before.exists() else {}
    gone = compared(checks, before)
    wanted = {int(number) for number in chosen.only.split(",") if number.strip()}
    due = [check for check in plan.CHECKS.values() if check.built and "reports" not in check.needs
           and (not wanted or check.number in wanted)]
    silent = missing(checks, due)
    chosen.out.mkdir(parents=True, exist_ok=True)
    names = {one["check"]: one["name"] for one in checks}
    issues = [issue(found, names[found["check"]], chosen.build) for one in checks for found in one["findings"]]
    issues.sort(key=lambda one: (one["emulator"], not one["new"], not one["serious"]))
    summary = {"build": chosen.build, "checks": checks, "gone": gone, "silent": silent}
    (chosen.out / "summary.json").write_text(json.dumps(summary, indent=1, ensure_ascii=False) + "\n")
    (chosen.out / "issues.json").write_text(json.dumps(issues, indent=1, ensure_ascii=False) + "\n")
    words = in_words(checks, gone, silent, chosen.build)
    (chosen.out / "summary.md").write_text(words)
    print(words)


if __name__ == "__main__":
    main()
