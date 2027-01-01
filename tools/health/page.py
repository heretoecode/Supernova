#!/usr/bin/env python3
"""What stands on the screen (the test expansion), as the app's own probe tells it: every view with its place, words,
colours and icons (HealthView.java). Checks read a page here instead of guessing from a picture."""
import json
import re

import remote


class View:
    """One view. Its box is [left, top, right, bottom] in the screen's own pixels, grown as it is drawn."""

    def __init__(self, told, number, window):
        self.told = told
        self.number = number
        self.window = window
        self.parent = None
        self.children = []

    def __getattr__(self, name):
        if name.startswith("__"):
            raise AttributeError(name)
        return self.told.get(name)

    @property
    def tag(self):
        return self.told.get("semantic") or self.told.get("tag") or ""

    @property
    def tags(self):
        return [name for name in (self.told.get("semantic"), self.told.get("tag")) if name]

    @property
    def text(self):
        return self.told.get("text") or ""

    box = property(lambda self: tuple(self.told["box"]))
    left = property(lambda self: self.box[0])
    top = property(lambda self: self.box[1])
    right = property(lambda self: self.box[2])
    bottom = property(lambda self: self.box[3])
    width = property(lambda self: self.box[2] - self.box[0])
    height = property(lambda self: self.box[3] - self.box[1])
    middle = property(lambda self: ((self.box[0] + self.box[2]) / 2, (self.box[1] + self.box[3]) / 2))

    def inside(self):
        """Itself and all it holds."""
        yield self
        for child in self.children:
            yield from child.inside()

    def above(self):
        at = self.parent
        while at is not None:
            yield at
            at = at.parent

    def words(self):
        """All it says, in order."""
        return [one.text for one in self.inside() if one.text and one.seen]

    def holds_more(self):
        """A frame or list round other things that the remote can stand on."""
        return any(one.focusable for one in self.inside() if one is not self)

    def says_all(self):
        return " · ".join(self.words()) or self.told.get("says") or ""

    def icons(self):
        """The names of the app's icons it shows itself."""
        pictures = [self.told.get("picture")] + (self.told.get("icons") or [])
        return [named for named in map(icon_name, pictures) if named]

    def icons_in(self):
        """The names of the app's icons it shows, in order."""
        return [named for one in self.inside() for named in one.icons()]

    def through(self):
        """What can be seen of it through the lists it scrolls in, or None."""
        box = list(self.seen) if self.seen else None
        for one in self.above():
            if box and ("Scroll" in one.type or one.more_above or one.more_below):
                box = [max(box[0], one.left), max(box[1], one.top), min(box[2], one.right), min(box[3], one.bottom)]
                if box[0] >= box[2] or box[1] >= box[3]:
                    return None
        return box

    def whole(self):
        """All of it is on the screen."""
        return bool(self.seen) and all(abs(a - b) <= 2 for a, b in zip(self.box, self.seen))

    def name(self):
        return self.tag or self.says_all()[:60] or self.type or "nothing"


def icon_name(drawable):
    """The app's own name of an icon, whatever it is wrapped in."""
    while drawable:
        if drawable.get("name"):
            return drawable["name"]
        drawable = drawable.get("now")
    return None


def fill(drawable):
    """The colour a background is painted in now, as '#AARRGGBB', or None."""
    while drawable:
        if drawable.get("colour"):
            return drawable["colour"]
        drawable = drawable.get("now")
    return None


def corner(drawable):
    while drawable:
        if "corner" in drawable:
            return drawable["corner"]
        drawable = drawable.get("now")
    return None


TOP_BAR = "semantic:topnav."


class Page:
    def __init__(self, told):
        self.told = told
        self.screen = told.get("screen", "")
        self.page = told.get("page", "")
        self.windows = []
        for window in told.get("windows", []):
            views = [View(one, number, window) for number, one in enumerate(window["views"])]
            for view in views:
                above = view.told.get("in", -1)
                if above >= 0:
                    view.parent = views[above]
                    views[above].children.append(view)
            if any(view.tag.startswith(TOP_BAR) for view in views):
                # A whole page with its own top bar: the page behind it, left open, is not something that it lies over
                self.windows = []
            self.windows.append((window.get("focused", False), views))

    @property
    def front(self):
        """The views of the window the remote speaks to."""
        for focused, views in self.windows:
            if focused:
                return views
        return self.windows[-1][1] if self.windows else []

    @property
    def everything(self):
        return [view for _, views in self.windows for view in views]

    @property
    def focus(self):
        return next((view for view in self.front if view.focused), None)

    def shown(self):
        return [view for view in self.front if view.seen]

    def find(self, wanted, views=None):
        """The first view whose tag is this, or whose words or tag match a pattern, or that a test says yes to."""
        return next(iter(self.all(wanted, views)), None)

    def all(self, wanted, views=None):
        views = self.shown() if views is None else views
        if callable(wanted):
            return [view for view in views if wanted(view)]
        exact = [view for view in views if wanted in view.tags]
        if exact:
            return exact
        pattern = re.compile(wanted)
        written = [view for view in views if any(pattern.search(tag) for tag in view.tags)
                   or view.text and pattern.fullmatch(view.text.strip())]
        # A button of only an icon, such as the player's cog, has no more than the name it is read out by
        return written or [view for view in views if view.says and pattern.fullmatch(view.says)]

    def texts(self):
        return [view.text for view in self.shown() if view.text.strip()]

    def pressable(self):
        return [view for view in self.shown() if view.focusable]


def look():
    """The page as it is now; an empty one when the app is too busy, or gone."""
    if not remote.ask("tree").get("windows"):
        return Page({})
    try:
        return Page(json.loads(remote.app_file("health-tree.json").decode()))
    except ValueError:
        return Page({})


def holder(view):
    """What the remote would stand on for this: the nearest focusable thing it is in, or holds."""
    if view.focusable:
        return view
    for above in view.above():
        if above.focusable:
            return above
    return next((one for one in view.inside() if one.focusable), None)


def way(start, goal):
    """The arrow that brings the remote nearer, the better one first. Pure, for its test."""
    across = goal.middle[0] - start.middle[0]
    down = goal.middle[1] - start.middle[1]
    same_row = start.top < goal.middle[1] < start.bottom or goal.top < start.middle[1] < goal.bottom
    keys = []
    if not same_row:
        keys.append("down" if down > 0 else "up")
    if abs(across) > 4:
        keys.append("right" if across > 0 else "left")
    if same_row and abs(down) > 4:
        keys.append("down" if down > 0 else "up")
    return keys or ["down"]


BACK = {"down": "up", "right": "left"}


def reach(wanted, limit=40, searching="down", pause=0.35):
    """Moves the remote onto what is wanted, as a person would: looking where it is, and pressing towards it.

    What isn't on the screen yet is looked for with the `searching` key, and at its end the other way: a list opens at
    what is chosen in it. Returns the view it stands on, or None.
    """
    stuck = 0
    turned = False
    for _ in range(limit):
        page = look()
        met = page.all(wanted)
        # A list that holds the row says all that the row says: the row itself is meant
        goal = next((view for view in met if not view.holds_more()), met[0] if met else None)
        goal = holder(goal) if goal else None
        at = page.focus
        if at is None:
            remote.press("down", pause=pause)
            stuck += 1
        elif goal is not None and at.number == goal.number:
            return at
        else:
            keys = way(at, goal) if goal else [searching]
            before = (at.name(), at.box)
            for key in keys:
                remote.press(key, pause=pause)
                now = look()
                if now.focus is None or (now.focus.name(), now.focus.box) != before:
                    break
            else:
                stuck += 1
        if stuck > 3:
            if goal is not None or turned or searching not in BACK:
                return None
            stuck, turned, searching = 0, True, BACK[searching]
    return None
