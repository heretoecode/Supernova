#!/usr/bin/env python3
"""The test machine as a file server for the checks of files and transfers (the test expansion).

A folder of made-up files behind a Windows share and SFTP (network.py), each reached through a line that can be slowed,
cut or hung. Every file's bytes come from a seed, so a copy can be compared with what it should be.
"""
import hashlib
import random
import subprocess
from pathlib import Path

import network
import remote
from remote import ask, shell

SMB, SFTP = 1445, 2022


def bytes_of(seed, size):
    """The same bytes for the same seed, a megabyte at a time."""
    chance = random.Random(seed)
    while size > 0:
        piece = min(size, 1 << 20)
        yield chance.randbytes(piece)
        size -= piece


def make(path, size, seed):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("wb") as into:
        for piece in bytes_of(seed, size):
            into.write(piece)
    return path


def sha(path):
    summed = hashlib.sha256()
    with Path(path).open("rb") as file:
        while piece := file.read(1 << 20):
            summed.update(piece)
    return summed.hexdigest()


def sums(folder):
    """{name: sha256} of every file in a folder and below."""
    folder = Path(folder)
    return {str(file.relative_to(folder)): sha(file) for file in sorted(folder.rglob("*")) if file.is_file()}


class Machine:
    """This machine's two servers and the lines to them."""

    def __init__(self, folder):
        self.folder = Path(folder).resolve()
        self.folder.mkdir(parents=True, exist_ok=True)
        network.shares(self.folder)
        self.lines = {"smb": network.Line(SMB, 445), "sftp": network.Line(SFTP, 22)}

    def address(self, kind, name=""):
        """What the app is given: the share, or the folder over SFTP."""
        if kind == "smb":
            return f"smbj://{network.HOST}:{SMB}/films/{name}"
        return f"sftp://{network.HOST}:{SFTP}{self.folder}/{name}"

    def join(self, kind, name=None, password=network.PASSWORD):
        """The connection saved in the app, as Files' Save does it."""
        return ask("share", address=self.address(kind), user=network.USER, password=password,
                   name=name or f"The {kind.upper()} machine")

    def permit(self):
        """New files can be read and written by the server's own user."""
        # What the server's own user made there is that user's: only root may change it
        for how in ([], ["sudo", "-n"]):
            if subprocess.run([*how, "chmod", "-R", "a+rwX", str(self.folder)], capture_output=True).returncode == 0:
                return
        print("some files of the pretend server could not be opened to all", flush=True)

    def close(self):
        for line in self.lines.values():
            if line.state != line.GONE:
                line.go()


def on_device(path):
    """The sha256 of a file on the emulator, or "" when it isn't there."""
    quoted = path.replace("'", "'\\''")
    return shell(f"sha256sum '{quoted}' 2>/dev/null", timeout=600).split(" ")[0]


def copies():
    """The app's list of copies by the name of their file; the last of a name wins."""
    return {one["name"]: one for one in ask("copies").get("copies", [])}


def both_sides(machine, name):
    """A folder on the Windows share as the app gets it, as this machine's own client gets it, and as it is."""
    heard = remote.job("listing", limit=60, address=machine.address("smb"))
    own = subprocess.run(["smbclient", "//127.0.0.1/films", "-U", f"{network.USER}%{network.PASSWORD}", "-c", "ls"],
                         capture_output=True, text=True, timeout=60, check=False)
    files = heard.get("files", [])
    return {"the app's listing holds it": [one for one in files if one.get("name") == name],
            "the app's listing": {"files": len(files), "failed": heard.get("failed"),
                                  "answered": heard.get("answered"), "last": files[-4:]},
            "this machine's own client": [line.strip() for line in own.stdout.splitlines() if name in line],
            "in the folder": sorted(file.name[:60] for file in machine.folder.iterdir())}


def until(finished, limit, step=2):
    """Waits for something to be true; the last answer."""
    ended = remote.time.time() + limit
    while remote.time.time() < ended:
        came = finished()
        if came:
            return came
        remote.time.sleep(step)
    return finished()
