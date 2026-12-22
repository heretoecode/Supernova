#!/usr/bin/env python3
"""Checks the engine archive against its pinned SHA-256 and puts its libraries into the app's workspace (0.159.6)."""
import argparse
import hashlib
import json
import shutil
import tarfile
import tempfile
from pathlib import Path

BUILD = Path(__file__).resolve().parent
# The app's engine, and the one for the health check's emulator, each pinned by its run and SHA-256.
RELEASES = {"arm64-v8a": "engine-supernova159.release.json", "x86_64": "engine-supernova159.emulator.json"}


def sha256(path):
    with Path(path).open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def require(condition, message):
    if not condition:
        raise ValueError(message)


def check(payload, receipt, release, lock):
    require(receipt["source_commit"] == release["source_commit"], "The engine was built from another commit")
    require(receipt["lock_sha256"] == sha256(lock), "The engine's pinned source changed since it was built")
    listed = {item["path"]: item["sha256"] for item in receipt["libraries"]}
    folder = payload / "libraries"
    found = {str(path.relative_to(folder)): sha256(path) for path in folder.rglob("*") if path.is_file()}
    require(listed and listed == found, "The engine's files differ from its receipt")


def install(archive, root, evidence, release, lock, abi="arm64-v8a"):
    require(sha256(archive) == release["archive_sha256"], "Another engine archive than the pinned one")
    with tempfile.TemporaryDirectory(prefix="engine-") as temporary:
        payload = Path(temporary)
        with tarfile.open(archive) as packed:
            packed.extractall(payload, filter="data")
        receipt = json.loads((payload / "engine.json").read_text())
        check(payload, receipt, release, lock)
        for module in ("MediaLib", "FileCoreLibrary"):
            destination = root / module / "libs" / abi
            # An old library left behind would be packed with the new ones.
            require(not destination.exists() or not any(destination.iterdir()), "Not empty: " + str(destination))
            shutil.copytree(payload / "libraries" / module / "libs" / abi, destination, dirs_exist_ok=True)
    evidence.parent.mkdir(parents=True, exist_ok=True)
    evidence.write_text(json.dumps({"archive_sha256": release["archive_sha256"], "engine": receipt}, indent=2) + "\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, required=True)
    parser.add_argument("--artifact", type=Path, required=True, help="The engine run's unpacked artifact")
    parser.add_argument("--evidence", type=Path, required=True)
    parser.add_argument("--abi", choices=sorted(RELEASES), default="arm64-v8a")
    arguments = parser.parse_args()
    archives = list(arguments.artifact.rglob("Supernova_*_engine_" + arguments.abi + ".tar.gz"))
    require(len(archives) == 1, "One engine archive expected, found " + str(len(archives)))
    release = json.loads((BUILD / RELEASES[arguments.abi]).read_text())
    install(archives[0], arguments.root.resolve(), arguments.evidence, release,
            BUILD / "engine-supernova159.lock.json", arguments.abi)


if __name__ == "__main__":
    main()
