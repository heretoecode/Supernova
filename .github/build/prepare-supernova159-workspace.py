#!/usr/bin/env python3
"""Puts the app's libraries beside it (0.159.6): each at its pinned commit on Supernova's own branch.

The engine is built elsewhere (supernova-0159-engine.yml) and put in by install-supernova159-engine.py.
"""
import argparse
import importlib.util
import json
import subprocess
from pathlib import Path

BUILD = Path(__file__).resolve().parent


def git(folder, *arguments):
    return subprocess.check_output(["git", "-C", str(folder), *arguments], text=True).strip()


def fetch(item, folder):
    if folder.exists():
        raise ValueError("The library's folder must be new: " + str(folder))
    folder.mkdir(parents=True)
    git(folder, "init", "-q")
    git(folder, "fetch", "-q", "--depth=1", item["repository"], item["commit"])
    git(folder, "checkout", "-q", "--detach", "FETCH_HEAD")
    if git(folder, "rev-parse", "HEAD") != item["commit"]:
        raise ValueError("Another commit than the pinned one: " + item["name"])
    same_engine_source(item, folder)


def same_engine_source(item, folder):
    """The engine holds a part of this library, built from engine_commit: that part's source must still be the same."""
    built_from = item.get("engine_commit", item["commit"])
    if built_from == item["commit"]:
        return
    git(folder, "fetch", "-q", "--depth=1", item["repository"], built_from)
    for part in item["engine_source"]:
        if git(folder, "rev-parse", built_from + ":" + part) != git(folder, "rev-parse", "HEAD:" + part):
            raise ValueError(item["name"] + "/" + part + " changed since the engine was built: rebuild the engine")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, required=True, help="The folder that holds the app as Video")
    root = parser.parse_args().root.resolve()
    lock = json.loads((BUILD / "libraries.json").read_text())
    for item in lock["libraries"]:
        fetch(item, root / item["name"])
        print(item["name"], item["commit"])
    # The libraries carry Supernova's names already; the app's own manifest and files get them here.
    spec = importlib.util.spec_from_file_location("identity", BUILD / "prepare-foundation.py")
    identity = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(identity)
    identity.prepare(root)
    receipt = {"schema": 2, "libraries": lock["libraries"], "video_source": git(root / "Video", "rev-parse", "HEAD")}
    (root / "libraries-receipt.json").write_text(json.dumps(receipt, indent=2) + "\n")


if __name__ == "__main__":
    main()
