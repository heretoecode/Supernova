"""Check 18: bad files.

Films cut short, with holes in them, with their lists of contents gone, empty, of noise, with another kind's ending;
and files that say they are far larger than they are, or claim a hundred gigabytes. Each is opened in the player, from
this television and over a share, and lies in the library while it is scanned. The player must play what there is, or
say that it can't and let go: no crash, no ring without end.
"""
import struct
import time

import cinema
import media
import remote
import servers
from remote import ask, shell

#: The player must have made up its mind by then.
PATIENCE = 75
MIB = 1 << 20


def spoiled(good, moved):
    """{name: bytes}: everything that can be wrong with a film. `moved` is an MP4 with its contents listed last."""
    hole = bytearray(good)
    for at in range(len(good) // 5, len(good), len(good) // 5):
        hole[at:at + 4096] = bytes(len(hole[at:at + 4096]))
    noise = b"".join(servers.bytes_of(7, 2 * MIB))
    # An MP4 whose only box says that it holds a hundred gigabytes, and a Matroska whose segment says so
    huge_mp4 = moved[:32] + struct.pack(">I4sQ", 1, b"mdat", 100 << 30) + noise[:MIB]
    at = good.find(b"\x18\x53\x80\x67")
    huge_mkv = good[:at + 4] + b"\x01" + (100 << 30).to_bytes(7, "big") + good[at + 12:] if at > 0 else good
    return {"Cut in half.mkv": good[:len(good) // 2], "Only its head.mkv": good[:3000], "With holes.mkv": bytes(hole),
            "Empty.mkv": b"", "One byte.mkv": b"\x1a", "Noise.mkv": noise, "Noise.mp4": noise, "Noise.avi": noise,
            "Contents missing.mp4": moved[:moved.rfind(b"moov") - 4], "A Matroska called.mp4": good,
            "An MP4 called.avi": moved, "Words called.mkv": b"Nothing but words, over and over.\n" * 900,
            "A hundred gigabytes.mp4": huge_mp4, "A hundred gigabytes.mkv": huge_mkv,
            "No ending": good, "Zeros.ts": bytes(MIB)}


#: These hold a whole film, whatever they are called.
PLAYABLE = {"A Matroska called.mp4", "An MP4 called.avi", "A hundred gigabytes.mkv"}


class Bad:
    def __init__(self, bench):
        self.bench = bench

    def opened(self, where, name, start):
        self.bench.did(where)
        began = time.time()
        start()
        ended = ""
        while time.time() - began < PATIENCE and not ended:
            now = cinema.told()
            said = " | ".join(remote.words()[0])
            if now.get("state") == "playing" and now.get("at", 0) > 0:
                ended = "plays"
            elif "Couldn't open" in said or "Try again" in said:
                ended = "says that it can't"
            elif remote.front()[1] != "PlayerActivity" and time.time() - began > 8:
                ended = "has gone back"
            time.sleep(1)
        took = round(time.time() - began, 1)
        self.bench.measured.setdefault("what came of each", {})[where] = f"{ended or 'nothing'}, {took} s"
        if not self.bench.alive(where):
            return
        if not ended:
            self.bench.find(where, f"after {PATIENCE} s it neither plays nor says why not: {said[:160]}", area="player",
                            serious=True, key="no end|" + name)
        elif name in PLAYABLE and ended != "plays":
            self.bench.find(where, f"it holds a whole film, and the player {ended}: {said[:160]}", area="player",
                            key="whole|" + name)
        if ended == "plays" and name not in PLAYABLE:
            time.sleep(12)
            self.bench.alive(where)
        cinema.close(self.bench)

    def scanned(self, names):
        """The library with all of them in it: the scan ends, and the good films stay."""
        where = "Bad files in the library"
        self.bench.did(where)
        before = ask("library").get("videos", 0)
        ask("setup", roots="file:///storage/emulated/0/Movies/Supernova,file:///storage/emulated/0/Movies/Samples")
        time.sleep(20)
        servers.until(lambda: not ask("library").get("scanning"), 180)
        now = ask("library").get("videos", 0)
        self.bench.measured["bad files that came into the library"] = now - before
        if now < before:
            self.bench.find(where, f"{before - now} good films have left the library", area="library", serious=True)
        self.bench.alive(where)


def run(bench):
    good = media.make(media.Sample("good", media.H264, size=(640, 360), seconds=30), bench.folder).read_bytes()
    moved = media.make(media.Sample("moved", media.H264, "mp4", size=(640, 360), seconds=30), bench.folder)
    share = bench.folder / "share"
    share.mkdir(exist_ok=True)
    files = spoiled(good, moved.read_bytes())
    for name, body in files.items():
        (share / name).write_bytes(body)
    media.push(*sorted(share.iterdir()))
    machine = servers.Machine(share)
    check = Bad(bench)
    try:
        for name in files:
            check.opened(f"{name}, from this television", name, lambda name=name: cinema.play(name, wait=1))
        machine.join("smb")
        for name in sorted(files)[::2]:
            check.opened(f"{name}, over a share", name, lambda name=name: shell(
                f"am start -a android.intent.action.VIEW -d '{machine.address('smb', name.replace(' ', '%20'))}' "
                f"-t video/* -n {cinema.PLAYER}"))
        check.scanned(files)
    finally:
        machine.close()
        media.clear()
        ask("setup", roots="file:///storage/emulated/0/Movies/Supernova")


def rehearsal(folder):
    from unittest import mock

    import network
    film = b"\x1a\x45\xdf\xa3" + bytes(40) + b"\x18\x53\x80\x67" + bytes(900) + b"moov" + bytes(9000)
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(film)),
            mock.patch.object(network, "shares")]
