"""Check 62: the main checks on an ARM machine, with the engine the Shield itself runs.

Android stands in a container there (redroid.sh). First that it is the right engine at all: the app's own libraries for
64-bit ARM, each loaded by the app as it plays. Then the checks that lean on the engine and the ones that go through the
whole app, dealt over three machines. What they find here and not on the usual emulator is the ARM engine's own.
"""
import importlib
import re

import cinema
import media
import plan
import remote
from remote import shell

#: The checks repeated here: playing first, then the way through the app.
AGAIN = [15, 16, 17, 19, 20, 11, 42, 18, 23]
ENGINE = ("avos", "avcodec", "avformat", "avutil")


def machine(bench):
    """The processor, and that the app runs as 64-bit ARM code."""
    kinds = shell("getprop ro.product.cpu.abilist")
    bench.measured["processor"] = kinds
    bench.did("the processor: " + kinds)
    if "arm64-v8a" not in kinds:
        bench.find("The ARM machine", "Android says its processor is " + kinds, emulator="the machine, not the app")
    folder = shell(f"dumpsys package {remote.APP} | grep -m1 primaryCpuAbi")
    bench.did("the app's own processor kind")
    if "arm64-v8a" not in folder:
        bench.find("The app", "it is not installed as 64-bit ARM code: " + folder.strip(), area="engine")


def loaded(maps):
    """The app's own libraries in memory, from /proc/<pid>/maps. Pure, for its test."""
    return sorted(set(re.findall(r"/(lib[\w.+-]+\.so)", "\n".join(
        line for line in maps.splitlines() if "/data/app" in line or ".apk" in line or remote.APP in line))))


def engine(bench):
    """A film played by the engine; then which of its libraries are in memory."""
    if not bench.film():
        bench.find("The player on ARM", "a plain H.264 film didn't start", area="player", serious=True)
        return
    before = remote.playing()[1]
    remote.time.sleep(5)
    after = remote.playing()[1]
    bench.did("a film plays with the ARM engine")
    if after <= before:
        bench.find("The player on ARM", f"the film stands still at {after} s", area="player", serious=True)
    pid = (remote.alive() or ["self"])[0]
    maps = shell(f"cat /proc/{pid}/maps | grep '\\.so' | sort -u -k6", timeout=60)
    found = loaded(maps)
    bench.measured["libraries"] = found
    for name in ENGINE:
        bench.did("library " + name)
        if found and not any(name in one for one in found):
            bench.find("The engine on ARM", f"its library {name} is not in memory while a film plays", area="engine")
    bench.out_of_player()


def plain_and_lively(bench):
    """Run 10: films with nothing but a dark field never began here. Is it the size, the stillness, or neither?"""
    try:
        for plain in (False, True):
            for size in ((640, 360), (1920, 1080)):
                name = f"{'Still' if plain else 'Lively'} {size[1]}.mkv"
                film = bench.folder / name
                media.ffmpeg("-f", "lavfi", "-i", media.scene(*size, 24, 30, plain=plain), "-f", "lavfi", "-i",
                             "sine=f=330:r=48000:d=30", "-map", "0:v", "-map", "1:a", *media.H264, "-g", "48", "-c:a",
                             "aac", film)
                media.push(film)
                bench.did(name)
                plays = cinema.play(name)
                bench.measured.setdefault("starts", {})[name] = plays
                if not plays:
                    bench.find("The player on ARM: " + name, "the film never starts", area="player",
                               evidence=cinema.why_not())
                cinema.close(bench)
    finally:
        media.clear()


def after_an_end(bench, times=8):
    """Run 15: a film opened right after one that ran to its own end often stood still; after Back never."""
    names = ["Short one.mkv", "Short two.mkv"]
    for number, name in enumerate(names):
        film = bench.folder / name
        media.ffmpeg("-f", "lavfi", "-i", media.scene(640, 360, 24, 6), "-f", "lavfi", "-i",
                     f"sine=f={330 + number * 110}:r=48000:d=6", "-map", "0:v", "-map", "1:a", *media.H264, "-g", "48",
                     "-c:a", "aac", film)
        media.push(film)
    told = bench.measured.setdefault("starts after one that ended by itself: wait in s, and whether it plays", [])
    try:
        for wait in (0, 2, 6):
            for turn in range(times):
                shell("logcat -c")
                plays = cinema.play(names[turn % 2], wait=15)
                told.append([wait, plays])
                if not plays:
                    events = shell("logcat -b events -d -v time | grep -E 'm_on_|audio_focus' | tail -40")
                    focus = shell("dumpsys audio | grep -iE 'requestAudioFocus|abandonAudioFocus|dispatch' | tail -12")
                    bench.find("A film opened after one that ran to its end", "it is ready, and stands still until Play "
                               "is pressed", area="player", key="after an end",
                               evidence={"s after the end": wait, "what Android did with the pages": events[-5000:],
                                         "sound": focus[-2000:], **cinema.why_not()})
                    cinema.close(bench)
                    continue
                remote.time.sleep(5)
                for _ in range(40):
                    if remote.front()[1] != "PlayerActivity":
                        break
                    remote.time.sleep(0.3)
                remote.time.sleep(wait)
    finally:
        media.clear()
    bench.did("films one after another, each to its own end")


def often(bench, name="Lively 360.mkv", times=10):
    """Run 14: now and then a film that plays at other times never begins. How often, and what the player said then."""
    film = bench.folder / name
    media.ffmpeg("-f", "lavfi", "-i", media.scene(640, 360, 24, 30), "-f", "lavfi", "-i", "sine=f=330:r=48000:d=30",
                 "-map", "0:v", "-map", "1:a", *media.H264, "-g", "48", "-c:a", "aac", film)
    media.push(film)
    missed = []
    try:
        for number in range(times):
            shell("logcat -c")
            if not cinema.play(name):
                missed.append(number + 1)
                bench.find("The player: the same film, time after time", "now and then it never starts", area="player",
                           key="sometimes never", evidence=cinema.why_not())
            cinema.close(bench)
    finally:
        media.clear()
    bench.did(f"one film started {times} times")
    bench.measured["starts that never came, of " + str(times)] = missed


def run(bench):
    machine(bench)
    engine(bench)
    plain_and_lively(bench)
    often(bench)
    after_an_end(bench)
    for number in bench.share(AGAIN):
        check = plan.CHECKS[number]
        if not check.built:
            bench.skip(check.name, "it isn't built yet")
            continue
        began = len(bench.findings)
        # A shorter pass of each: one part in as many as the check itself has, chosen by the seed
        whole = bench.shard
        bench.shard = (bench.seed % check.parts + 1, check.parts)
        try:
            importlib.import_module("checks." + check.module).run(bench)
        finally:
            bench.shard = whole
        for found in bench.findings[began:]:
            found["where"] = "On ARM: " + found["where"]
            found["places"] = ["On ARM: " + place for place in found["places"]]
        bench.did(f"{check.name}, on ARM")
