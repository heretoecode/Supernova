#!/usr/bin/env python3
"""Every place in the app and the way to it (the test expansion), and what every place must be like.

Checks that look at all of the app go through this one list: texts, icons, design rules, languages, screen sizes, coming
back after Android ended the app. A new page is added here once and is then looked at by all of them.
"""
import re
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

import page as pages
import remote
import walk as walking
from remote import ask, focus, press, settled

SETTINGS = {0: "Playback", 1: "Audio", 2: "Subtitles", 3: "Library", 4: "Services", 5: "System", 7: "About"}
FILES_PAGE = "src/main/java/com/archos/mediacenter/video/leanback/files/FilesPage.java"
#: Screens of NOVA or Android that a Supernova page never opens (each sheet's "Never opens from").
OLD_SCREENS = {"BrowserActivityVideo", "QueryBrowserActivityVideo", "SambaPreferenceActivity", "VideoSettingsActivity",
               "WebViewActivity", "DiagnosticExportActivity"}
#: Views that only NOVA's old screens and Android's own dialogs are made of.
OLD_VIEWS = {"SearchBar", "SearchEditText", "SpeechOrbView", "SearchOrbView", "GuidanceStylingRelativeLayout",
             "GuidedActionsRelativeLayout", "BrowseFrameLayout", "AlertDialogLayout", "ActionBarContainer"}
#: Where these pages stand; anything else in front is another app, or something new for this list.
SCREENS = {"MainActivityLeanback", "CustomLibraryActivity", "PreviewSeasonActivity", "PreviewShowActivity",
           "VideoDetailsActivity", "FixMatchActivity", "VideoSearchActivity", "SettingsActivity", "PlayerActivity",
           "EntryActivity"}
MENU = "semantic:dialog.choice."
WATCHING = "Who's watching"


def files_tabs():
    """The tabs of Files, as the app's code names them."""
    code = (Path(__file__).resolve().parents[2] / FILES_PAGE).read_text()
    return re.findall(r'"([^"]+)"', re.search(r"String\[\] TABS = \{([^}]*)\}", code).group(1))


@dataclass(frozen=True)
class Place:
    name: str
    #: The page sheet and folder of approved pictures it belongs to.
    sheet: str
    go: Callable
    #: False where only a look makes sense: nothing there is pressed through.
    pressed: bool = True


def bar(name, *keys):
    def go(bench):
        bench.home()
        if name != "home" and not bench.walk.place(name):
            return False
        settled()
        press(*keys, pause=0.6)
        return True
    return go


def tab(place, tag):
    def go(bench):
        return bench.tab(place, tag)
    return go


def details(words, *keys):
    def go(bench):
        bench.home()
        if not walking.opened(words):
            return False
        # Details draws every tab for its first eight seconds, then hides the empty ones
        time.sleep(9)
        press(*keys, pause=0.7)
        return True
    return go


#: A show as the page lists it.
SHOW_ROW = r"(The Night Ferry Club|Allotment Detectives|Kettle and Quill).*"


def show(*keys):
    def go(bench):
        bench.home()
        if not bench.walk.place("tv"):
            return False
        settled()
        press("down", pause=0.6)
        # Filters that an earlier step left, and a list instead of posters
        if pages.look().find(r"Clear filters") and pages.reach(r"Clear filters") is not None:
            press("ok", pause=2)
        if pages.reach(poster) is None and pages.reach(SHOW_ROW, searching="up") is None:
            return False
        press("ok", pause=3)
        press(*keys, pause=0.7)
        return True
    return go


def player(*keys):
    def go(bench):
        bench.home()
        if not bench.film(wait=6):
            return False
        press(*keys, pause=1.2)
        return True
    return go


def after(place, *steps):
    """What a page opens: from there, onto each named thing and OK (or a long press for "hold …")."""
    def go(bench):
        if not place(bench):
            return False
        for step in steps:
            if step == "hold":
                remote.hold("ok", pause=1.5)
                continue
            if step in remote.KEYS or step in remote.MORE:
                press(step, pause=0.8)
                continue
            if pages.reach(step) is None:
                return False
            press("ok", pause=1.5)
        return True
    return go


def typed(words):
    """Search with words in it, typed with the app's own keyboard."""
    def go(bench):
        if not bar("search")(bench):
            return False
        write(words)
        time.sleep(2)
        return True
    return go


def write(words):
    """Types with the one keyboard that every text box shares; returns the letters it couldn't find."""
    lost = []
    for letter in words:
        wanted = "Space" if letter == " " else letter
        found = pages.reach(lambda view, wanted=wanted: view.focusable and view.says_all().strip().lower()
                            == wanted.lower() and view.height < 160, limit=24)
        if found is None:
            lost.append(letter)
        else:
            press("ok", pause=0.25)
    return lost


def watching(bench):
    """Who's watching, from the top bar. A check may choose anyone there; bench.home() goes back to the first user."""
    if not after(bar("home"), "left", "ok")(bench):
        return False
    bench.someone_else = True
    return True


def poster(view):
    """A card or poster; not the list that holds them, which Android lets have the focus as well."""
    return view.focusable and 150 < view.height < 700 and 90 < view.width < 700


CUSTOMISE = re.compile(r"Customise (Home|page).*")


def all_places():
    home, movies = bar("home", "down"), bar("movies", "down")
    listed = [
        Place("Home", "HOME", home),
        Place("Home › a row", "HOME", bar("home", "down", "down", "down")),
        Place("Home › More on the hero", "HOME", after(home, r"More.*")),
        Place("Home › a card's menu", "HOME", after(bar("home", "down", "down"), "hold")),
        Place("Home › Customise Home", "HOME", after(home, CUSTOMISE.pattern)),
        Place("Movies", "LIBRARY", movies),
        Place("Movies › Filters", "LIBRARY", after(movies, r"Filters?.*")),
        Place("Movies › Sort", "LIBRARY", after(movies, r"Sort.*")),
        Place("Movies › a poster's menu", "LIBRARY", after(bar("movies", "down", "down"), "hold")),
        Place("TV Shows", "LIBRARY", bar("tv", "down")),
        Place("Your own page", "LIBRARY", bar("custom", "down")),
        # On your own pages only (LIBRARY.md, owner 19 Nov)
        Place("Your own page › Customise page", "LIBRARY", after(bar("custom", "down"), CUSTOMISE.pattern)),
        Place("Search", "SEARCH", bar("search")),
        Place("Search › results", "SEARCH", typed("the")),
        Place("Film Details", "DETAILS", details("Lighthouse")),
        Place("Film Details › More", "DETAILS", after(details("Lighthouse"), r"More.*")),
        Place("Film Details › the tabs", "DETAILS", details("Lighthouse", "down", "down")),
        Place("Show Details", "DETAILS", show()),
        Place("Show Details › the tabs", "DETAILS", show("down", "down")),
        Place("Player", "PLAYER", player("ok")),
        # Up from the line goes to the cog; left and right on the line wind the film
        Place("Player › Playback Settings", "PLAYER", after(player("ok"), "up", "ok")),
        Place(WATCHING, "USERS_TAGS", watching),
    ]
    listed += [Place(f"Files › {name}", "FILES", tab("network", f"semantic:tabs.{number}"))
               for number, name in enumerate(files_tabs())]
    listed += [Place(f"Settings › {name}", "SETTINGS", tab("settings", f"settings.tab.{number}"))
               for number, name in SETTINGS.items()]
    return listed


def visit(bench, wanted=None):
    """Each place in turn, with the page as it stands there. One that can't be come to is a finding, and passed over."""
    for place in all_places():
        if wanted and not wanted(place):
            continue
        fine = place.go(bench)
        if not bench.alive(place.name):
            continue
        if not fine:
            bench.find(place.name, "it could not be opened; the remote is on " + focus(), area="finding the way",
                       key="unreached|" + place.name)
            continue
        yield place, bench.look()
        leave(bench)


def leave(bench):
    if remote.front()[1] == "PlayerActivity":
        bench.out_of_player()


# ---- what is wrong wherever it is seen ----

def old_screens(page, front):
    """What of NOVA's or Android's own is on the screen. Pure, for its test."""
    found = []
    if front[1] in OLD_SCREENS:
        found.append("the old screen " + front[1])
    kinds = {view.type for view in page.everything if view.seen}
    found += [f"a {kind}, from NOVA's old screens or an Android dialog" for kind in sorted(kinds & OLD_VIEWS)]
    if any(view.id == "alertTitle" and view.seen for view in page.everything):
        found.append("one of Android's own dialogs")
    return found


def keyboard_up():
    """Android's own keyboard, which no Supernova page opens."""
    return "mInputShown=true" in remote.shell("dumpsys input_method | grep -m1 mInputShown")


def judged(bench, where, page):
    """The rules every opened thing keeps: no old screens, no foreign keyboard, something under the remote."""
    front = remote.front()
    for what in old_screens(page, front):
        bench.find(where, "it opened " + what, area="design", key="old|" + where + what)
    if keyboard_up():
        bench.find(where, "Android's own keyboard came up", area="design", key="keyboard|" + where)
    if front[0] == remote.APP and page.focus is None:
        if "QR code" in where and not any(view.focusable for view in page.shown()):
            # DETAILS.md: the code alone, page blurred; Back closes
            return
        bench.find(where, "nothing is under the remote", area="finding the way", key="no focus|" + where)
    at = page.focus
    if at is not None and any(tag.startswith(walking.BAR) for tag in at.tags):
        bench.find(where, "the focus went to the top bar unasked", area="finding the way", key="bar|" + where)


def menu_items(page):
    """The rows of a menu or list in front, in order."""
    marked = [view for view in page.front if view.focusable and any(
        tag.startswith((MENU, MENU.removeprefix("semantic:"))) or tag.startswith("menu.") for tag in view.tags)]
    # A list that holds the rows can have the focus as well, and is no row
    return marked or [view for view in page.front if view.focusable and view.says_all() and not view.holds_more()]


def name_of(words):
    """A row's name without its value, which a press may have changed: "Halloween · ‹  Off  ›" is "Halloween"."""
    return words.partition(" · ")[0]


def undo():
    """The Undo of the notice in front, if there is one."""
    if any(words.strip() == "Undo" for words in remote.words()[0]):
        if pages.reach("Undo", limit=8) is not None:
            press("ok", pause=1.5)
            return True
    return False


def ready(bench):
    """Things most places need: users to choose from, and something half watched for the player and Home."""
    ask("people")
    time.sleep(2)
