#!/usr/bin/env python3
"""What earlier runs on GitHub kept (the test expansion): signed APKs, a conformance run's evidence, the last summary.

Reading only. On GitHub `gh` has the job's own token (GH_TOKEN); the token can read the runs and nothing else.
"""
import json
import os
import subprocess
from pathlib import Path

HOME = os.environ.get("GITHUB_REPOSITORY", "heretoecode/supernova")
SIGNED = "supernova-0157-signed-qa"
EVIDENCE = "supernova-0157-conformance-evidence"
SUMMARY = "supernova-health-summary"


def api(path):
    done = subprocess.run(["gh", "api", f"repos/{HOME}/{path}"], capture_output=True, text=True, timeout=120)
    if done.returncode:
        raise SystemExit(f"GitHub didn't answer {path}: {done.stderr.strip()[:300]}")
    return json.loads(done.stdout)


def aside(folder):
    """Where what is fetched goes: beside a check's own folder, not in it, or it would all be sent up again."""
    return Path(folder).resolve().parent.parent / "fetched" / Path(folder).name


def artifacts(name):
    """Those still there, the newest first."""
    listed = api(f"actions/artifacts?name={name}&per_page=100")["artifacts"]
    return sorted((one for one in listed if not one["expired"]), key=lambda one: one["created_at"], reverse=True)


def fetch(artifact, folder):
    """Unpacks one into a folder of its own."""
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    packed = folder / "artifact.zip"
    with packed.open("wb") as into:
        subprocess.run(["gh", "api", f"repos/{HOME}/actions/artifacts/{artifact['id']}/zip"], stdout=into, check=True,
                       timeout=900)
    subprocess.run(["unzip", "-oq", str(packed), "-d", str(folder)], check=True)
    packed.unlink()
    return folder


def signed(folder, most=20):
    """The signed APKs still kept, the newest first, one of each version: (version, file)."""
    found = {}
    for artifact in artifacts(SIGNED)[:most]:
        kept = fetch(artifact, Path(folder) / str(artifact["id"]))
        for file in kept.rglob("Supernova_*.apk"):
            found.setdefault(file.stem.partition("_")[2], file)
    return sorted(found.items(), key=lambda one: numbers(one[0]), reverse=True)


def numbers(version):
    """0.162.10 comes after 0.162.9."""
    return [int(part) for part in version.split(".") if part.isdigit()]


def last_summary(folder, own=""):
    """The summary of the run before this one, or None."""
    for artifact in artifacts(SUMMARY):
        if str(artifact["workflow_run"]["id"]) != str(own):
            found = list(fetch(artifact, folder).rglob("summary.json"))
            if found:
                return found[0]
    return None


def summaries(folder, most=30):
    """Every summary still kept, the oldest first."""
    kept = []
    for artifact in reversed(artifacts(SUMMARY)[:most]):
        for file in fetch(artifact, Path(folder) / str(artifact["id"])).rglob("summary.json"):
            kept.append((artifact["created_at"], json.loads(file.read_text())))
    return kept


if __name__ == "__main__":
    print(last_summary("last", os.environ.get("GITHUB_RUN_ID", "")) or "No run before this one is kept")
