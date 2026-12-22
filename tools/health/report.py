#!/usr/bin/env python3
"""The health check's findings in plain words (0.160.3), from the files walk.py, heaps.sh and monkey.py leave."""
import json
import re
import sys
from pathlib import Path

LEAKS_SHOWN = 25
SLOW_SHOWN = 60
STACK_SHOWN = 14


def leaks(text):
    """The app's own leaks in one of LeakCanary's reports: each with what is held and how often."""
    start = text.find("APPLICATION LEAKS")
    end = text.find("LIBRARY LEAKS")
    if start < 0:
        return []
    found = []
    for block in re.split(r"\n(?=\d+ APPLICATION|\s*Displaying only|Signature: )", text[start:end]):
        signature = re.search(r"Signature: (\w+)", block)
        if not signature:
            continue
        held = re.findall(r"╰→ (\S+)", block) or ["unknown"]
        suspects = [line.strip("│ ├─↓") for line in block.splitlines() if "↓" in line and "~" not in line]
        why = re.findall(r"↓ (\S.*)\n│\s+~+", block)
        size = re.search(r"([\d.,]+ [kM]?B) in", block)
        found.append({"signature": signature.group(1)[:12], "held": held[-1], "by": why or suspects[-3:],
                      "size": size.group(1) if size else ""})
    return found


def told(stack):
    """The frames that say who asked: Java's and Android's own file handling is left out."""
    plumbing = r"(libcore|java|sun|jdk)\.|android\.app\.ActivityThread\$AndroidOs"
    ours = [line for line in stack if not re.match(plumbing, line)]
    return (ours or stack)[:STACK_SHOWN]


def table(heads, rows):
    lines = ["| " + " | ".join(heads) + " |", "|" + " --- |" * len(heads)]
    lines += ["| " + " | ".join(str(cell).replace("|", "/") for cell in row) + " |" for row in rows]
    return "\n".join(lines)


def walked(walk):
    parts = ["## The walk", f"First start {walk.get('first_start_ms')} ms; cold starts {walk.get('cold_start_ms')} ms; "
             f"library {walk.get('library')}"]
    rows = []
    for stop in walk.get("stops", []):
        now = stop.get("memory", {})
        after = stop.get("after", {})
        rows.append([stop["where"], stop.get("settled_s", ""), now.get("total", ""), now.get("java", ""),
                     now.get("native", ""), now.get("graphics", ""), now.get("activities", ""), after.get("total", ""),
                     after.get("activities", ""), after.get("views", "")])
    parts.append(table(["Page", "Settled s", "MB", "Java", "Native", "Graphics", "Activities", "MB after leaving",
                        "Activities after", "Views after"], rows))
    problems = walk.get("problems", [])
    parts.append(f"## Problems on the walk: {len(problems)}")
    parts += [f"- **{problem['where']}**: {problem['what']}" for problem in problems]
    if walk.get("failures"):
        parts.append("## What the app wrote down as failed")
        parts += [f"- {failure}" for failure in walk["failures"]]
    findings = sorted(walk.get("findings", {}).get("findings", []), key=lambda one: -one["times"])
    parts.append(f"## Work on the screen's own thread: {len(findings)} places")
    parts.append(table(["Times", "Kind", "Where", "Page"], [
        [one["times"], one["kind"], one["site"], one["page"] or one["screen"]] for one in findings[:SLOW_SHOWN]]))
    parts += ["**" + one["site"] + "**\n\n```\n" + "\n".join(told(one["stack"])) + "\n```"
              for one in findings[:SLOW_SHOWN] if one.get("stack")]
    return parts


def held(folder):
    parts = ["## Kept after closing"]
    seen = {}
    for file in sorted(folder.glob("*.txt")):
        for leak in leaks(file.read_text(errors="replace")):
            seen.setdefault(leak["signature"], dict(leak, pages=[]))["pages"].append(file.stem.split("-", 2)[-1])
    if not seen:
        return parts + ["Nothing found."]
    return parts + [f"- `{leak['held']}` {leak['size']}, after {', '.join(leak['pages'])}: held by {leak['by']}"
                    for leak in list(seen.values())[:LEAKS_SHOWN]]


def pressed(runs):
    parts = ["## Random buttons"]
    for run in runs:
        parts.append(f"- Seed {run['seed']}: {run['presses']} presses in {run['seconds']} s, "
                     f"{len(run['faults'])} faults, {run['memory'].get('total')} MB at the end")
        pages = run.get("pages", {})
        if pages:
            inside = sum(times for page, times in pages.items() if page != "outside")
            parts.append(f"  - In the app {100 * inside // sum(pages.values())} % of the time: "
                         + ", ".join(sorted(page for page in pages if page != "outside")))
        parts += [f"  - **{fault['kind']}**: {fault['what']} {fault['frame']}" for fault in run["faults"]]
        for stood in run.get("standing", []):
            parts.append("The app's main thread in the freeze (" + stood["load"] + "):\n```\n" + "\n".join(stood["main"])
                         + "\n```")
            parts.append("The thread that draws, at the same moment:\n```\n" + "\n".join(stood.get("drawing", []))
                         + "\n```")
        if run.get("before"):
            parts.append("The seconds before it:\n```\n" + "\n".join(line[:230] for line in run["before"]) + "\n```")
    return parts


def report(folder):
    parts = []
    walk = folder / "walk.json"
    if walk.exists():
        parts += walked(json.loads(walk.read_text()))
    if (folder / "heaps").is_dir():
        parts += held(folder / "heaps")
    monkey = folder / "monkey.json"
    if monkey.exists():
        parts += pressed(json.loads(monkey.read_text()))
    return "\n\n".join(parts or ["Nothing was measured."]) + "\n"


if __name__ == "__main__":
    print(report(Path(sys.argv[1])))
