#!/usr/bin/env python3
"""Sample films for the playback checks (the test expansion), made here with ffmpeg: nothing in them is anybody's.

The picture is four coloured corners round a grey middle with four lamps, one lit each second, so that a screenshot
tells whether the colours, the shape and the movement are right. Each sound track hums its own note. Subtitles say their
own number.
"""
import struct
import subprocess
from dataclasses import dataclass
from pathlib import Path

from remote import adb, shell

ON_DEVICE = "/sdcard/Movies/Samples"
#: Top left, top right, bottom left, bottom right: red, green, blue and yellow, strong enough for any decoder's
#: rounding.
CORNERS = [("red", (255, 0, 0)), ("green", (0, 255, 0)), ("blue", (0, 0, 255)), ("yellow", (255, 255, 0))]


def ffmpeg(*arguments, timeout=600):
    done = subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *map(str, arguments)], capture_output=True, text=True,
                          timeout=timeout)
    if done.returncode:
        raise ValueError(done.stderr.strip()[-400:])


def scene(wide, tall, rate, seconds, plain=False):
    """The picture as an ffmpeg source."""
    if plain:
        return f"color=c=0x101418:s={wide}x{tall}:r={rate}:d={seconds}"
    half, quarter = f"{wide // 4}", f"{tall // 4}"
    boxes = [f"drawbox=x={x}:y={y}:w={half}:h={quarter}:color={name}:t=fill" for (name, _), (x, y) in zip(
        [("red", 0), ("0x00FF00", 0), ("blue", 0), ("yellow", 0)],
        [(0, 0), (f"iw-{half}", 0), (0, f"ih-{quarter}"), (f"iw-{half}", f"ih-{quarter}")])]
    lamp = wide // 16
    # Four lamps in a row across the middle, one lit each second: movement, and which second it is
    boxes += [f"drawbox=x={wide // 2 + (number - 2) * lamp * 2}:y=ih/2-{lamp // 2}:w={lamp}"
              f":h={lamp}:color=white:t=fill:"
              f"enable='eq(mod(floor(t),4),{number})'" for number in range(4)]
    return f"color=c=0x606060:s={wide}x{tall}:r={rate}:d={seconds}," + ",".join(boxes)


@dataclass(frozen=True)
class Sample:
    """One film: how it is packed and coded, and what must be seen of it."""
    name: str
    coder: tuple
    kind: str = "mkv"
    size: tuple = (1280, 720)
    rate: str = "24"
    filters: str = ""
    sound: tuple = ("-c:a", "aac", "-ac", "2")
    #: The shape it must be shown in, when that isn't its size.
    aspect: float = 0.0
    seconds: int = 20
    #: Filmed on its side, with a note in the file to turn it back.
    turned: bool = False

    @property
    def file(self):
        return f"{self.name}.{self.kind}"


H264 = ("-c:v", "libx264", "-preset", "superfast", "-pix_fmt", "yuv420p")
H265 = ("-c:v", "libx265", "-preset", "ultrafast", "-x265-params", "log-level=error")


def videos():
    listed = [
        Sample("H264", H264), Sample("H264 in MP4", H264, "mp4"), Sample("H264 in TS", H264, "ts"),
        Sample("H264 in AVI", (*H264, "-bf", "0"), "avi", sound=("-c:a", "libmp3lame")),
        Sample("H264 10 bit", (*H264[:-1], "yuv420p10le")),
        Sample("HEVC 8 bit", (*H265, "-pix_fmt", "yuv420p")),
        Sample("HEVC 8 bit in MP4", (*H265, "-pix_fmt", "yuv420p", "-tag:v", "hvc1"), "mp4"),
        Sample("HEVC 10 bit", (*H265, "-pix_fmt", "yuv420p10le")),
        Sample("HEVC HDR", (*H265[:-1], "log-level=error:hdr-opt=1:repeat-headers=1:colorprim=bt2020:"
                            "transfer=smpte2084:colormatrix=bt2020nc", "-pix_fmt", "yuv420p10le")),
        Sample("AV1", ("-c:v", "libsvtav1", "-preset", "12", "-pix_fmt", "yuv420p")),
        Sample("AV1 in MP4", ("-c:v", "libsvtav1", "-preset", "12", "-pix_fmt", "yuv420p"), "mp4"),
        Sample("VP9", ("-c:v", "libvpx-vp9", "-deadline", "realtime", "-cpu-used", "8")),
        Sample("VP9 in WebM", ("-c:v", "libvpx-vp9", "-deadline", "realtime", "-cpu-used", "8"), "webm",
               sound=("-c:a", "libopus")),
        Sample("VP8 in WebM", ("-c:v", "libvpx", "-deadline", "realtime", "-cpu-used", "8"), "webm",
               sound=("-c:a", "libvorbis")),
        Sample("MPEG-2 in TS", ("-c:v", "mpeg2video", "-q:v", "3"), "ts", (720, 576), "25", sound=("-c:a", "mp2")),
        Sample("MPEG-2", ("-c:v", "mpeg2video", "-q:v", "3"), size=(720, 576), rate="25", sound=("-c:a", "ac3")),
        Sample("MPEG-4 in AVI", ("-c:v", "mpeg4", "-q:v", "3", "-tag:v", "XVID"), "avi", (640, 480), "25",
               sound=("-c:a", "libmp3lame")),
        Sample("MPEG-4 in MP4", ("-c:v", "mpeg4", "-q:v", "3"), "mp4", (640, 480), "25"),
        Sample("WMV", ("-c:v", "wmv2", "-b:v", "3M"), "wmv", (640, 480), "25", sound=("-c:a", "wmav2")),
        Sample("Theora", ("-c:v", "libtheora", "-q:v", "7"), "ogv", (640, 480), "25", sound=("-c:a", "libvorbis"))]
    listed += [Sample(f"{name} frames a second", H264, rate=rate) for name, rate in (
        ("23.976", "24000/1001"), ("25", "25"), ("29.97", "30000/1001"), ("30", "30"), ("50", "50"),
        ("59.94", "60000/1001"), ("60", "60"), ("12", "12"))]
    listed += [
        Sample("Interlaced H264", (*H264, "-flags", "+ildct+ilme", "-x264opts", "tff=1"), size=(1920, 1080), rate="25",
               filters="fps=50,interlace"),
        Sample("Interlaced MPEG-2", ("-c:v", "mpeg2video", "-q:v", "3", "-flags", "+ildct+ilme"), "ts", (720, 576),
               "25", "fps=50,interlace"),
        Sample("Variable frame rate", (*H264, "-fps_mode", "vfr"), filters="select='not(mod(n,3))+lt(mod(t,4),2)'",
               rate="30"),
        Sample("Very wide", H264, size=(1920, 512)), Sample("Upright", H264, size=(608, 1080)),
        Sample("Square", H264, size=(720, 720)), Sample("Tiny", H264, size=(176, 144)),
        Sample("Odd size", H264, size=(854, 358)), Sample("4K", H264, size=(3840, 2160), seconds=8),
        Sample("Anamorphic 16 by 9", ("-c:v", "mpeg2video", "-q:v", "3"), size=(720, 576), rate="25",
               filters="setsar=64/45", aspect=16 / 9),
        Sample("Anamorphic wide", H264, size=(1440, 800), filters="setsar=4/3", aspect=2.4),
        Sample("Turned on its side", H264, "mp4", aspect=9 / 16, turned=True)]
    return listed


SOUNDS = {"AAC": ("-c:a", "aac"), "AC3": ("-c:a", "ac3"), "E-AC3": ("-c:a", "eac3"),
          "DTS": ("-c:a", "dca", "-strict", "-2"), "TrueHD": ("-c:a", "truehd", "-strict", "-2"),
          "FLAC": ("-c:a", "flac"), "Opus": ("-c:a", "libopus"), "MP3": ("-c:a", "libmp3lame"),
          "Vorbis": ("-c:a", "libvorbis"), "PCM": ("-c:a", "pcm_s24le"), "ALAC": ("-c:a", "alac")}


def make(sample, folder):
    """The film of a sample; ValueError with ffmpeg's own words when it can't be made here."""
    file = Path(folder) / sample.file
    picture = scene(*sample.size, sample.rate, sample.seconds)
    if sample.filters:
        picture += "," + sample.filters
    ffmpeg("-f", "lavfi", "-i", picture, "-f", "lavfi", "-i", f"sine=f=330:r=48000:d={sample.seconds}", "-map", "0:v",
           "-map", "1:a", *sample.coder, "-g", "48", *sample.sound, file)
    if sample.turned:
        upright = file.rename(file.with_name("upright." + sample.kind))
        ffmpeg("-display_rotation", 90, "-i", upright, "-c", "copy", file)
        upright.unlink()
    return file


def many_sounds(folder, name, coders, seconds=40, layout="5.1"):
    """A film with a track for each way of coding sound, each with a note of its own."""
    file = Path(folder) / name
    inputs, codes = [], []
    for number, (called, coder) in enumerate(coders.items()):
        inputs += ["-f", "lavfi", "-i", f"sine=f={220 + 60 * number}:r=48000:d={seconds}"]
        channels = "2" if called == "MP3" or layout == "stereo" else "6"
        codes += [f"-c:a:{number}", *coder[1:2], f"-ac:a:{number}", channels]
        codes += [f"-metadata:s:a:{number}", "title=" + called, f"-metadata:s:a:{number}",
                  "language=" + ("eng", "fre", "ger", "spa", "ita", "jpn")[number % 6]]
    maps = [part for number in range(len(coders)) for part in ("-map", f"{number + 1}:a")]
    ffmpeg("-f", "lavfi", "-i", scene(1280, 720, 24, seconds), *inputs, "-map", "0:v", *maps, *H264, "-g", "48",
           *codes, "-strict", "-2", file)
    return file


def quiet_film(folder, name, seconds=60, tracks=(), chapters=0, size=(1920, 1080)):
    """A plain dark film, for subtitles to be seen on: `tracks` are (file, coder, language, other marks)."""
    file = Path(folder) / name
    inputs, maps, codes = [], [], []
    for number, (track, coder, language, marks) in enumerate(tracks):
        # Blu-ray's pictures don't say how long they stay; this has ffmpeg work it out, for DVD's, which must
        inputs += (["-fix_sub_duration"] if coder == "dvdsub" else []) + ["-i", track]
        maps += ["-map", f"{number + 2}:s"]
        codes += [f"-c:s:{number}", coder, f"-metadata:s:s:{number}", "language=" + language, *[
            part.replace("#", str(number)) for part in marks]]
    if chapters:
        marks = Path(folder) / (name + ".chapters")
        marks.write_text(";FFMETADATA1\n" + "".join(
            f"[CHAPTER]\nTIMEBASE=1/1\nSTART={at * seconds // chapters}\nEND={(at + 1) * seconds // chapters}\n"
            f"title=Part {at + 1}\n" for at in range(chapters)))
        inputs += ["-i", marks]
        codes += ["-map_metadata", str(len(tracks) + 2)]
    ffmpeg("-f", "lavfi", "-i", scene(*size, 24, seconds, plain=True), "-f", "lavfi", "-i",
           f"sine=f=330:r=48000:d={seconds}", *inputs, "-map", "0:v", "-map", "1:a", *maps, *H264, "-g", "48", "-c:a",
           "aac", *codes, file)
    return file


# ---- subtitles ----

def srt(cues):
    """[(from second, to second, words)] as a .srt's text."""
    return "\n".join(f"{n}\n{clock(start)} --> {clock(end)}\n{words}\n" for n,
                     (start, end, words) in enumerate(cues, 1))


def clock(seconds, mark=","):
    whole = int(seconds)
    return f"{whole // 3600:02d}:{whole // 60 % 60:02d}:{whole % 60:02d}{mark}{round(seconds % 1 * 1000):03d}"


def ass(cues, wide=1920, tall=1080):
    """The same in ASS: `words` may carry its own marks, such as {\\an8} for the top of the picture."""
    lines = "\n".join(f"Dialogue: 0,{clock(start, '.')[1:-1]},{clock(end, '.')[1:-1]},Plain,,0,0,0,,{words}"
                      for start, end, words in cues)
    return (f"[Script Info]\nScriptType: v4.00+\nPlayResX: {wide}\nPlayResY: {tall}\n\n[V4+ Styles]\nFormat: Name, "
            "Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, "
            "StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, "
            "MarginV, Encoding\nStyle: Plain,sans-serif,64,&H00FFFFFF,&H00FFFFFF,&H00000000,&H00000000,0,0,0,0,100,100,"
            "0,0,1,3,0,2,60,60,60,1\n\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, "
            "Effect, Text\n" + lines + "\n")


def pgs(cues, wide=1920, tall=1080, edge=0):
    """Blu-ray's picture subtitles, which ffmpeg reads but can't write: a white box for each cue, as (from, to, box),
    with a black edge of so many pixels inside it, as letters have."""
    # ffmpeg counts from the file's first word: without an empty one at nought every cue would come that much too soon
    out = bytearray(segment(0, 0x16, struct.pack(">HHBHBBBB", wide, tall, 0x10, 0, 0x80, 0, 0, 0)) + segment(0, 0x80, b""))
    for number, (start, end, (left, top, across, down)) in enumerate(cues):
        window = struct.pack(">BBHHHH", 1, 0, left, top, across, down)
        shown = struct.pack(">HHBHBBBB", wide, tall, 0x10, number * 2, 0x80, 0, 0, 1) + struct.pack(
            ">HBBHH", 0, 0, 0, left, top)
        # Colour 1 is white and solid, 2 is black and solid; colour 0 can be seen through
        colours = bytes([0, 0, 0, 16, 128, 128, 0, 1, 235, 128, 128, 255, 2, 16, 128, 128, 255])
        line = run_of(edge, 2) + run_of(across - 2 * edge, 1) + run_of(edge, 2) + b"\0\0"
        outer = (run_of(across, 2) + b"\0\0") * edge
        picture = struct.pack(">HH", across, down) + outer + line * (down - 2 * edge) + outer
        thing = struct.pack(">HBB", 0, 0, 0xC0) + struct.pack(">I", len(picture))[1:] + picture
        for kind, body in ((0x16, shown), (0x17, window), (0x14, colours), (0x15, thing), (0x80, b"")):
            out += segment(start, kind, body)
        gone = struct.pack(">HHBHBBBB", wide, tall, 0x10, number * 2 + 1, 0, 0, 0, 0)
        for kind, body in ((0x16, gone), (0x17, window), (0x80, b"")):
            out += segment(end, kind, body)
    return bytes(out)


def run_of(many, colour):
    """So many pixels of one colour, as Blu-ray's pictures pack them."""
    if not many:
        return b""
    return bytes([0, 0x80 | many, colour] if many < 64 else [0, 0xC0 | (many >> 8), many & 0xFF, colour])


def segment(at, kind, body):
    return b"PG" + struct.pack(">IIBH", int(at * 90000), 0, kind, len(body)) + body


# ---- on the television ----

def push(*files, to=ON_DEVICE):
    shell(f"mkdir -p '{to}'")
    for file in files:
        adb("push", str(file), f"{to}/{Path(file).name}", timeout=600)
    return to


def clear(folder=ON_DEVICE):
    """Only ever the samples this file put there itself."""
    if folder.startswith(ON_DEVICE):
        shell(f"rm -rf '{folder}'")
