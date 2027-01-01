"""Check 40: known holes in the libraries, and what their licences ask.

Every library in the app, as docs/foundation/RUNTIME_SBOM.json lists them (conformance proves it against what Gradle
really takes), and every C library in the engine by the commit it is built from, asked of the public list of known holes
(OSV, which gathers CVE, GitHub and OSS-Fuzz). NOVA's own versions of a library are asked for under the name and number
they come from. Holes judged before, such as those put right in our own build of Jetty, stand in judged_holes.json;
those that one of the engine's own patches puts right are named in that patch.
Then: each has a licence the app may ship with, and its text is in the app.
"""
import json
import re
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
OSV = "https://api.osv.dev/v1"
#: NOVA's copies, by the name their holes are known under.
REALLY = {"com.github.nova-video-player.jupnp:org.jupnp": "org.jupnp:org.jupnp",
          "com.github.nova-video-player.jupnp:org.jupnp.support": "org.jupnp:org.jupnp.support",
          "com.github.nova-video-player.jupnp:org.jupnp.android": "org.jupnp:org.jupnp.android",
          "com.github.nova-video-player:jcifs-ng": "eu.agno3.jcifs:jcifs-ng",
          "com.github.nova-video-player:sardine-android": "com.github.thegrizzlylabs:sardine-android",
          "com.github.nova-video-player:smbj": "com.hierynomus:smbj"}
#: {hole: where it was judged} of those that stay in the list by the library's number, though the app is safe from them.
JUDGED = json.loads((ROOT / "tools/health/judged_holes.json").read_text())
#: Licences that let the app carry the work, given its text and a way to the source.
FINE = {"Apache-1.1", "Apache-2.0", "BSD-2-Clause", "BSD-3-Clause", "CC-BY-4.0", "CDDL-1.0", "CDDL-1.1", "EPL-1.0",
        "FTL",
        "GPL-2.0-only WITH Classpath-exception-2.0", "ISC", "LGPL-2.1-or-later", "Libpng", "MIT", "Zlib",
        "Apache-2.0 WITH LLVM-exception", "additional notices",
        "Component-specific terms; LGPL/GPL source and modification information"}


def patched():
    """{hole: the patch that closes it}, of the patches the engine is really built with."""
    build = ROOT / ".github/build"
    told = {}
    for one in json.loads((build / "engine-supernova159.lock.json").read_text()).get("patches", []):
        # What stands before the first change says what the patch is for
        about = (build / one["path"]).read_text(errors="replace").split("\ndiff ")[0]
        told.update({hole: f"put right in the engine by {one['path']}" for hole in re.findall(r"CVE-\d+-\d+", about)})
    return told


def ask(address, body=None):
    request = urllib.request.Request(address, json.dumps(body).encode() if body else None,
                                     {"Content-Type": "application/json", "User-Agent": "library-check"})
    with urllib.request.urlopen(request, timeout=60) as answer:
        return json.load(answer)


def libraries():
    """[(name shown, what to ask)]: the app's own, then the engine's."""
    told = []
    listed = json.loads((ROOT / "docs/foundation/RUNTIME_SBOM.json").read_text())["artifacts"]
    for coordinate in sorted({one["coordinate"] for one in listed}):
        name, _, version = coordinate.rpartition(":")
        known = REALLY.get(name, name)
        if known != name:
            version = re.sub(r"^v|-nova\d*$", "", version)
        told.append((f"{known} {version}", {"package": {"name": known, "ecosystem": "Maven"}, "version": version}))
    for one in json.loads((ROOT / ".github/build/engine-supernova159.lock.json").read_text())["sources"]:
        told.append((f"{one['name']} {one['tag'] or one['commit'][:9]}", {"commit": one["commit"]}))
    return told


def known():
    """{library: [hole]} of those with one: {id, also, summary, severity, fixed}."""
    asked = libraries()
    found = {}
    for start in range(0, len(asked), 100):
        part = asked[start:start + 100]
        answers = ask(f"{OSV}/querybatch", {"queries": [query for _, query in part]})["results"]
        for (name, query), answer in zip(part, answers, strict=True):
            for hole in answer.get("vulns", []):
                found.setdefault(name, []).append(told(ask(f"{OSV}/vulns/{hole['id']}"), query))
    return asked, {name: once(holes) for name, holes in found.items()}


def told(hole, query):
    """What matters of one hole. Pure."""
    fixed = []
    for affected in hole.get("affected", []):
        if "package" in query and affected.get("package", {}).get("name") != query["package"]["name"]:
            continue
        fixed += [event["fixed"] for spans in affected.get("ranges", []) for event in spans.get("events", [])
                  if "fixed" in event]
    severity = hole.get("database_specific", {}).get("severity") or next(
        (one.get("score", "") for one in hole.get("severity", [])), "")
    return {"id": hole["id"], "also": hole.get("aliases", []), "severity": severity, "fixed": sorted(set(fixed))[:6],
            "summary": hole.get("summary") or hole.get("details", "")[:200], "withdrawn": bool(hole.get("withdrawn"))}


def once(holes):
    """One hole is often listed by several: CVE, GitHub and OSS-Fuzz. Pure."""
    kept, seen = [], set()
    for hole in sorted(holes, key=lambda one: one["id"]):
        names = {hole["id"], *hole["also"]}
        if not hole["withdrawn"] and not names & seen:
            kept.append(hole)
        seen |= names
    return kept


def licence_faults(listed, catalogue, engine, text):
    """What is wrong with the licences. Pure but for `text`, which reads one of the app's legal texts."""
    wrong = []
    for name, licence in [(one["coordinate"], one.get("licence")) for one in listed] + [
            (one["name"], one.get("licence")) for one in catalogue]:
        known_ones = [part for part in re.split(r" AND | OR ", licence or "") if part]
        choice = " OR " in (licence or "")
        fine = [part in FINE for part in known_ones]
        if licence not in FINE and not (any(fine) if choice else fine and all(fine)):
            wrong.append((name, f"its licence is {licence or 'not known'}, which nobody has looked at"))
    for one in catalogue:
        if len(text(one["text_asset"])) < 400:
            wrong.append((one["name"], "the app doesn't carry its licence's text"))
    for one in engine:
        mine = next((entry for entry in catalogue if entry["name"].lower() == one["name"].lower()), None)
        if mine is None:
            wrong.append((one["name"], "it is in the engine, but not in the app's list of licences"))
        elif one["tag"] and not re.fullmatch(r"[0-9a-f]{40}", one["tag"]) and mine["version"] != one["tag"]:
            wrong.append((one["name"], f"the app's list says {mine['version']}, the engine has {one['tag']}"))
    return wrong


def run(report):
    try:
        asked, found = known()
    except (urllib.error.URLError, TimeoutError) as gone:
        asked, found = [], {}
        report.skip("Known holes", f"the public list didn't answer: {gone}")
    for name, _ in asked:
        report.did(name)
    judged = {**JUDGED, **patched()}
    for name, holes in found.items():
        for hole in holes:
            why = next((judged[one] for one in (hole["id"], *hole["also"]) if one in judged), None)
            if why:
                report.measured.setdefault("judged before", {})[hole["id"]] = why
                continue
            fixed = f"; put right in {', '.join(hole['fixed'])}" if hole["fixed"] else "; no version puts it right yet"
            report.find(name, f"{hole['id']}: {hole['summary'][:200]}{fixed}", area="engine",
                        serious=hole["severity"].upper() == "CRITICAL", key=f"hole|{name.split(' ')[0]}|{hole['id']}",
                        evidence=hole)
    report.measured["libraries asked about"] = len(asked)
    listed = json.loads((ROOT / "docs/foundation/RUNTIME_SBOM.json").read_text())["artifacts"]
    catalogue = json.loads((ROOT / "assets/foundation/licences.json").read_text())["components"]
    engine = json.loads((ROOT / ".github/build/engine-supernova159.lock.json").read_text())["sources"]

    def text(name):
        file = ROOT / "assets" / name
        return file.read_text() if file.is_file() else ""
    report.did(f"The licences of {len(listed)} libraries and {len(catalogue)} entries in the app's list")
    for name, what in licence_faults(listed, catalogue, engine, text):
        report.find(f"The licence of {name}", what, area="docs", key=f"licence|{name}")


def rehearsal(folder):
    import sys
    from unittest import mock

    def answer(address, body=None):
        if body:
            return {"results": [{"vulns": [{"id": "OSV-1"}]} if not at else {} for at in range(len(body["queries"]))]}
        return {"id": "OSV-1", "summary": "A pretend hole", "affected": []}
    return [mock.patch.object(sys.modules[__name__], "ask", answer)]
