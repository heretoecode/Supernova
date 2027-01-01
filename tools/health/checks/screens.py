"""Check 46: other screens: 720p, 4K, and Android's larger letters.

Every page sheet's main places are opened on each. Nothing may be cut off, stand on something else or fall outside the
screen, the remote must be somewhere, and a page must be the same page: what is tagged stands where it stands at 1080p,
seen from as far away. With larger letters only the words are judged, for they may push things along.
"""
import time

import page as pages
import places
import remote
from checks import texts
from remote import shell

#: What it is called, the size, the density, the scale of letters, how many of its pixels make one at 1080p.
SCREENS = [("1080p", "1920x1080", 320, 1.0, 1.0), ("720p", "1280x720", 213, 1.0, 2 / 3),
           ("4K", "3840x2160", 640, 1.0, 2.0),
           ("letters 1.15 times", "1920x1080", 320, 1.15, 1.0), ("letters 1.3 times", "1920x1080", 320, 1.3, 1.0)]
#: How far a thing may be from its place, in pixels at 1080p.
OFF = 10


def put(size, density, letters):
    shell(f"wm size {size}; wm density {density}; settings put system font_scale {letters}")
    time.sleep(6)


def boxes(page, scale):
    """{tag: its box as if at 1080p} of everything with a name of its own."""
    seen = {}
    for view in page.shown():
        if view.tag:
            seen[view.tag] = None if view.tag in seen else tuple(round(side / scale) for side in view.box)
    return {tag: box for tag, box in seen.items() if box}


def moved(usual, here):
    """[(tag, how far)] of what stands elsewhere, the farthest first. Pure."""
    told = [(tag, max(abs(a - b) for a, b in zip(usual[tag], here[tag]))) for tag in usual if tag in here]
    return sorted((one for one in told if one[1] > OFF), key=lambda one: -one[1])


def outside(page, wide, tall):
    """Things under the remote's rule that are partly off the screen."""
    at = page.focus
    return at is not None and (at.left < 0 or at.top < 0 or at.right > wide or at.bottom > tall)


def judge(bench, where, called, page, size):
    bench.did(where)
    wide, tall = map(int, size.split("x"))
    if page.focus is None:
        bench.find(where, "nothing is under the remote", area="finding the way", key=f"screen|focus|{where}")
    if outside(page, wide, tall):
        bench.find(where, f"{page.focus.name()}, under the remote, is partly off the screen", area="design",
                   key=f"screen|off|{where}")
    for how, view in texts.cut_words(page):
        bench.find(where, f"“{view.text[:80]}” is cut off ({how})", area="design",
                   key=f"screen|cut|{called}|{view.tag}")
    for one, other in texts.on_top_of_each_other(page)[:2]:
        bench.find(where, f"“{one.text[:40]}” and “{other.text[:40]}” stand on each other", area="design",
                   key=f"screen|over|{called}|{one.tag}")


def run(bench):
    places.ready(bench)
    usual = {}
    try:
        for called, size, density, letters, scale in SCREENS:
            put(size, density, letters)
            bench.restart()
            wide = max((view.right for view in pages.look().front), default=0)
            if wide < int(size.split("x")[0]) * 0.9:
                bench.skip(called, f"Android gives an app no more than {wide} pixels across here, as a television does")
                continue
            for place in places.all_places():
                where = f"{place.name}, {called}"
                if not place.go(bench):
                    bench.skip(where, "it could not be opened")
                    bench.alive(where)
                    continue
                page = pages.look()
                here = boxes(page, scale)
                if called == "1080p":
                    usual[place.name] = here
                elif letters == 1.0:
                    away = moved(usual.get(place.name, {}), here)
                    if away:
                        bench.find(where,
                                   f"{len(away)} things stand elsewhere than at 1080p; {away[0][0]} by {away[0][1]} px",
                                   area="design", key=f"screen|moved|{called}|{place.sheet}", evidence=away[:30])
                if called != "1080p":
                    judge(bench, where, called, page, size)
                places.leave(bench)
                bench.alive(where)
    finally:
        shell("wm size reset; wm density reset; settings put system font_scale 1.0")
        remote.time.sleep(5)
