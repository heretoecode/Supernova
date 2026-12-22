#!/usr/bin/env python3
"""The walk's pictures, small, in the job's log (0.160.3): the artifact holds them full size, the log needs no download.

    python3 tools/health/pictures.py health            prints them (on GitHub)
    python3 tools/health/pictures.py --read log folder  puts them back into files (anywhere)
"""
import base64
import re
import subprocess
import sys
from pathlib import Path

LINE = 3000
MARK = re.compile(r"PICTURE (\S+) (\d+)/(\d+) (\S+)")


def show(folder):
    for picture in sorted((folder / "pictures").glob("*.png")):
        small = subprocess.run(
            ["ffmpeg", "-v", "error", "-i", str(picture), "-vf", "scale=768:-1", "-q:v", "9", "-f", "mjpeg", "-"],
            check=True, stdout=subprocess.PIPE).stdout
        words = base64.b64encode(small).decode()
        parts = [words[at:at + LINE] for at in range(0, len(words), LINE)]
        for number, part in enumerate(parts, 1):
            print(f"PICTURE {picture.stem} {number}/{len(parts)} {part}")


def read(log, folder):
    folder.mkdir(parents=True, exist_ok=True)
    pieces = {}
    for match in MARK.finditer(log.read_text(errors="replace")):
        pieces.setdefault(match.group(1), {})[int(match.group(2))] = match.group(4)
    for name, parts in pieces.items():
        whole = "".join(parts[number] for number in sorted(parts))
        (folder / f"{name}.jpg").write_bytes(base64.b64decode(whole))
    return sorted(pieces)


if __name__ == "__main__":
    if sys.argv[1] == "--read":
        print("\n".join(read(Path(sys.argv[2]), Path(sys.argv[3]))))
    else:
        show(Path(sys.argv[1]))
