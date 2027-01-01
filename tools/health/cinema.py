#!/usr/bin/env python3
"""Playing a sample and looking at what comes of it (the test expansion): what the player says, and what is seen."""
import io
import re
import time

import media
import remote
from remote import adb, ask, press, shell

PLAYER = remote.APP + "/com.archos.mediacenter.video.player.PlayerActivity"
KINDS = {"mkv": "video/x-matroska", "mp4": "video/mp4", "avi": "video/x-msvideo", "ts": "video/mp2t",
         "webm": "video/webm", "wmv": "video/x-ms-wmv", "ogv": "video/ogg"}
#: The controls and the title go by themselves after this long.
CONTROLS = 9


#: What the player said, step by step, of the film opened last.
FIRST_STEPS = []


def told():
    """What the player knows of its film; {} when there is no answer."""
    return ask("player")


def choose(what, value):
    return ask("choose", what=what, value=value).get("done", False)


def play(name, folder=media.ON_DEVICE, wait=25):
    """Opens a file as a file manager would. True once it plays."""
    kind = KINDS.get(name.rpartition(".")[2].lower(), "video/*")
    path = f"{folder}/{name}".replace(" ", "%20").replace("#", "%23")
    shell(f"am start -a android.intent.action.VIEW -d 'file://{path}' -t {kind} -n {PLAYER}")
    remote.trail.append("[play " + name + "]")
    return started(wait)


def player_log(most=60):
    """What the app's player and Android's decoders said last, for a film that doesn't start."""
    lines = shell("logcat -d -v time -t 4000", timeout=60).splitlines()
    return [line[:200] for line in lines
            if re.search(r"avos|MediaCodec|CCodec|ACodec|sfdec|AudioTrack|Player", line, re.I)
            and not re.search(r"CompositionEngine|HealthProbe|Broadcast completed", line)][-most:]


def stacks(told, most=12):
    """The threads of the app that wait in its own code or are its main one, from debuggerd -b. Pure, for its test."""
    kept = []
    for thread in re.split(r"\n\s*\n", told):
        lines = thread.strip().splitlines()
        if lines and lines[0].startswith('"') and ("sysTid=" in lines[0]) and (
                not kept or re.search(r"avos|avcodec|PlayerActivity|player\.Player|HealthProbe", thread)):
            kept.append([line.strip()[:150] for line in lines[:14]])
    return kept[:most]


def why_not():
    """All there is to know of a film that doesn't start, right after it didn't."""
    threads = shell(f"debuggerd -b {(remote.alive() or ['0'])[0]}", timeout=90)
    return {"the player said": FIRST_STEPS[-4:], "log": player_log(), "where its threads wait": stacks(threads)}


def started(wait=25):
    until = time.time() + wait
    FIRST_STEPS.clear()
    while time.time() < until:
        now = told()
        FIRST_STEPS.append({name: now.get(name) for name in ("state", "at", "of", "wide", "decoder", "error")})
        if now.get("state") == "playing" and now.get("at", 0) > 0:
            return True
        if now.get("error"):
            return False
        time.sleep(0.7)
    return False


def close(bench):
    """Out of the player, whatever stands over it."""
    if remote.front()[1] == "PlayerActivity":
        bench.out_of_player()


def seen():
    """The screen as a picture, or None."""
    from PIL import Image
    try:
        return Image.open(io.BytesIO(adb("exec-out", "screencap -p", raw=True, timeout=60))).convert("RGB")
    except OSError:
        return None


def frame(aspect, across=1920, down=1080):
    """Where a film of this shape stands on the screen: left, top, right, bottom. Pure."""
    if aspect >= across / down:
        tall = across / aspect
        return 0, (down - tall) / 2, across, (down + tall) / 2
    wide = down * aspect
    return (across - wide) / 2, 0, (across + wide) / 2, down


def corners(picture, box):
    """The colour in each of the four corners of the film. Pure on a picture."""
    left, top, right, bottom = box
    wide, tall = right - left, bottom - top
    spots = [(left + wide * x, top + tall * y) for x, y in ((0.1, 0.1), (0.9, 0.1), (0.1, 0.9), (0.9, 0.9))]
    return [picture.getpixel((min(picture.width - 1, int(x)), min(picture.height - 1, int(y))))[:3] for x, y in spots]


def right_colours(found):
    """Whether red, green, blue and yellow stand where they should: only which channel leads, for HDR shows paler."""
    red, green, blue, yellow = found
    return (red[0] > red[1] + 40 and red[0] > red[2] + 40 and green[1] > green[0] + 40 and green[1] > green[2] + 40
            and blue[2] > blue[0] + 40 and blue[2] > blue[1] + 40
            and min(yellow[:2]) > yellow[2] + 40 and abs(yellow[0] - yellow[1]) < 90)


def outside(picture, box):
    """Whether the bars beside or above the film are black: the film isn't stretched into them."""
    left, top, right, bottom = box
    spots = []
    if top > 30:
        spots += [(960, top / 2), (300, top / 2), (960, bottom + (1080 - bottom) / 2)]
    if left > 30:
        spots += [(left / 2, 540), (right + (1920 - right) / 2, 540)]
    return all(max(picture.getpixel((int(x), int(y)))[:3]) < 40 for x, y in spots)


def lamps(picture, box):
    """Which of the four lamps in the middle is lit, or None."""
    left, top, right, bottom = box
    wide = right - left
    lit = [number for number in range(4) if min(picture.getpixel((
        int(left + wide * (0.5 + (number - 2) / 8 + 1 / 32)), int((top + bottom) / 2)))[:3]) > 190]
    return lit[0] if len(lit) == 1 else None


def lines_of_words(picture, top=0, bottom=1080, least=200):
    """How many lines of bright letters stand in a part of a dark picture, and where: [(top, bottom, left, right)]."""
    from PIL import ImageOps
    grey = ImageOps.grayscale(picture.crop((0, top, picture.width, bottom))).point(lambda v: 255 if v > least else 0)
    data = grey.resize((192, grey.height)).tobytes()
    rows = [any(data[at:at + 192]) for at in range(0, len(data), 192)]
    found, began = [], None
    for y, bright in enumerate([*rows, False, False, False, False]):
        if bright and began is None:
            began = y
        elif began is not None and not any(rows[y:y + 4]):
            if y - began > 6:
                box = grey.crop((0, began, grey.width, y)).getbbox()
                if box:
                    found.append((top + began, top + y, box[0], box[2]))
            began = None
    return found


def look(sample_aspect, wait=CONTROLS):
    """Two looks at a playing film, a good second apart, when the controls have gone."""
    time.sleep(wait)
    box = frame(sample_aspect)
    first, second = seen(), None
    for _ in range(4):
        time.sleep(0.6)
        second = seen()
        if first is None or second is None or lamps(first, box) != lamps(second, box):
            break
    return first, second, box


def pause():
    press("play", pause=1.5)
