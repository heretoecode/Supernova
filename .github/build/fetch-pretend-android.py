#!/usr/bin/env python3
"""The pretend Androids the tests run on, fetched before the tests and checked against pretend-android.json.

Robolectric fetches each by itself in the middle of the tests and gives up at the first refusal: Maven Central's
"429, too many requests" ended three of the conformance runs of December 2026 that way. Here Google's own mirror of
Maven Central is asked first, then Central, a few times over, and only the files known from before are taken.
"""
import argparse
import concurrent.futures
import hashlib
import json
import time
import urllib.request
from pathlib import Path

PLACES = ("https://maven-central.storage-download.googleapis.com/maven2", "https://repo1.maven.org/maven2")
FOLDER = "org/robolectric/android-all-instrumented"
STORE = Path(__file__).with_name("pretend-android.json")
WAITS = (0, 5, 20, 60, 120)


def read(address):
    with urllib.request.urlopen(address, timeout=120) as answer:
        return answer.read()


def fetched(path, wanted, places=PLACES, waits=WAITS, reading=read):
    """The file's bytes from the first place that has it whole; every place is asked again after each wait."""
    trouble = []
    for wait in waits:
        time.sleep(wait)
        for place in places:
            try:
                data = reading(f"{place}/{path}")
            except OSError as refused:
                trouble.append(f"{place}: {refused}")
                continue
            if hashlib.sha512(data).hexdigest() == wanted:
                return data
            trouble.append(f"{place}: not the file it should be")
    raise SystemExit(f"{path} could not be fetched:\n  " + "\n  ".join(trouble))


def keep(repository, version, kind, wanted):
    name = f"android-all-instrumented-{version}.{kind}"
    there = repository / FOLDER / version / name
    if there.exists() and hashlib.sha512(there.read_bytes()).hexdigest() == wanted:
        return f"{name}: already here"
    data = fetched(f"{FOLDER}/{version}/{name}", wanted)
    there.parent.mkdir(parents=True, exist_ok=True)
    there.write_bytes(data)
    there.with_name(name + ".sha512").write_text(wanted)
    return f"{name}: {len(data) / 1e6:.1f} MB"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repository", type=Path, default=Path.home() / ".m2" / "repository")
    repository = parser.parse_args().repository
    versions = json.loads(STORE.read_text()).values()
    with concurrent.futures.ThreadPoolExecutor(4) as hands:
        jobs = [hands.submit(keep, repository, one["version"], kind, one[kind])
                for one in versions for kind in ("jar", "pom")]
        for job in jobs:
            print(job.result(), flush=True)


if __name__ == "__main__":
    main()
