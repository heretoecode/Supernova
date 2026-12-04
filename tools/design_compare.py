"""P45 (owner approved, 30 Nov): renders of the real pages compared with the approved mock-ups.

Reads docs/0.158/DESIGN_PAIRS.json: a list of {"render": "<name>", "mockup": "<path>", "what": "..."}. For each pair
whose render exists (in build/reports/preview-ui/, a folder given with --renders, or docs/0.158/proof/renders/), both
pictures are shrunk to the same small greyscale size and compared:

- layout: the share of the pictures' edges (outlines, text blocks, panels) with no edge near them in the other;
- tone: the average brightness difference.

A pair over either limit is listed as "not like the design" until fixed or explained (an "explained" note in the pairs
file keeps it listed but marked). The report (docs/0.158/DESIGN_COMPARISON.md and side-by-side pictures in
docs/0.158/proof/compare/) shows each pair. The mock-ups' own caption strip (the bottom 8 %) and their thin frame are
left out of the comparison.
"""
import argparse
import json
import pathlib
import sys

from PIL import Image, ImageChops, ImageFilter, ImageOps, ImageStat

ROOT = pathlib.Path(__file__).resolve().parent.parent
PAIRS = ROOT / "docs" / "0.158" / "DESIGN_PAIRS.json"
REPORT = ROOT / "docs" / "0.158" / "DESIGN_COMPARISON.md"
SIDE_BY_SIDE = ROOT / "docs" / "0.158" / "proof" / "compare"
RENDER_DIRS = [ROOT / "build" / "reports" / "preview-ui", ROOT / "docs" / "0.158" / "proof" / "renders"]
SIZE = (192, 108)
LAYOUT_LIMIT = 0.35
TONE_LIMIT = 0.18


def prepare(image, mockup):
    """Greyscale at the comparison size; a mock-up loses its frame and caption strip first."""
    image = image.convert("RGB")
    width, height = image.size
    # Both lose the bottom 8 % (the mock-ups' caption strip) so they keep the same shape; a mock-up also its frame.
    frame = max(1, round(width / 960)) if mockup else 0
    image = image.crop((frame, frame, width - frame, round(height * 0.92)))
    return ImageOps.grayscale(image).resize(SIZE, Image.LANCZOS)


def edges(image):
    return image.filter(ImageFilter.FIND_EDGES).point(lambda v: 255 if v > 40 else 0)


def scores(render, mockup):
    """(layout, tone): 0 for identical pictures, 1 for nothing alike."""
    a = prepare(render, False)
    b = prepare(mockup, True)
    tone = ImageStat.Stat(ImageChops.difference(a, b)).mean[0] / 255
    # The share of each picture's edges with no edge near them in the other (5 px at this size, about 50 px at 1080p).
    ea = edges(a)
    eb = edges(b)
    near_a = ea.filter(ImageFilter.MaxFilter(5))
    near_b = eb.filter(ImageFilter.MaxFilter(5))
    layout = (unmatched(ea, near_b) + unmatched(eb, near_a)) / 2
    return layout, tone


def unmatched(own, near_other):
    total = ImageStat.Stat(own).mean[0]
    if total == 0:
        return 0.0
    return ImageStat.Stat(ImageChops.subtract(own, near_other)).mean[0] / total


def verdict(layout, tone):
    return "like the design" if layout <= LAYOUT_LIMIT and tone <= TONE_LIMIT else "not like the design"


def side_by_side(render, mockup, out):
    height = 360
    left = render.convert("RGB")
    right = mockup.convert("RGB")
    left = left.resize((round(left.width * height / left.height), height))
    right = right.resize((round(right.width * height / right.height), height))
    canvas = Image.new("RGB", (left.width + right.width + 12, height), (128, 128, 128))
    canvas.paste(left, (0, 0))
    canvas.paste(right, (left.width + 12, 0))
    out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out)


def find_render(name, folders):
    for folder in folders:
        candidate = folder / (name + ".png")
        if candidate.is_file():
            return candidate
    return None


def main(argv):
    parser = argparse.ArgumentParser()
    parser.add_argument("--renders", action="append", default=[])
    args = parser.parse_args(argv)
    folders = [pathlib.Path(folder) for folder in args.renders] + RENDER_DIRS
    pairs = json.loads(PAIRS.read_text(encoding="utf-8"))
    lines = ["# Renders compared with the approved designs (P45)", "",
             "Each real page beside its approved mock-up (left: the app; right: the design). Layout and tone are 0 for",
             "identical pictures. Over %.2f layout or %.2f tone the pair is \"not like the design\" until fixed or"
             % (LAYOUT_LIMIT, TONE_LIMIT), "explained.", "",
             "The renders use the tests' made-up data (no artwork, plain names), so tone and some layout differ from",
             "the mock-ups for that reason alone; the side-by-side pictures are what to look at. Differences found",
             "by eye are listed under the table.", "",
             "| What | Render | Mock-up | Layout | Tone | Verdict |", "| --- | --- | --- | --- | --- | --- |"]
    unlike = 0
    for pair in pairs:
        render_path = find_render(pair["render"], folders)
        mockup_path = ROOT / pair["mockup"]
        if render_path is None or not mockup_path.is_file():
            missing = "no render" if render_path is None else "no mock-up"
            lines.append("| %s | `%s` | `%s` | — | — | %s |" % (pair["what"], pair["render"], pair["mockup"], missing))
            continue
        render = Image.open(render_path)
        mockup = Image.open(mockup_path)
        layout, tone = scores(render, mockup)
        result = verdict(layout, tone)
        if result != "like the design":
            unlike += 1
            if pair.get("explained"):
                result += " (explained: %s)" % pair["explained"]
        side_by_side(render, mockup, SIDE_BY_SIDE / (pair["render"] + ".png"))
        lines.append("| %s | `%s` | `%s` | %.2f | %.2f | %s |"
                     % (pair["what"], pair["render"], pair["mockup"], layout, tone, result))
    lines += ["", "Side-by-side pictures: `docs/0.158/proof/compare/<render>.png`.", ""]
    notes = [pair for pair in pairs if pair.get("seen")]
    if notes:
        lines += ["## Differences seen side by side", ""]
        lines += ["- **%s:** %s" % (pair["what"], pair["seen"]) for pair in notes]
        lines.append("")
    REPORT.write_text("\n".join(lines), encoding="utf-8")
    print("%d pairs, %d not like the design" % (len(pairs), unlike))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
