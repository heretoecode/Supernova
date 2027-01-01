#!/usr/bin/env python3
"""A made-up library for the emulator (0.160.3): films and shows with info files, posters and 4K backdrops.

Every title, person and picture is invented here; nothing is looked up. One short clip is made and copied for all.
"""
import argparse
import random
import shutil
import subprocess
from pathlib import Path
from xml.sax.saxutils import escape

from PIL import Image, ImageDraw, ImageFilter

FIRST = ["Paper", "Copper", "Silent", "Borrowed", "Winter", "Crooked", "Seventh", "Velvet", "Hollow", "Amber", "Tidal",
         "Clockwork"]
SECOND = ["Lighthouse", "Orchard", "Ferry", "Almanac", "Harbour", "Telescope", "Bakery", "Observatory", "Allotment",
          "Railway"]
PEOPLE = ["Ada Pellworth", "Tomas Quill", "Imogen Farrow", "Bram Oakhurst", "Nell Harcastle", "Otis Wren"]
GENRES = ["Drama", "Comedy", "Mystery", "Adventure", "Science Fiction", "Documentary"]
LONG = "The Extraordinarily Long and Rather Winding Voyage of the Little Copper Kettle That Nobody Asked About"


def clip(path, seconds):
    """Test bars with a stereo and a surround track, English and French subtitles and three chapters."""
    folder = path.parent
    lines = "\n".join(f"{n + 1}\n00:00:{n * 4:02d},000 --> 00:00:{n * 4 + 3:02d},000\nLine {n + 1} of the test clip\n"
                      for n in range(seconds // 4))
    (folder / "clip.srt").write_text(lines)
    marks = ";FFMETADATA1\n" + "".join(
        f"[CHAPTER]\nTIMEBASE=1/1\nSTART={n * seconds // 3}\nEND={(n + 1) * seconds // 3}\ntitle=Part {n + 1}\n"
        for n in range(3))
    (folder / "clip.txt").write_text(marks)
    subprocess.run([
        "ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", f"testsrc=s=640x360:r=24:d={seconds},scale=1920:1080",
        "-f", "lavfi", "-i", f"sine=f=330:d={seconds}", "-i", folder / "clip.srt", "-i", folder / "clip.txt",
        "-map", "0:v", "-map", "1:a", "-map", "1:a", "-map", "2:s", "-map", "2:s", "-map_metadata", "3",
        "-c:v", "libx264", "-preset", "veryfast", "-crf", "36", "-pix_fmt", "yuv420p", "-g", "48",
        "-c:a:0", "aac", "-ac:a:0", "2", "-c:a:1", "ac3", "-ac:a:1", "6", "-c:s", "srt",
        "-metadata:s:a:0", "language=eng", "-metadata:s:a:1", "language=fre",
        "-metadata:s:s:0", "language=eng", "-metadata:s:s:1", "language=fre", path], check=True)


def picture(path, size, words, seed):
    """A painted card with its title; big and detailed enough to weigh what a real one does."""
    chance = random.Random(seed)
    width, height = size
    small = Image.new("RGB", (width // 24, height // 24))
    small.putdata([tuple(chance.randrange(20, 220) for _ in range(3)) for _ in range(small.width * small.height)])
    image = small.resize(size, Image.BICUBIC).filter(ImageFilter.GaussianBlur(6))
    draw = ImageDraw.Draw(image)
    draw.text((width // 12, height * 3 // 4), words[:40], fill="white", font_size=max(24, width // 18))
    image.save(path, quality=88)


def info(root, fields, people=True):
    lines = [f"<{root}>"]
    lines += [f"  <{name}>{escape(str(value))}</{name}>" for name, value in fields]
    if people:
        lines += [f"  <actor><name>{person}</name><role>Part {n + 1}</role></actor>" for n, person in enumerate(PEOPLE)]
    return "\n".join(["<?xml version=\"1.0\" encoding=\"UTF-8\"?>", *lines, f"</{root}>"]) + "\n"


def film(folder, source, title, year, number):
    home = folder / f"{title} ({year})"
    home.mkdir(parents=True)
    name = f"{title} ({year})"
    shutil.copyfile(source, home / (name + ".mkv"))
    picture(home / (name + "-poster.jpg"), (1000, 1500), title, number)
    picture(home / (name + "-fanart.jpg"), (3840, 2160), title, number + 500)
    (home / (name + ".nfo")).write_text(info("movie", [
        ("title", title), ("year", year), ("rating", 5 + number % 5), ("plot", f"The made-up story of {title}. " * 6),
        ("runtime", 95 + number), ("genre", GENRES[number % len(GENRES)]), ("director", PEOPLE[number % 6]),
        ("studio", "Lantern Pictures"), ("id", 90000000 + number), ("tmdbid", 90000000 + number)]))


def show(folder, source, title, year, number, seasons, episodes):
    home = folder / title
    home.mkdir(parents=True)
    picture(home / "poster.jpg", (1000, 1500), title, number + 900)
    picture(home / "fanart.jpg", (3840, 2160), title, number + 950)
    (home / "tvshow.nfo").write_text(info("tvshow", [
        ("title", title), ("year", year), ("premiered", f"{year}-03-01"), ("rating", 7), ("studio", "Channel Nought"),
        ("plot", f"The made-up series {title}. " * 5), ("genre", GENRES[number % len(GENRES)]),
        ("id", 91000000 + number), ("tmdbid", 91000000 + number)]))
    for season in range(1, seasons + 1):
        place = home / f"Season {season:02d}"
        place.mkdir()
        for episode in range(1, episodes + 1):
            name = f"{title} S{season:02d}E{episode:02d}"
            shutil.copyfile(source, place / (name + ".mkv"))
            (place / (name + ".nfo")).write_text(info("episodedetails", [
                ("title", f"Episode the {season}.{episode}"), ("showtitle", title), ("season", season),
                ("episode", episode), ("aired", f"{year + season}-04-{episode:02d}"), ("rating", 7),
                ("plot", "What happens next is made up. " * 4)], people=False))


def films(count=40):
    """The names of its films. Not every pair of words is among them: The Winter Harbour, for one, is not."""
    return [f"The {first} {second}" for second in SECOND for first in FIRST][:count - 1] + [LONG]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--to", type=Path, required=True)
    parser.add_argument("--films", type=int, default=40)
    parser.add_argument("--seconds", type=int, default=90)
    arguments = parser.parse_args()
    root = arguments.to
    root.mkdir(parents=True)
    source = root / "clip.mkv"
    clip(source, arguments.seconds)
    for number, title in enumerate(films(arguments.films)):
        film(root / "Films", source, title, 1985 + number % 40, number)
    show(root / "Series", source, "The Night Ferry Club", 2016, 1, 3, 6)
    show(root / "Series", source, "Allotment Detectives", 2020, 2, 2, 8)
    show(root / "Series", source, "Kettle and Quill", 2023, 3, 1, 4)
    unknown = root / "Films" / "zz_unmatched"
    unknown.mkdir()
    shutil.copyfile(source, unknown / "qx7 holiday tape 03.mkv")
    (root / "Films" / "An Empty Folder").mkdir()
    for leftover in ("clip.srt", "clip.txt", "clip.mkv"):
        (root / leftover).unlink()


if __name__ == "__main__":
    main()
