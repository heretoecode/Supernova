#!/usr/bin/env python3
"""Everything that opens over a page (the test expansion): menus, panels, lists and questions, one after the other.

From every place each button is pressed, and cards are held; what opens a window over the page is handed to the check,
and so is what its own rows open. Buttons that act at once, or leave the page, are left alone after the first press.
"""
import page as pages
import places
import remote
from checks import actions
from remote import press

#: A panel's rows open lists of their own; those of a list are values.
DEEPEST = 2


def windows():
    return len(pages.look().windows)


def opened(bench, place, chosen=lambda view: True):
    """Yields (where, page, how it was opened) for everything that opens over this place."""
    if not place.go(bench):
        bench.skip(place.name, "it could not be opened")
        return
    presser = actions.Presser(bench, place)
    page = bench.look()
    if len(page.windows) > 1:
        # The place is itself something over a page; its own rows are gone through as such
        yield place.name, page, None
        yield from deeper(bench, place.name, page, 1)
        return
    for tag, words in presser.targets(page):
        label = f"{place.name} › {words[:50] or tag}"
        if actions.LEFT.search(words):
            continue
        for how in ("ok", "hold") if "card" in tag or not tag.startswith("settings.") else ("ok",):
            if not presser.onto(tag, words):
                break
            before = (remote.front(), windows())
            if how == "ok":
                press("ok", pause=1.4)
            else:
                remote.hold("ok", pause=1.4)
            now = (remote.front(), windows())
            if now[0] == before[0] and now[1] > before[1]:
                where = label if how == "ok" else label + " (held)"
                over = bench.look()
                if chosen(over):
                    yield where, over, (tag, words)
                    yield from deeper(bench, where, over, 1)
            if not returned(before):
                presser.again()


def deeper(bench, where, page, depth):
    """What the rows of a panel or menu open on top of it."""
    if depth >= DEEPEST:
        return
    rows = [view for view in places.menu_items(page) if "›" in view.words() or "chevron" in str(view.icons_in())]
    for view in rows[:12]:
        words = view.says_all()
        if pages.reach(lambda one, words=words: one.focusable and one.says_all() == words, limit=20) is None:
            continue
        before = (remote.front(), windows())
        press("ok", pause=1.4)
        if (remote.front()[0], windows() > before[1]) == (remote.APP, True):
            yield f"{where} › {words[:40]}", bench.look(), (view.tag, words)
        if not returned(before):
            return


def returned(before, most=4):
    """Back until the page is as it was; False when it has gone somewhere else."""
    for _ in range(most):
        now = (remote.front(), windows())
        if now == before:
            return True
        if now[0][0] != remote.APP:
            return False
        press("back", pause=1.0)
    return (remote.front(), windows()) == before
