"""Check 15: video formats.

Every sort of picture the app may meet, made here: the ways of coding, the ways of packing, every common frame rate,
interlaced and uneven ones, odd shapes, and pictures whose dots aren't square. Each is opened as a file manager would.
It must start, keep time, stand in its own shape with black beside it, show red, green, blue and yellow where they
belong, move, and end by itself. What the emulator's own decoders can't do is told apart from what the app can't.
"""
import concurrent.futures
import time

import cinema
import media
import remote
from remote import adb

#: Made elsewhere or not at all: ffmpeg reads VC-1 but can't write it.
NOT_MADE = {"VC-1": "ffmpeg can't write VC-1, so there is no made-up sample of it; WMV 8 stands in for its family"}
#: Drawing 4K or 60 frames with the processor alone is the emulator's trouble.
HEAVY = {"4K": "it draws 4K with the processor alone", "50 frames a second": "it draws with the processor alone",
         "59.94 frames a second": "it draws with the processor alone", "HEVC HDR": "it decodes without a chip",
         "60 frames a second": "it draws with the processor alone", "Interlaced H264": "it decodes without a chip"}


def shape(sample):
    return sample.aspect or sample.size[0] / sample.size[1]


def judged(sample, told, first, second, box):
    """What is wrong with a playing film: [(key, words)]. Pure."""
    wrong = []
    wide, tall = told.get("wide", 0), told.get("tall", 0)
    # Coded films are kept in blocks of sixteen: 1088 for 1080 is the same film
    if any(not 0 <= told - real < 16 for told, real in zip(sorted((wide, tall)), sorted(sample.size))) \
            and not sample.aspect:
        wrong.append(("size", f"the player says {wide} by {tall}; the film is {sample.size[0]} by {sample.size[1]}"))
    if first is None or second is None:
        return [*wrong, ("no picture", "no picture of the screen came")]
    colours = cinema.corners(first, box)
    if max(max(colour) for colour in colours) < 30:
        return [*wrong, ("black", "it plays, but nothing is seen: the screen is black")]
    if not sample.turned and not cinema.right_colours(colours):
        wrong.append(("colours", "red, green, blue and yellow should stand in the corners; there are "
                      + ", ".join("#%02X%02X%02X" % colour for colour in colours)))
    if not cinema.outside(first, box):
        wrong.append(("shape", f"it isn't shown in its own shape ({shape(sample):.2f} to 1): there is picture where "
                      "the black bars belong"))
    if not sample.turned and cinema.lamps(first, box) == cinema.lamps(second, box):
        wrong.append(("still", "the picture stands still while the player says it plays"))
    return wrong


def watch(bench, sample):
    """One film from its start to its end."""
    where = f"The player: {sample.name}"
    bench.did(sample.name)
    heavy = HEAVY.get(sample.name, "")
    adb("logcat", "-c")
    if not cinema.play(sample.file):
        told, why = cinema.told(), cinema.why_not()
        cinema.close(bench)
        again = cinema.play(sample.file)
        bench.measured.setdefault("not at the first try, and at the second", {})[sample.name] = again
        why["at the second try"] = "it plays" if again else "the same"
        # The engine decodes without the television's chips too, so a missing chip is no excuse
        bench.find(where, f"it {'starts only at the second try' if again else 'never starts'}: {told.get('state')} "
                   f"{told.get('error') or ''}", area="player", key="never starts|" + sample.name, emulator=heavy,
                   evidence=why)
        bench.alive(where)
        return cinema.close(bench)
    began, at = time.time(), cinema.told().get("at", 0)
    first, second, box = cinema.look(shape(sample))
    told = cinema.told()
    shown, left_out = [*(told.get("frames") or []), 0, 0, 0, 0][2:4]
    if left_out > shown:
        heavy = heavy or f"it drew {shown} pictures and left out {left_out}: too slow for this film"
    for key, words in judged(sample, told, first, second, box):
        bench.find(where, words, area="player", key=f"{key}|{sample.name}", emulator=heavy)
    passed, gone = time.time() - began, (told.get("at", 0) - at) / 1000
    if told.get("state") == "playing" and abs(passed - gone) > max(2.5, passed * 0.2):
        bench.find(where, f"in {passed:.0f} s it went on by {gone:.0f} s", area="player", emulator=heavy,
                   key="keeps no time|" + sample.name)
    bench.measured[sample.name] = {"decoder": told.get("decoder"), "video": told.get("video", {}).get("format"),
                                   "frames": told.get("frames")}
    if abs(told.get("of", 0) / 1000 - sample.seconds) > 1.5:
        bench.find(where, f"its length is told as {told.get('of', 0) / 1000:.1f} s; it is {sample.seconds} s",
                   area="player", key="length|" + sample.name)
    ended(bench, where, sample, heavy)
    bench.alive(where)
    cinema.close(bench)


def ended(bench, where, sample, heavy):
    """A film that isn't in the library ends by leaving the player."""
    until = time.time() + sample.seconds + 25
    while time.time() < until and remote.front()[1] == "PlayerActivity" and cinema.told().get("state") == "playing":
        time.sleep(1)
    if time.time() >= until:
        bench.find(where, "it never ends", area="player", key="never ends|" + sample.name, emulator=heavy)


def made(bench, samples):
    """All of them, a few at a time; what can't be made is left out, with the reason."""
    folder = bench.folder / "films"
    folder.mkdir(exist_ok=True)

    def one(sample):
        try:
            return sample, media.make(sample, folder)
        except (ValueError, OSError) as failed:
            return sample, str(failed)

    with concurrent.futures.ThreadPoolExecutor(3) as several:
        for sample, file in several.map(one, samples):
            if isinstance(file, str):
                bench.skip(sample.name, "it could not be made here: " + file[-160:])
                continue
            media.push(file)
            file.unlink()
            yield sample


def run(bench):
    for name, why in NOT_MADE.items():
        bench.skip(name, why)
    try:
        for sample in made(bench, bench.share(media.videos())):
            watch(bench, sample)
    finally:
        media.clear()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "make", lambda sample, into: write(into / sample.file))]


def write(file):
    file.write_bytes(b"film")
    return file
