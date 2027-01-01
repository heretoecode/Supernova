"""Check 16: audio formats.

One film with a track for each way of coding sound, and one film for each way alone. Every track is chosen while the
film plays: the player must take it, go on in time, and send sound to the television. How loud it is comes from
Android's own meter. Then the delay is set each way, and the film must still be heard and keep its place.
"""
import re
import time

import cinema
import media
import remote
from remote import shell

SURROUND = {name: media.SOUNDS[name] for name in ("AAC", "AC3", "E-AC3", "DTS", "TrueHD", "FLAC", "Opus", "PCM")}
#: The words by which each is known in what the player says of its tracks.
CALLED = {"E-AC3": "e-?ac-?3|dolby digital plus|dd\\+", "AC3": "ac-?3|dolby digital", "DTS": "dts|dca",
          "TrueHD": "true-?hd|mlp", "PCM": "pcm|wav", "MP3": "mp3|mpeg|layer"}
DELAYS = (0, 500, -500, 2000, 0)


def loudness(dump):
    """The loudest thing Android's mixer has written lately, in dB, or None when its meter says nothing. Pure."""
    levels = []
    for block in re.findall(r"Signal power history:(.*?)(?:\n\s*\n|\Z)", dump, re.S):
        levels += [float(number) for number in re.findall(r"(-?\d+\.\d+)(?=[\s\]]|$)", block)]
    levels = [level for level in levels if -200 < level <= 6]
    return max(levels) if levels else None


def sending(dump, uid):
    """Whether the app has a player that Android calls started. Pure."""
    return any(f"u/pid:{uid}/" in line and "state:started" in line for line in dump.splitlines())


def mixed(dump, pid):
    """Whether Android's mixer has a track of this process that is on. Pure."""
    return any(re.search(rf"\byes\s+{pid}\b", line) for line in dump.splitlines())


def heard(bench, where, name):
    """The sound arrives at the television's own mixer, and isn't silence."""
    uid = shell(f"dumpsys package {remote.APP} | grep -m1 -oE 'userId=[0-9]+'").strip().rpartition("=")[2]
    pid = (remote.alive() or ["none"])[0]
    players, mixer = shell("dumpsys audio", timeout=40), shell("dumpsys media.audio_flinger", timeout=40)
    if not sending(players, uid) and not mixed(mixer, pid):
        told = [line.strip() for line in (players + "\n" + mixer).splitlines()
                if f"{uid}/" in line or re.search(rf"\b{pid}\b", line)]
        bench.find(where, "Android has no sound playing from the app", area="player", key="no sound|" + name,
                   evidence={"uid, pid": [uid, pid], "what Android says of them": told[-30:]})
        return
    level = loudness(mixer)
    bench.measured[where] = level
    if level is not None and level < -60:
        bench.find(where, f"only silence comes out ({level} dB)", area="player", key="silence|" + name)


def goes_on(bench, where, name, seconds=4):
    before, began = cinema.told(), time.time()
    time.sleep(seconds)
    after, passed = cinema.told(), time.time() - began
    gone = (after.get("at", 0) - before.get("at", 0)) / 1000
    if after.get("state") != "playing" or abs(gone - passed) > 2.5:
        bench.find(where, f"in {passed:.0f} s it went on by {gone:.1f} s ({after.get('state')})", area="player",
                   key="stops|" + name)
    return after


def one_film(bench, folder, name, coder):
    file = media.many_sounds(folder, f"Sound {name}.mkv", {name: coder}, 25, "stereo")
    media.push(file)
    where = f"The player: {name} alone"
    bench.did(where)
    if not cinema.play(file.name):
        bench.find(where, f"it never starts: {cinema.told().get('error') or ''}", area="player",
                   key="never starts|" + name)
    else:
        time.sleep(3)
        heard(bench, where, name)
        goes_on(bench, where, name)
    bench.alive(where)
    cinema.close(bench)


def tracks(bench, folder):
    """The film with every track: each chosen in turn, there and back."""
    names = list(SURROUND)
    file = media.many_sounds(folder, "Many sounds.mkv", SURROUND, 240)
    media.push(file)
    if not cinema.play(file.name):
        bench.find("The player: a film with eight tracks", "it never starts", area="player")
        return
    time.sleep(3)
    listed = cinema.told().get("sounds", [])
    if len(listed) != len(names):
        bench.find("The player: a film with eight tracks", f"the player knows {len(listed)} of them", area="player")
    for number in [*range(len(listed)), *reversed(range(len(listed)))]:
        name = names[number]
        where = f"The player: to the {name} track mid-film"
        bench.did(where)
        if not re.search(CALLED.get(name, name), str(listed[number].get("format")), re.I):
            bench.find(where, f"it is told as {listed[number].get('format')}", area="player", key="called|" + name)
        if not cinema.choose("sound", number):
            bench.find(where, "the player refuses the track", area="player", key="refused|" + name)
            continue
        time.sleep(2.5)
        now = goes_on(bench, where, name, 3)
        if now.get("chosen", {}).get("mAudioTrack", number) != number:
            bench.find(where, f"track {now['chosen']['mAudioTrack']} is chosen", area="player", key="other|" + name)
        heard(bench, where, name)
        if not bench.alive(where):
            return
    delays(bench)


def delays(bench):
    cinema.choose("place", 20_000)
    time.sleep(3)
    for delay in DELAYS:
        where = f"The player: audio delay {delay} ms"
        bench.did(where)
        cinema.choose("sound_delay", delay)
        time.sleep(2)
        now = goes_on(bench, where, "a delay")
        if now.get("chosen", {}).get("mAvDelay", delay) != delay:
            bench.find(where, f"the player keeps {now['chosen']['mAvDelay']} ms", area="player")
        heard(bench, where, "a delay")


def run(bench):
    folder = bench.folder / "films"
    folder.mkdir(exist_ok=True)
    try:
        tracks(bench, folder)
        cinema.close(bench)
        for name, coder in media.SOUNDS.items():
            one_film(bench, folder, name, coder)
        silent(bench, folder)
    finally:
        media.clear()


def silent(bench, folder):
    """A film with no sound at all still plays."""
    file = folder / "No sound.mkv"
    media.ffmpeg("-f", "lavfi", "-i", media.scene(1280, 720, 24, 20), *media.H264, "-g", "48", file)
    media.push(file)
    where = "The player: a film with no sound"
    bench.did(where)
    if cinema.play(file.name):
        goes_on(bench, where, "no sound")
    else:
        bench.find(where, "it never starts", area="player")
    cinema.close(bench)


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]
