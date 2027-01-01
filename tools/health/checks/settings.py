"""Check 1: every setting through every value.

The list is the app's own (settings_list.py). On each tab every row is stood on and changed as a person would: a switch
with OK, side-by-side choices and steppers with Left and Right, a panel by choosing in it. Each time the row must show
the new value and the app must have kept it; at the end the old value is back. What a dozen settings do is then looked
at where it shows, and the player's own are tried in pairs with a film playing.
"""
import re
import time

import bench as benches
import page as pages
import places
import remote
import settings_list
from remote import focus, press

ROW = "settings.preference."
STYLE = "settings.subtitle."
#: What a row says under its name while it waits for something else.
WAITS = re.compile(r"Needs|Sign in|first\b|Nothing to|Not signed in", re.I)
#: Pressed, these talk to an account, clear something or leave the app: they get checks of their own (29, 34, 36, 56).
#: Here they only have to open what they open, and close again with Back.
ACTIONS = re.compile(r"trakt_|clear|backup_now|restore|export|diagnostic|screensaver_open|links_test|omdb|folder|"
                     r"opensubtitles|signin|streaming_providers|home_screen_rows|add_name|SKIP_FOLDERS|skip_folders")
#: Of a long list (languages, countries) this many are chosen: the first, the last and some between.
CHOSEN = 5
#: Kept by the app for itself, and no setting's value.
NOISE = re.compile(r"_last$|_tried$|_at$|time|count|status|progress|position|cache|stamp|version|session", re.I)
#: Rightly not there on this machine: NOVA's hidden unlock (SETTINGS.md, J53), no surround receiver, not signed in (#296).
HIDDEN = {"dec_choice", "stream_max_iframe_size", "parser_sync_mode", "audio_interface_choice",
          "player_spatialization_enabled", "trakt_sync_collection", "trakt_getfull", "supernova_home_screen_for"}
#: The player's own settings that can get in each other's way.
PAIRED = ["stream_buffer_size", "audio_decoder_choice", "supernova_pcm_speed_engine", "force_audio_passthrough_multiple"]
SWITCHES = ["force_software_decoding", "enable_downmix_androidtv", "player_spatialization_enabled",
            "supernova_match_frame_rate", "enable_dynamic_audio_delay"]


def key_of(view):
    """The setting a row stands for, or None."""
    for one in [view, *view.above()]:
        for tag in one.tags:
            if tag.startswith((ROW, STYLE)):
                return tag
    return None


def control(row):
    """What kind of row it is, and what it shows now. Pure, for its test."""
    inside = {tag: view for view in row.inside() for tag in view.tags if view.seen}
    if "settings.switch" in inside:
        return "switch", "On" if inside["settings.switch"].checked else "Off"
    if "settings.stepper.value" in inside:
        return "steps", inside["settings.stepper.value"].text
    if "settings.segment.on" in inside:
        return "steps", inside["settings.segment.on"].says_all()
    value = inside.get("settings.value")
    return "opens", value.text if value else ""


def changed(before, after):
    """The names of the settings whose kept value differs. Pure, for its test."""
    return sorted(name for name in set(before) | set(after)
                  if before.get(name) != after.get(name) and not NOISE.search(name))


class Rows:
    """One tab of Settings, from its first row to its last."""

    def __init__(self, bench, name):
        self.bench = bench
        self.name = name
        self.met = []
        self.titles = []

    def here(self):
        """The row under the remote as it is now: its view, or None."""
        focused = pages.look().focus
        if focused is None:
            return None
        for one in [focused, *focused.above()]:
            if any(tag.startswith((ROW, STYLE)) for tag in one.tags):
                return one
        return None

    def go(self):
        press("down")
        last, still = "", 0
        for _ in range(90):
            row = self.here()
            tag = key_of(row) if row else None
            at = tag or focus()
            still = still + 1 if at == last else 0
            if still > 1:
                # A section that has just been switched on or off is laid out afresh, which takes the slow machine longer
                time.sleep(1)
            if still > 3:
                break
            if tag and tag not in self.met:
                self.met.append(tag)
                title = row.words()[0] if row.words() else tag
                self.titles.append(title)
                self.row(tag, f"Settings › {self.name} › {title}", row)
                if not self.back_on(tag):
                    return
            last = at
            press("down")

    def left_out(self, keys):
        """Rows that the way down passed over, each gone to by its name."""
        for key in keys:
            tag = ROW + key
            if tag in self.met or pages.reach(tag, limit=90) is None:
                continue
            row = self.here()
            if row is not None and key_of(row) == tag:
                self.met.append(tag)
                title = row.words()[0] if row.words() else tag
                self.titles.append(title)
                self.row(tag, f"Settings › {self.name} › {title}", row)
                self.back_on(tag)

    def asked_by_android(self, where):
        """Android's own question, such as whether a row may stand on the television's home screen: answered with no."""
        package, name = remote.front()
        if package in ("", remote.APP):
            return False
        self.bench.did(f"{where}: Android asks ({name})")
        press("back", pause=1.5)
        return True

    def back_on(self, tag):
        """Whatever the row opened is closed, and the remote is on the row again."""
        for _ in range(4):
            if self.asked_by_android(f"Settings › {self.name}"):
                continue
            row = self.here()
            if row and key_of(row) == tag:
                return True
            press("back", pause=1.0)
        if pages.reach(tag, limit=60) is not None:
            return True
        self.bench.find(f"Settings › {self.name}", f"after {tag} the remote never came back to its row; it is on "
                        + focus(), area="settings")
        return False

    # ---- one row ----

    def row(self, tag, where, row):
        kind, shown = control(row)
        if kind == "switch":
            self.switch(tag, where, shown)
        elif ACTIONS.search(tag):
            self.opens(tag, where)
        elif kind == "steps":
            self.steps(tag, where, shown)
        else:
            self.panel(tag, where, shown)

    def kept(self, where, value, before):
        """After a change: something the app keeps must have changed with it."""
        self.bench.did(f"{where}: {value}")
        now = benches.prefs()
        if now and before and not changed(before, now):
            self.bench.find(where, f"“{value}” shows, but nothing the app keeps has changed", area="settings",
                            key="not kept|" + where)
        return now

    def stays(self, tag, where, seconds=5):
        """Nobody presses anything: the remote must stay on its row."""
        began = time.time()
        while time.time() - began < seconds:
            at = self.here()
            if at is None or key_of(at) != tag:
                log = remote.adb("logcat", "-d", "-v", "time", "-t", "300", timeout=60).splitlines()
                self.bench.find(where, f"the remote leaves its row by itself and stands on {focus()}",
                                area="finding the way", key="leaves by itself",
                                evidence={"s after the press": round(time.time() - began, 1),
                                          "log": [line[:200] for line in log if remote.APP in line
                                                  or "upernova" in line][-40:]})
                self.back_on(tag)
                return
            time.sleep(0.4)

    def switch(self, tag, where, shown):
        if WAITS.search(self.about(tag)):
            self.bench.skip(where, "it waits for something else: " + self.about(tag)[-60:])
            return
        for wanted in ("Off" if shown == "On" else "On", shown):
            before = benches.prefs()
            press("ok", pause=0.8)
            self.asked_by_android(where)
            row = self.here()
            if row is None or key_of(row) != tag:
                # It asks first, or shows what it needs; Back must leave it as it was
                self.bench.did(f"{where}: asks before it changes")
                self.back_on(tag)
                return
            now = control(row)[1]
            if now != wanted:
                self.bench.find(where, f"OK left it {now}; it should be {wanted}", area="settings",
                                key="switch|" + where)
                return
            self.kept(where, wanted, before)
        self.stays(tag, where)

    def steps(self, tag, where, shown):
        """To the first value, through to the last, and back to where it was."""
        self.step("left", 8, tag)
        if self.lost_by("left", tag, where):
            return
        values = [self.value(tag)]
        for _ in range(8):
            before = benches.prefs()
            press("right", pause=0.5)
            now = self.value(tag)
            if now == values[-1]:
                break
            values.append(now)
            self.kept(where, now, before)
        self.bench.measured[where] = values
        if len(values) < 2 and "Needs" not in self.about(tag):
            self.bench.find(where, f"Left and Right change nothing; it stays “{shown}”", area="settings",
                            key="stuck|" + where)
        if len(set(values)) != len(values) or any(not value for value in values):
            self.bench.find(where, f"its values are not all different words: {values}", area="settings")
        for _ in range(len(values)):
            if self.value(tag) == shown:
                break
            press("left", pause=0.4)
        if self.value(tag) != shown:
            self.bench.find(where, f"“{shown}” could not be chosen again", area="settings", key="back|" + where)

    def step(self, key, times, tag):
        for _ in range(times):
            before = self.value(tag)
            press(key, pause=0.4)
            if self.value(tag) == before:
                return

    def about(self, tag):
        """The small line under a row's name, which also says what it waits for."""
        row = self.here()
        return " ".join(row.words()) if row and key_of(row) == tag else ""

    def value(self, tag):
        row = self.here()
        return control(row)[1] if row and key_of(row) == tag else ""

    def panel(self, tag, where, shown):
        """A list to choose from: the first, the last and some between, then the old one again."""
        choices = self.opened(tag, where)
        if not choices:
            return
        wanted = few(choices, CHOSEN, self.bench.chance)
        press("back", pause=0.8)
        for words in wanted + ([shown] if shown in choices else []):
            if not self.back_on(tag):
                return
            before = benches.prefs()
            was = self.value(tag)
            press("ok", pause=1.0)
            self.hurry(choices, words)
            if pages.reach(lambda view, words=words: first_words(view) == words, limit=60) is None:
                self.bench.find(where, f"“{words}” is in the list but could not be reached", area="settings",
                                key="reach|" + where)
                press("back", pause=0.8)
                continue
            press("ok", pause=1.0)
            self.back_on(tag)
            now = self.value(tag)
            if now != words and not several(now):
                self.bench.find(where, f"“{words}” was chosen; the row says “{now}”", area="settings",
                                key="shows|" + where)
            elif words != was:
                self.kept(where, words, before)

    def hurry(self, choices, words):
        """Most of the way down or up a long list, such as the countries, with the key held."""
        at = pages.look().focus
        here = first_words(at) if at is not None else ""
        if here in choices and words in choices:
            steps = choices.index(words) - choices.index(here)
            if abs(steps) > 12:
                key = "DPAD_DOWN" if steps > 0 else "DPAD_UP"
                remote.shell("input keyevent" + f" {key}" * (abs(steps) - 3), timeout=120)
                time.sleep(1.5)

    def opened(self, tag, where):
        """OK on a row that opens something: its choices, or an empty list when it is no list."""
        before = remote.front()
        press("ok", pause=1.5)
        page = pages.look()
        self.bench.did(where + ": opens")
        if remote.front() != before:
            self.bench.did(f"{where}: opens {remote.front()[1]}")
            return []
        row = self.here()
        if row and key_of(row) == tag and not len(page.windows) > 1:
            if not row.disabled and not WAITS.search(self.about(tag)) and not ACTIONS.search(tag):
                self.stays(tag, where)
                self.by_arrows(tag, where)
            return []
        choices = [first_words(view) for view in places.menu_items(page)
                   if first_words(view) and not first_words(view).startswith("Search ")]
        return list(dict.fromkeys(choices))

    def by_arrows(self, tag, where):
        """A row on which OK does nothing may be one that Left and Right go through."""
        shown = self.value(tag)
        press("right", pause=0.5)
        if self.lost_by("right", tag, where):
            return
        moved = self.value(tag) != shown
        press("left", pause=0.5)
        if not moved:
            press("left", pause=0.5)
            moved = self.value(tag) != shown
            press("right", pause=0.5)
        if moved:
            self.steps(tag, where, shown)
        else:
            self.bench.find(where, "OK opened nothing, and Left and Right change nothing", area="settings",
                            key="nothing|" + where)

    def lost_by(self, key, tag, where):
        """A value's own arrows may never take the remote off its row; how the page stands then is the evidence."""
        at = self.here()
        if at is not None and key_of(at) == tag:
            return False
        seen = [focus()]
        for _ in range(4):
            time.sleep(0.5)
            seen.append(focus())
        log = remote.adb("logcat", "-d", "-v", "time", "-t", "200", timeout=60).splitlines()
        self.bench.find(where, f"{key.capitalize()} takes the remote off the row; it stands on {seen[-1]}",
                        area="finding the way", key="lost by an arrow|" + where,
                        evidence={"on, half a second apart": seen, "the page": pages.look().texts()[:30],
                                  "log": [line[:200] for line in log if "upernova" in line][-40:]})
        self.back_on(tag)
        return True

    def opens(self, tag, where):
        self.opened(tag, where)
        self.back_on(tag)


def first_words(view):
    words = view.words() if view.focusable else []
    return words[0] if words else ""


def several(words):
    """A row that counts what is chosen, such as "3 selected"."""
    return bool(re.search(r"\d+ (selected|of)|,", words))


def few(choices, most, chance):
    """The first, the last and some between, in their order. Pure, for its test."""
    if len(choices) <= most:
        return list(choices)
    between = chance.sample(range(1, len(choices) - 1), most - 2)
    return [choices[at] for at in sorted({0, len(choices) - 1, *between})]


def missing(tab, titles, met, seen):
    """The rows the code lists for a tab that were not on it. Pure, for its test."""
    gone = []
    for section, key in tab["rows"]:
        title = titles.get(key, ("",))[0]
        named = re.sub(r"\\\{\w+\\\}", r"\\w+", re.escape(key))
        if key.startswith("(") or key in HIDDEN or any(re.search(rf"\.{named}$", tag) for tag in met) or title and title in seen:
            continue
        gone.append(f"{section} › {title or key}")
    return gone


# ---- what a setting does ----


def told(name, value):
    kind = "switch" if isinstance(value, bool) else "words"
    remote.ask("pref", name=name, kind=kind, value=str(value).lower() if kind == "switch" else value)


def on_screen(pattern):
    return any(re.search(pattern, words) for words in remote.words()[0])


def controls_paused(bench):
    bench.film()
    press("play", pause=9)
    shown = on_screen(r"^Ends \d")
    bench.out_of_player()
    return shown


def asked_again(bench):
    """A film left halfway and played again: is one asked where to start, and where does it start?"""
    bench.film(wait=12)
    press("forward", "forward", pause=2)
    bench.out_of_player()
    bench.home()
    remote.ask("open", words="Orchard")
    time.sleep(4)
    press("ok", pause=5)
    came = (remote.front()[1] == "PlayerActivity", remote.playing()[1])
    press("back", pause=1.5)
    bench.out_of_player()
    return came


def effects(bench):
    """What some settings do, looked at where it shows. Each is (setting, its two values, how to look)."""
    def recent(bench):
        """A title found and opened, and then the empty Search page again: is what was looked for kept?"""
        bench.walk.place("search")
        places.write("orchard")
        time.sleep(2)
        press("right", pause=0.6)
        if pages.reach(r".*Orchard.*", limit=14, searching="right") is not None:
            press("ok", pause=3)
        opened = remote.front()[1]
        bench.home()
        bench.walk.place("search")
        time.sleep(1.5)
        bench.measured.setdefault("a search, where it led and what is kept of it", []).append(
            [opened, benches.prefs().get("preview_search_recent"), on_screen("Recent")])
        return on_screen("Recent")

    looks = [("Hide controls when paused", "hide_controls_on_pause", (True, False), controls_paused),
             ("Remember where you stopped", "supernova_save_resume", (True, False), asked_again),
             ("Keep search history", "supernova_keep_search_history", (True, False), recent)]
    for title, name, values, see in looks:
        before = benches.prefs().get(name)
        came = []
        for value in values:
            told(name, value)
            bench.restart()
            came.append(see(bench))
        bench.did(f"what “{title}” does")
        bench.measured["effect of " + title] = [str(one)[:300] for one in came]
        if came[0] == came[1]:
            bench.find(f"Settings › {title}", f"on and off look the same where it should show: {came[0]}",
                       area="settings", key="effect|" + name)
        if isinstance(before, bool):
            told(name, before)
        else:
            remote.ask("pref", name=name, kind="gone", value="")
    bench.restart()


def plays(bench):
    bench.restart()
    started = bench.film()
    at = remote.playing()[1]
    time.sleep(6)
    moved = remote.playing()[1] - at
    bench.out_of_player()
    return started and moved >= 1


def narrowed(bench, chosen, before):
    """Which of the settings it takes: each in turn put back to how it was, and left so if the film stands still yet."""
    if plays(bench):
        return []
    guilty = dict(chosen)
    for name in chosen:
        set_back(name, before)
        if plays(bench):
            told(name, chosen[name])
        else:
            del guilty[name]
    return list(guilty)


def set_back(name, before):
    if before.get(name) is None:
        remote.ask("pref", name=name, kind="gone", value="")
    else:
        told(name, before[name])


def together(bench, choices):
    """The player's settings in pairs, a film played with each set."""
    values = {name: [value for value, _ in settings_list.choices_of(name, choices)] for name in PAIRED}
    values = {name: some for name, some in values.items() if some}
    values.update({name: [True, False] for name in SWITCHES})
    before = benches.prefs()
    for number, chosen in enumerate(settings_list.pairs(values, bench.chance)):
        if number % bench.shard[1] != bench.shard[0] - 1:
            continue
        for name, value in chosen.items():
            told(name, value)
        bench.restart()
        started = bench.film()
        at = remote.playing()[1]
        time.sleep(4)
        moved = remote.playing()[1] - at
        bench.did("together: " + ", ".join(f"{name}={value}" for name, value in chosen.items()))
        bench.alive("The player with " + str(chosen))
        bench.out_of_player()
        if not started or moved < 1:
            guilty = narrowed(bench, chosen, before)
            if guilty:
                bench.find("The player", f"a plain film {'stands still' if started else 'does not start'} with "
                           + " and ".join(f"{name} at {chosen[name]}" for name in guilty), area="player",
                           key="pairs|" + ",".join(guilty), evidence={"all of them": chosen})
    for name in values:
        set_back(name, before)
    bench.restart()


def run(bench):
    tabs, titles, choices = settings_list.read()
    for number in bench.share([number for number in tabs if number != 7]):
        tab = tabs[number]
        if not bench.tab("settings", f"settings.tab.{number}"):
            continue
        rows = Rows(bench, tab["name"])
        rows.go()
        rows.left_out([key for _, key in tab["rows"] if key not in HIDDEN])
        bench.alive(f"Settings › {tab['name']}")
        for row in missing(tab, titles, rows.met, rows.titles):
            bench.find(f"Settings › {tab['name']}", f"“{row}” is in the app's list but was not met on the tab",
                       area="settings", key="missing|" + row)
    if bench.shard[0] == 1:
        effects(bench)
    together(bench, choices)
