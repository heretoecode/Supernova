"""Check 39: every internet address the app speaks to.

The whole app is used for half an hour while the emulator keeps a record of all that goes over its network, and the
robot reads from Android, twice a second, which of those lines are the app's own. Every one is named in the report. None
may go to a place that isn't on the list, none to the internet unprotected, and no key or login may stand in one that
is.
"""
import os
import re
import socket
import struct
import threading
import time
from pathlib import Path

import places
import remote
from remote import ask, press, shell

#: Where the app has business, each with its reason.
KNOWN = {"themoviedb.org": "details and where to watch", "tmdb.org": "pictures", "trakt.tv": "watched history",
         "omdbapi.com": "ratings", "introdb.app": "intros", "theintrodb.org": "intros",
         "opensubtitles.com": "subtitles",
         "opensubtitles.org": "subtitles", "youtube.com": "trailers", "ytimg.com": "trailers", "ggpht.com": "trailers",
         "googlevideo.com": "trailers", "github.com": "its own updates", "githubusercontent.com": "its own updates"}
#: Google's own web view, which only comes with a trailer.
WITH_TRAILERS = re.compile(r"(^|\.)(google|gstatic|googleapis|doubleclick|googlesyndication|google-analytics)\.\w+$")
WORDS = re.compile(rb"(?i)(api_?key|token|password|secret|authorization)[=:]")


# ---- the record ----

def packets(data):
    """(from, its port, to, its port, "tcp" or "udp", what it carries) of each packet of a pcap record. Pure."""
    if len(data) < 24:
        return
    order = "<" if data[:4] in (b"\xd4\xc3\xb2\xa1", b"\x4d\x3c\xb2\xa1") else ">"
    at = 24
    while at + 16 <= len(data):
        length = struct.unpack(order + "I", data[at + 8:at + 12])[0]
        frame = data[at + 16:at + 16 + length]
        at += 16 + length
        kind = frame[12:14]
        if kind == b"\x08\x00":
            whole = frame[14:]
            head = (whole[0] & 15) * 4 if whole else 0
            protocol, ends = whole[9] if len(whole) > 20 else 0, (whole[12:16], whole[16:20])
            body = whole[head:struct.unpack(">H", whole[2:4])[0]] if len(whole) > 20 else b""
        elif kind == b"\x86\xdd" and len(frame) > 54:
            protocol, ends, body = frame[20], (frame[22:38], frame[38:54]), frame[54:]
        else:
            continue
        if protocol not in (6, 17) or len(body) < 8:
            continue
        here, there = (socket.inet_ntop(socket.AF_INET if len(end) == 4 else socket.AF_INET6, end) for end in ends)
        ports = struct.unpack(">HH", body[:4])
        carried = body[(body[12] >> 4) * 4:] if protocol == 6 and len(body) > 12 else body[8:]
        yield here, ports[0], there, ports[1], "tcp" if protocol == 6 else "udp", carried


def name_in(packet, at, deep=0):
    """(a name in an answer of a name server, where it ends)."""
    parts, end = [], None
    while at < len(packet) and packet[at] and deep < 20:
        if packet[at] >= 192:
            end = end or at + 2
            at, deep = struct.unpack(">H", packet[at:at + 2])[0] & 0x3FFF, deep + 1
            continue
        parts.append(packet[at + 1:at + 1 + packet[at]].decode("ascii", "replace"))
        at += packet[at] + 1
    return ".".join(parts).lower(), end or at + 1


def found_names(packet):
    """[(name asked for, address)] in an answer of a name server. Pure."""
    found = []
    try:
        asked, answers = struct.unpack(">HH", packet[4:8])
        name, at = name_in(packet, 12)
        at += 4
        for _ in range(answers if asked == 1 else 0):
            _, at = name_in(packet, at)
            kind, _, _, length = struct.unpack(">HHIH", packet[at:at + 10])
            value = packet[at + 10:at + 10 + length]
            if kind in (1, 28):
                found.append((name, socket.inet_ntop(socket.AF_INET if kind == 1 else socket.AF_INET6, value)))
            at += 10 + length
    except (struct.error, IndexError, ValueError, OSError):
        pass
    return found


def greeted(carried):
    """The name a protected line begins with (TLS's own hello), or "". Pure."""
    if carried[:1] != b"\x16" or carried[5:6] != b"\x01":
        return ""
    try:
        at = 43
        at += 1 + carried[at]
        at += 2 + struct.unpack(">H", carried[at:at + 2])[0]
        at += 1 + carried[at] + 2
        while at + 4 <= len(carried):
            kind, length = struct.unpack(">HH", carried[at:at + 4])
            if kind == 0:
                return carried[at + 9:at + 4 + length].decode("ascii", "replace").lower()
            at += 4 + length
    except (IndexError, struct.error):
        pass
    return ""


def read(data):
    """
    What a record holds: {address: names} and {(address, port): "protected", or the first words that went bare}. Pure.
    """
    names, lines = {}, {}
    for here, port, there, to, kind, carried in packets(data):
        if kind == "udp" and port == 53:
            for name, address in found_names(carried):
                names.setdefault(address, set()).add(name)
        if kind != "tcp" or not carried or to >= 32768:
            continue
        name = greeted(carried)
        if name:
            names.setdefault(there, set()).add(name)
        if (there, to) not in lines:
            lines[(there, to)] = "protected" if carried[:1] == b"\x16" else carried[:300]
    return names, lines


def address_of(text):
    """"0202000A:01BB" of Linux's own table as ("10.0.2.2", 443). Pure."""
    told, _, port = text.partition(":")
    raw = b"".join(struct.pack("<I", int(told[at:at + 8], 16)) for at in range(0, len(told), 8))
    if len(raw) == 16 and raw[:12] == b"\0" * 10 + b"\xff\xff":
        raw = raw[12:]
    return socket.inet_ntop(socket.AF_INET if len(raw) == 4 else socket.AF_INET6, raw), int(port, 16)


def lines_of(table, uid):
    """The far ends of one app's lines in /proc/net/tcp. Pure."""
    found = set()
    for line in table.splitlines():
        parts = line.split()
        if len(parts) > 7 and parts[7] == str(uid) and ":" in parts[2]:
            address, port = address_of(parts[2])
            if port:
                found.add((address, port))
    return found


def at_home(address):
    """An address that never leaves the house. Pure."""
    return bool(re.match(r"(10|127|192\.168|172\.(1[6-9]|2\d|3[01]))\.|::1$|f[cde]", address))


def owner(name):
    return next((known for known in KNOWN if name == known or name.endswith("." + known)), None)


class Watcher(threading.Thread):
    """Android's own table of lines, read twice a second."""

    def __init__(self, uid):
        super().__init__(daemon=True)
        self.uid = uid
        self.seen = set()
        self.over = threading.Event()

    def run(self):
        while not self.over.wait(0.5):
            self.seen |= lines_of(shell("cat /proc/net/tcp /proc/net/tcp6"), self.uid)


def used(bench):
    """Every page, a film, a search for what isn't here, a title's page with its tabs, a scan of a new film."""
    for place, _ in places.visit(bench):
        bench.did("used: " + place.name)
    ask("pref", name="omdb_api_key", kind="words", value="made0up0")
    for words in ("Orchard", "Ferry", "Kettle and Quill S01E01"):
        ask("open", words=words)
        time.sleep(12)
        press("down", pause=1)
        for _ in range(5):
            press("right", pause=3)
        press("back", pause=2)
    bench.home()
    bench.walk.place("search")
    ask("type", words="bWF0cml4")
    time.sleep(12)
    bench.home()
    if bench.film("Kettle and Quill"):
        time.sleep(20)
        bench.out_of_player()
    ask("pref", name="omdb_api_key", kind="gone", value="")


def judge(bench, seen, names, lines):
    told = {}
    for address, port in sorted(seen):
        if at_home(address):
            continue
        called = sorted(names.get(address, ())) or [address]
        bench.did(f"{called[0]}:{port}")
        told[f"{address}:{port}"] = called
        where = f"{called[0]}, port {port}"
        if called == [address]:
            bench.find(where, "the app speaks to an address without a name", area="network-files", key="address|bare")
        elif not any(map(owner, called)):
            if any(WITH_TRAILERS.search(name) for name in called):
                bench.measured.setdefault("Google's own", []).append(called[0])
            else:
                bench.find(where, "the app speaks to it, and it isn't on the list", area="settings", serious=True,
                           key="address|" + called[0])
        first = lines.get((address, port))
        if isinstance(first, bytes):
            bench.find(where, "what goes there isn't protected", area="settings", serious=True, key="bare|" + called[0],
                       evidence={"it begins": first.split(b"\r\n")[0][:60].decode(errors="replace").partition("?")[0]})
            if WORDS.search(first):
                bench.find(where, "a key or login stands in it, for all to read", area="settings", serious=True,
                           key="bare key|" + called[0])
    bench.measured["addresses"] = told


def run(bench):
    record = Path(os.environ.get("SUPERNOVA_CAPTURE", ""))
    uid = re.search(r"(?:appId|userId)=(\d+)", shell(f"dumpsys package {remote.APP} | grep -m1 -E 'appId=|userId='"))
    if uid is None:
        bench.skip("the app's own lines", "Android doesn't say who the app is")
        return
    watcher = Watcher(uid[1])
    watcher.start()
    used(bench)
    watcher.over.set()
    watcher.join()
    time.sleep(5)
    names, lines = read(record.read_bytes()) if record.is_file() else ({}, {})
    if not names:
        bench.skip("the names behind the addresses", "the emulator kept no record")
        return
    bench.measured["names asked for by the whole television"] = sorted(set().union(*names.values()))
    judge(bench, watcher.seen, names, lines)


def rehearsal(folder):
    """One line to a place nobody knows, as Android's table has it."""
    import sys
    from unittest import mock
    here = sys.modules[__name__]
    real = remote.shell
    table = "  0: 0F02000A:9C40 04030201:01BB 01 0:0 00:0 0 10123 0 1"

    def said(command, **more):
        if "dumpsys package" in command:
            return "    appId=10123"
        return table if "/proc/net/tcp" in command else real(command, **more)
    return [mock.patch.object(here, "shell", said)]
