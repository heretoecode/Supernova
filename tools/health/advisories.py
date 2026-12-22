"""0.160.3 item 7: the libraries inside the app, checked for known security faults and newer versions.

    python3 tools/health/advisories.py --inventory build/foundation/runtime-artifacts.json --out advisories.json

The inventory is what the build really packs (gradlew foundationDependencyInventory). Faults come from OSV, the open
database GitHub's own advisories feed; newer versions from Google's and Maven Central's lists. Only the libraries'
public names and versions are sent. Nothing here fails a run.
"""
import argparse
import json
import re
import sys
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

OSV = "https://api.osv.dev/v1"
SHELVES = ("https://dl.google.com/dl/android/maven2", "https://repo1.maven.org/maven2")
UNFINISHED = re.compile(r"(alpha|beta|rc|cr|m\d|snapshot|dev|eap|preview)", re.IGNORECASE)


def ask(address, body=None):
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(address, data=data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=30) as answer:
        return answer.read()


def coordinates(inventory):
    return sorted({entry["coordinate"] for entry in inventory if entry["coordinate"].count(":") == 2})


def known_faults(names, asking=ask):
    """{coordinate: [fault, ...]} for the libraries with a published fault that this version still has."""
    queries = []
    for name in names:
        group, module, version = name.split(":")
        queries.append({"package": {"ecosystem": "Maven", "name": f"{group}:{module}"}, "version": version})
    answers = json.loads(asking(OSV + "/querybatch", {"queries": queries}))["results"]
    found = {}
    for name, answer in zip(names, answers):
        for fault in answer.get("vulns", []):
            found.setdefault(name, []).append(describe(json.loads(asking(f"{OSV}/vulns/{fault['id']}")), name))
    return found


def describe(fault, name):
    group, module, _ = name.split(":")
    fixed = set()
    for part in fault.get("affected", []):
        if part.get("package", {}).get("name") != f"{group}:{module}":
            continue
        for span in part.get("ranges", []):
            fixed.update(event["fixed"] for event in span.get("events", []) if "fixed" in event)
    return {
        "id": fault["id"],
        "also": fault.get("aliases", []),
        "severity": fault.get("database_specific", {}).get("severity", "UNKNOWN"),
        "summary": fault.get("summary", ""),
        "fixed_in": sorted(fixed),
    }


def newest(name, asking=ask):
    """The newest finished version on either shelf, or None when neither has the library (a fork, for example)."""
    group, module, _ = name.split(":")
    for shelf in SHELVES:
        address = f"{shelf}/{group.replace('.', '/')}/{module}/maven-metadata.xml"
        try:
            listed = ET.fromstring(asking(address)).iter("version")
        except (urllib.error.URLError, ET.ParseError, OSError):
            continue
        finished = [item.text for item in listed if not UNFINISHED.search(item.text)]
        if finished:
            return finished[-1]
    return None


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("--inventory", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--versions-only", action="store_true")
    args = parser.parse_args(argv)
    names = coordinates(json.loads(Path(args.inventory).read_text()))
    report = {"libraries": len(names), "faults": {}, "newer": {}}
    if not args.versions_only:
        try:
            report["faults"] = known_faults(names)
        except (urllib.error.URLError, OSError) as unreachable:
            report["unreachable"] = str(unreachable)
    for name in names:
        latest = newest(name)
        if latest and latest != name.rsplit(":", 1)[-1]:
            report["newer"][name] = latest
    Path(args.out).write_text(json.dumps(report, indent=2) + "\n")
    print(f"{len(names)} libraries; {len(report['faults'])} with a known fault; {len(report['newer'])} with a newer "
          "version")
    for name, faults in report["faults"].items():
        for fault in faults:
            print(f"FAULT {name}: {fault['severity']} {fault['id']} fixed in {', '.join(fault['fixed_in']) or '?'}: "
                  f"{fault['summary']}")
    for name, latest in report["newer"].items():
        print(f"NEWER {name} -> {latest}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
