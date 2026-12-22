#!/usr/bin/env python3
"""Every page still looks as approved (0.160.5 item 1).

The app's tests draw its real pages; this compares each with the picture kept in src/test/pictures/, page by page.
A picture that changed beyond a small tolerance, or was no longer drawn, fails the build.

    python3 tools/page_pictures.py                                  compares (conformance, after the tests)
    python3 tools/page_pictures.py --approve NAME... --why "R123 …"  the change is meant: keeps the new picture
    python3 tools/page_pictures.py --add PAGE NAME "State" --why "…"  one more state of a page

src/test/pictures/pictures.json lists them: the page sheet, the state, the picture's name and SHA-256, when and why it
was last approved, and any part left out of the comparison (a date, a version) with the reason. A picture swapped
without --approve no longer has the listed SHA-256, and `tools/test_page_pictures.py` fails.
"""
import argparse
import datetime
import hashlib
import json
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
APPROVED = ROOT / "src" / "test" / "pictures"
RENDERS = ROOT / "build" / "reports"
REPORT = ROOT / "build" / "page-pictures"
# A pixel differs when one of its colours is more than this many steps (of 255) away: a build machine's own rounding
# is one or two.
LEVEL = 16
# As many differing pixels as a few edges of one letter; a word that changed, or a line that moved, is thousands.
PIXELS = 200


def listed(folder=APPROVED):
    return json.loads((folder / "pictures.json").read_text())


def every(listing):
    for page, states in listing["pages"].items():
        for state in states:
            yield page, state


def kept(folder, page, name):
    return folder / page / (name + ".webp")


def sha256(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def drawn(folder):
    return {path.stem: path for path in sorted(folder.rglob("*.png")) if REPORT not in path.parents}


def differing(before, after, left_out=()):
    """(pixels that differ, their box, a picture of where): None for the count when the sizes differ."""
    if before.size != after.size:
        return None, None, None
    apart = ImageChops.difference(before.convert("RGBA"), after.convert("RGBA"))
    most = Image.new("L", before.size)
    for band in apart.split():
        most = ImageChops.lighter(most, band)
    where = most.point(lambda step: 255 if step > LEVEL else 0)
    for part in left_out:
        x, y, width, height = part["box"]
        ImageDraw.Draw(where).rectangle((x, y, x + width - 1, y + height - 1), fill=0)
    return where.histogram()[255], where.getbbox(), where


def compare(folder, renders, report):
    """One line for each picture that isn't as approved."""
    found = drawn(renders)
    wrong = []
    for page, state in every(listed(folder)):
        name = state["picture"]
        title = f"{page} › {state['state']} ({name})"
        if name not in found:
            wrong.append(f"{title}: the tests no longer draw it")
            continue
        before = Image.open(kept(folder, page, name))
        after = Image.open(found[name])
        pixels, box, where = differing(before, after, state.get("left_out", ()))
        if pixels is None:
            wrong.append(f"{title}: was {before.width} × {before.height}, now {after.width} × {after.height}")
        elif pixels > PIXELS:
            wrong.append(f"{title}: {pixels:,} pixels differ, between {box[:2]} and {box[2:]}")
        else:
            continue
        report.mkdir(parents=True, exist_ok=True)
        before.convert("RGB").save(report / f"{name}-1-approved.png")
        after.convert("RGB").save(report / f"{name}-2-now.png")
        if where:
            where.save(report / f"{name}-3-where.png")
    return wrong


def store(folder, page, state, picture, why):
    target = kept(folder, page, state["picture"])
    target.parent.mkdir(parents=True, exist_ok=True)
    Image.open(picture).convert("RGBA").save(target, lossless=True, quality=100, method=4, exact=True)
    state["sha256"] = sha256(target)
    state["approved"] = f"{datetime.date.today():%-d %b %Y}"
    state["why"] = why


def save(folder, listing):
    (folder / "pictures.json").write_text(json.dumps(listing, indent=1, ensure_ascii=False) + "\n")


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--renders", type=Path, default=RENDERS, help="where the tests' pictures are")
    options.add_argument("--approve", nargs="+", metavar="NAME", help="pictures whose change is meant")
    options.add_argument("--add", nargs=3, metavar=("PAGE", "NAME", "STATE"), help="one more state of a page")
    options.add_argument("--why", help="the finding, item or owner's decision behind the change")
    chosen = options.parse_args()
    if not chosen.approve and not chosen.add:
        wrong = compare(APPROVED, chosen.renders, REPORT)
        count = sum(1 for _ in every(listed()))
        print(f"{count - len(wrong)} of {count} pictures as approved")
        for line in wrong:
            print("NOT AS APPROVED  " + line)
        if wrong:
            print(f"Approved, now and where they differ: {REPORT.relative_to(ROOT)}/. A change that is meant: "
                  "python3 tools/page_pictures.py --approve NAME --why \"…\"")
        return 1 if wrong else 0
    if not chosen.why or len(chosen.why.split()) < 2:
        options.error("say why the picture changes: --why \"R123 the clock is larger\"")
    listing = listed()
    found = drawn(chosen.renders)
    if chosen.add:
        page, name, words = chosen.add
        listing["pages"].setdefault(page, []).append({"state": words, "picture": name})
        chosen.approve = (chosen.approve or []) + [name]
    known = {state["picture"]: (page, state) for page, state in every(listing)}
    for name in chosen.approve:
        if name not in known or name not in found:
            options.error(f"{name}: " + ("not drawn" if name in known else "not on the list; use --add"))
        store(APPROVED, *known[name], found[name], chosen.why)
        print("approved " + name)
    save(APPROVED, listing)
    return 0


if __name__ == "__main__":
    sys.exit(main())
