#!/usr/bin/env python3
"""Looks for planted secrets where they must never be (the test expansion): in any spelling, in files and in zips.

The secrets are made up here and belong to nobody. What is found is told by the secret's kind, never spelled out.
"""
import base64
import io
import zipfile
from urllib.parse import quote, quote_plus

import remote
from remote import adb, shell

#: What the robot signs in with: words that nothing else in the app could say by chance.
PLANTED = {"a password": "Zx9-marmalade-Vault", "another password": "Tiller!teapot%42", "a user name": "quillfeather77",
           "a server's name": "kettleworks-nas", "an API key": "k3ttl3w0rk5"}
#: These may stand where a connection is kept, for it can't be found again without them; a password may not.
ADDRESS = ("a user name", "a server's name")


def spellings(secret):
    """The ways a program may write a word down: as it is, in an address, in base64, as numbers."""
    plain = secret.encode()
    ways = {plain, quote(secret).encode(), quote_plus(secret).encode(), plain.hex().encode(),
            secret.encode("utf-16-le")}
    for shift in range(3):
        # In the middle of other words its base64 depends on where it starts; the ends that others touch are left off
        coded = base64.b64encode(b"x" * shift + plain)
        start = {0: 0, 1: 2, 2: 3}[shift]
        ways.add(coded[start:-4])
    return {way for way in ways if len(way) >= 8}


def inside(data, secrets=None):
    """The kinds of secret in some bytes, and in every file of a zip within them. Pure, for its test."""
    secrets = PLANTED if secrets is None else secrets
    lower = data.lower()
    found = {(kind, "") for kind, secret in secrets.items()
             if any(way in data or way.lower() in lower for way in spellings(secret))}
    if data[:2] == b"PK":
        try:
            with zipfile.ZipFile(io.BytesIO(data)) as packed:
                for name in packed.namelist():
                    found |= {(kind, f"{name} {deeper}".strip())
                              for kind, deeper in inside(packed.read(name) + b"\n" + name.encode(), secrets)}
        except (zipfile.BadZipFile, RuntimeError):
            pass
    return found


def around(data, secret, most=400):
    """The words before it, so that its place in the app can be found, with the secret itself left out."""
    at = data.lower().find(secret.lower().encode())
    if at < 0 and data[:2] == b"PK":
        with zipfile.ZipFile(io.BytesIO(data)) as packed:
            told = (around(packed.read(name), secret, most) for name in packed.namelist())
            return next((words for words in told if words), "")
    if at < 0:
        return ""
    before = data[max(0, at - most):at].decode(errors="replace").splitlines()
    return (before[-1] if before else "") + "<" + "here" + ">"


def own_files():
    """{path: bytes} of what the app keeps in its own folder, without the big caches of pictures."""
    listed = shell(f"run-as {remote.APP} find . -type f -size -4096k", timeout=120).splitlines()
    kept = {}
    for path in listed:
        if any(part in path for part in ("/code_cache/", "/image_cache/", "/dex", "health-")) or not path:
            continue
        kept[path] = adb("exec-out", f"run-as {remote.APP} cat '{path}'", raw=True, timeout=120)
    return kept


def shared_files():
    """The files the app wrote where other apps can read them."""
    listed = shell("find /sdcard/Download /sdcard/Documents /sdcard/Supernova /sdcard/Android/data/"
                   f"{remote.APP} -type f -size -65536k 2>/dev/null", timeout=120).splitlines()
    return {path: adb("exec-out", f"cat '{path}'", raw=True, timeout=300) for path in listed if path}
