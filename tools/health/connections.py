#!/usr/bin/env python3
"""Files › Connections, gone through with the remote (the test expansion): a row by its name, its buttons, its folders,
and what the app has kept of a login."""
import sqlite3
import tempfile
import time
from pathlib import Path

import page as pages
import remote
from remote import adb, press, shell


def row(bench, name, limit=14):
    """The remote on this connection's own row; False when there is none."""
    if not bench.tab("network", "semantic:tabs.1"):
        return False
    for _ in range(limit):
        press("down", pause=0.6)
        on = remote.state().get("focus") or {}
        if any(name in words for words in [on.get("words", ""), *on.get("around", [])]):
            return True
    return False


def button(label):
    """The button of the focused row with these words, or that choice under its More, pressed; False without one."""
    def same(view):
        return view.focusable and view.says_all().strip() == label
    if pages.reach(same, limit=8, searching="right") is None:
        if label == "More" or pages.look().find(lambda view: view.focusable and view.says_all().strip() == "More") \
                is None or not button("More") or pages.reach(same, limit=12) is None:
            return False
    press("ok", pause=1.5)
    return True


def names():
    """The files and folders on the screen of a folder being browsed, by their names."""
    return [tag.partition("files.item:")[2] for view in pages.look().shown() for tag in view.tags
            if "files.item:" in tag]


def words():
    return " | ".join(remote.words()[0])


def answer(name):
    """The second line of a connection's own row: what it holds, or what Test said of it last."""
    said = remote.words()[0]
    return next((after for one, after in zip(said, said[1:]) if one.startswith(name)), "not on the page")


def waits(least=0, limit=60):
    """How long until no loading ring turns any more, in s; None when it still does at the limit."""
    began = time.time()
    time.sleep(least)
    while time.time() - began < limit:
        if not remote.words()[1]:
            return round(time.time() - began, 1)
        time.sleep(1)
    return None


def logins():
    """[(address, user, password as it lies on the disk)] from the app's own database."""
    with tempfile.TemporaryDirectory() as folder:
        for end in ("", "-wal", "-shm"):
            body = adb("exec-out", f"run-as {remote.APP} cat databases/credentials_db{end} 2>/dev/null", raw=True)
            if body:
                (Path(folder) / ("logins" + end)).write_bytes(body)
        if not (Path(folder) / "logins").exists():
            return []
        with sqlite3.connect(Path(folder) / "logins") as kept:
            try:
                return [tuple(map(str, one)) for one in kept.execute("SELECT * FROM credentials_table")]
            except sqlite3.DatabaseError:
                return []


def full(leave_kb=2048):
    """Fills the television's storage up to the last two megabytes; `emptied` gives it back."""
    free = int(shell("df -k /data | tail -1").split()[3])
    shell(f"fallocate -l {max(1, free - leave_kb)}K /data/local/tmp/ballast", timeout=300)


def emptied():
    shell("rm -f /data/local/tmp/ballast")
