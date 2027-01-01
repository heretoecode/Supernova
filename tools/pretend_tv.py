"""A pretend television for the health checks' own tests (the test expansion): no emulator, no app, no waiting.

It answers adb as the emulator does, with a very small Supernova behind it: a top bar, rows of cards, Settings with a
switch and a choice, Details, a player and a menu. Its clock is its own and jumps ahead when a check sleeps, so a check
of an hour is rehearsed in a second. It proves that a check runs from start to end and sees what is put in front of
it; it says nothing about the app.
"""
import base64
import io
import json
import re
import subprocess
from pathlib import Path
from unittest import mock

PLACES = ["home", "movies", "tv", "custom", "network", "search", "settings"]
SETTINGS = [("playback_speed_row", "Speed"), ("subtitles_on", "Subtitles"), ("sort_by", "Sort by")]


class Item:
    def __init__(self, tag, words, does=None, wide=300, tall=66, icon="Star", back=None, value=None):
        self.tag, self.words, self.does = tag, words, does
        self.wide, self.tall, self.icon, self.back, self.value = wide, tall, icon, back, value


class Television:
    def __init__(self):
        self.now = 1_000_000.0
        self.stack = ["home"]
        self.menu = None
        self.at = {}
        self.film = None
        self.title = ""
        self.dead = set()
        self.position = 0
        self.running = True
        self.pid = 4242
        self.prefs = {"subtitles_on": True, "sort_by": "name"}
        self.files = {}
        self.shells = []
        self.answers = {}
        self.log = ""
        self.awake = True
        self.typed = ""
        self.notice = None
        self.places = {}

    # ---- time ----

    def sleep(self, seconds):
        self.now += max(0, seconds)
        if self.film == "playing":
            self.position += int(seconds * 1000)

    def time(self):
        self.now += 0.01
        return self.now

    # ---- what stands on each page ----

    def rows(self):
        page = self.stack[-1]
        if self.notice is not None:
            return [[Item("undo.notice.understood", "Understood", ("close",)),
                     Item("undo.notice.undo", "Undo", ("close",))]]
        if self.menu is not None:
            return [[Item(f"semantic:dialog.choice.{number}", words, ("choose", number), icon=f"Icon{number}")]
                    for number, words in enumerate(self.menu)]
        return self.page_rows(page)

    def page_rows(self, page):
        if page == "details":
            return [[Item("semantic:details.action.play", "Play", ("play",)),
                     Item("semantic:details.action.more", "More", ("menu", ["Edit", "Remove", "Hide"]))],
                    [Item("semantic:tabs.0", "Details"), Item("semantic:tabs.1", "Extras")]]
        if page == "player":
            return [[Item("player.pause", "Pause", ("pause",)), Item("player.settings", "Settings", ("menu", ["Off"]))]]
        rows = [[Item(f"semantic:topnav.{name}", name.title(), ("go", name), 150) for name in PLACES]]
        if page == "settings":
            rows.append([Item(f"settings.tab.{number}", words, wide=200) for number, words in zip(
                (0, 1, 2, 3, 4, 5, 7), ["Playback", "Audio", "Subtitles", "Library", "Services", "System", "About"])])
            for key in ("whatsnew", "earlier"):
                rows.append([Item(f"about.left.{key}", key, None, 500)])
            for key, words in SETTINGS:
                does = ("switch", key) if isinstance(self.prefs.get(key), bool) else ("menu", ["Name", "Date"], key)
                rows.append([Item(f"settings.preference.{key}", words, does, 1700, value=str(self.prefs.get(key)))])
        elif page == "network":
            tabs = enumerate(["This Device", "Connections", "Library Care", "Transfers", "Your Library"])
            rows.append([Item(f"semantic:tabs.{number}", words) for number, words in tabs])
            rows.append([Item("files.row", "This device", ("menu", ["Open", "Rename"]), 1700)])
        elif page == "search":
            rows.append([Item("search.field", self.typed, ("typing",), 900)])
            rows.append([Item(f"semantic:keyboard:{letter}", letter, ("type", letter), 90) for letter in "qwertya"])
        else:
            if page == "home":
                rows.append([Item("semantic:hero.more", "More", ("menu", ["Details", "Exclude"]))])
            else:
                rows.append([Item(f"library.toolbar.{words.lower()}", words, ("menu", ["Name", "Year"]))
                             for words in ("Filters", "Sort", "Customise page")])
            rows += [[Item(f"card.{row}.{number}", f"The {words} (198{number})", ("details",), 400, 225)
                      for number, words in enumerate(["Paper Lighthouse", "Copper Orchard", "Silent Ferry"])]
                     for row in range(2)]
            if page == "home":
                rows.append([Item("home.customise", "Customise Home", ("menu", ["Rows", "Icon"]))])
        return rows

    def focus(self):
        """Where the remote is: a menu has its own place, and so does each page."""
        if self.notice is not None and self.now > self.notice + 6:
            self.notice = None
        where = "notice" if self.notice is not None else "menu" if self.menu is not None else self.stack[-1]
        rows = self.rows()
        row, column = self.at.get(where, (0, 0))
        row = min(row, len(rows) - 1)
        return where, rows, row, min(column, len(rows[row]) - 1)

    def press(self, key):
        where, rows, row, column = self.focus()
        if not self.running or not self.awake and key != "WAKEUP":
            return
        if key in ("DPAD_UP", "DPAD_DOWN"):
            row = max(0, min(len(rows) - 1, row + (1 if key == "DPAD_DOWN" else -1)))
            self.at[where] = (row, column)
        elif key in ("DPAD_LEFT", "DPAD_RIGHT"):
            column = max(0, min(len(rows[row]) - 1, column + (1 if key == "DPAD_RIGHT" else -1)))
            self.at[where] = (row, column)
            if row == 0 and where in PLACES[:4]:
                self.stack[-1] = PLACES[column] if column < 4 else self.stack[-1]
                self.at[self.stack[-1]] = (0, column)
        elif key == "DPAD_CENTER":
            self.ok(rows[row][column])
        elif key == "BACK":
            self.back(where, row)
        elif key == "HOME":
            self.stack = ["outside"] if self.stack == ["outside"] else self.stack + ["outside"]
        elif key in ("SLEEP", "WAKEUP"):
            self.awake = key == "WAKEUP"
            self.film = "paused" if self.film else None
        elif key == "MEDIA_PLAY_PAUSE" and self.film:
            self.film = "paused" if self.film == "playing" else "playing"
        elif key in ("MEDIA_FAST_FORWARD", "MEDIA_REWIND") and self.film:
            self.position = max(0, self.position + (10000 if key.endswith("FORWARD") else -10000))

    def ok(self, item):
        does = item.does or ("nothing",)
        if does[0] in self.dead:
            return
        if self.notice is not None:
            self.notice = None
        elif self.menu is not None:
            if item.words in ("Exclude", "Remove") and "notice" not in self.dead:
                self.notice = self.now
                self.at["notice"] = (0, 0)
            key = self.menu_for
            self.menu = None
            if key:
                self.prefs[key] = item.words.lower()
        elif does[0] == "go" and does[1] in PLACES[4:]:
            self.stack.append(does[1])
            self.at[does[1]] = (1, 0)
        elif does[0] == "menu":
            self.menu, self.menu_for = list(does[1]), does[2] if len(does) > 2 else None
            self.at["menu"] = (0, 0)
        elif does[0] == "type":
            self.typed += does[1]
        elif does[0] == "switch":
            self.prefs[does[1]] = not self.prefs[does[1]]
        elif does[0] == "details":
            self.stack.append("details")
            self.at["details"] = (0, 0)
        elif does[0] == "play":
            self.stack.append("player")
            self.film, self.position = "playing", 0
        elif does[0] == "pause":
            self.film = "paused" if self.film == "playing" else "playing"

    def back(self, where, row):
        if self.notice is not None:
            self.notice = None
        elif self.menu is not None:
            self.menu = None
        elif where == "player":
            self.stack.pop()
            self.film = None
        elif len(self.stack) > 1:
            self.stack.pop()
        elif row > 0:
            self.at[where] = (0, PLACES.index(where) if where in PLACES else 0)
        else:
            self.stack = ["home", "outside"]

    # ---- what the probe says ----

    def views(self, under=False):
        """The window in front; or, under a menu, the page as it was left."""
        where, rows, row, column = self.focus()
        if under:
            rows = self.page_rows(self.stack[-1])
            row, column = self.at.get(self.stack[-1], (0, 0))
            row = min(row, len(rows) - 1)
            column = min(column, len(rows[row]) - 1)
        views = [{"in": -1, "type": "DecorView", "box": [0, 0, 1920, 1080], "seen": [0, 0, 1920, 1080],
                  "back": {"kind": "ColorDrawable", "colour": "#FF000000"}}]
        top = 24
        for number, line in enumerate(rows):
            left = 64
            for place, item in enumerate(line):
                box = [left, top, left + item.wide, top + item.tall]
                here = (number, place) == (row, column)
                view = {"in": 0, "type": "TextView", "box": box, "semantic": item.tag, "focusable": True,
                        "clickable": True, "text": item.words, "size": 28, "ink": "#FF0B0D12" if here else "#FFFFFFFF",
                        "weight": 500, "lines": 1, "letters": [20, 46, 40], "wide": 60,
                        "icons": [{"kind": "PreviewIcon", "name": item.icon, "wide": 26, "tall": 26}],
                        "back": {"kind": "GradientDrawable", "colour": "#FFF4F6FB" if here else "#00000000",
                                 "corner": 20}}
                if box[1] < 1080 and box[0] < 1920:
                    view["seen"] = [box[0], box[1], min(1920, box[2]), min(1080, box[3])]
                if item.tag == "search.field":
                    view.update({"type": "KeyboardInput", "typing": True, "focusable": False})
                if here:
                    view["focused"] = True
                views.append(view)
                if item.value in ("True", "False"):
                    views.append({"in": len(views) - 1, "type": "SwitchCompat", "box": box, "seen": box,
                                  "tag": "settings.switch", "checked": item.value == "True"})
                elif item.value:
                    views.append({"in": len(views) - 1, "type": "TextView", "box": box, "seen": box, "text": item.value,
                                  "tag": "settings.value", "size": 28, "ink": "#FFFFFFFF", "weight": 400})
                left += item.wide + 40
            top += rows[number][0].tall + 24
        opened = [view for view in views if re.search(r"tabs?\.0$",
                                                      view.get("semantic", "")) and not view.get("focused")]
        for view in opened:
            view["back"]["colour"] = "#29FFFFFF"
        return views

    def screen(self):
        return {"details": "VideoDetailsActivity", "player": "PlayerActivity", "settings": "SettingsActivity",
                "search": "VideoSearchActivity"}.get(self.stack[-1], "MainActivityLeanback")

    def tree(self):
        self.focus()
        over = self.menu is not None or self.notice is not None
        windows = [{"window": 0, "focused": not over, "views": self.views(over)}]
        if over:
            windows.append({"window": 1, "focused": True, "views": self.views()})
        if self.notice is not None:
            windows[1]["views"][0]["tag"] = "undo.notice"
        return {"screen": self.screen(), "page": self.stack[-1], "windows": windows}

    def ask(self, question, extras):
        """One of the probe's questions; `answers` has a test's own, to put a fault in front of a check."""
        if question in self.answers:
            said = self.answers[question]
            return said(self, extras) if callable(said) else said
        if question == "state":
            where, rows, row, column = self.focus()
            item = rows[row][column]
            return {"screen": self.screen(), "page": self.stack[-1], "uptime": int(self.now * 1000), "windows": 1,
                    "texts": 30, "views": 90, "waiting": 0,
                    "focus": {"type": "TextView", "tag": item.tag, "words": item.words, "says": "",
                              "around": [item.words], "box": "0 0 10 10"}}
        if question == "tree":
            return self.wrote("health-tree.json", self.tree(), windows=1)
        if question == "watched":
            seen = {"seen": [], "frames": 600, "slow": 1, "frozen": 0, "longest_ms": 120}
            return self.wrote("health-watch.json", seen, written=True)
        if question == "carded":
            seen = {"cards": 40, "waits": [{"ms": 90, "page": "movies", "card": "A Film", "filled": True}],
                    "still_grey": [], "most_at_once": 2, "longest_between_looks_ms": 60}
            return self.wrote("health-cards.json", seen, written=True)
        if question == "type":
            self.typed = base64.b64decode(extras["words"]).decode()
            return {"typed": len(self.typed) if self.stack[-1] == "search" else -1}
        if question == "guarded":
            return self.wrote("health-guard.json", {"held": [], "wrong_thread": [], "long_work": []}, written=True)
        if question == "prefs":
            return self.wrote("health-prefs.json", self.prefs, settings=len(self.prefs))
        if question == "findings":
            return self.wrote("health-findings.json", {"findings": []}, count=0)
        if question == "film":
            if not self.film:
                return {"state": "none"}
            return {"state": self.film, "at": self.position, "of": 90000, "buffered": 90000}
        if question == "person":
            return {"id": 5, "done": True, "now": 1, "users": 2}
        if question == "titles":
            films = [{"name": words, "key": words, "resume": self.places.get(words, 0) * 1000, "of": 90000}
                     for words in ("The Copper Orchard", "The Silent Ferry", "The Velvet Orchard", "A Film", "B Film")]
            return self.wrote("health-titles.json", {"films": films, "shows": [], "episodes": [], "unmatched": []},
                              titles=len(films))
        if question == "player":
            return {"state": self.film or "none", "at": self.position, "of": 20000, "wide": 1280, "tall": 720,
                    "decoder": "software", "chosen": {}, "sounds": [{"format": "AAC"}] * 8,
                    "subtitles": [{"format": 1, "disposition": 0x40}] * 5, "chapters": 3}
        if question == "choose":
            if extras["what"] == "place":
                self.position = int(extras["value"])
            return {"done": bool(self.film)}
        if question == "words":
            said = [self.title] if self.stack[-1] == "details" else []
            return {"words": said + [item.words for row in self.rows() for item in row], "waiting": 0}
        if question == "library":
            return {"videos": 75, "matched": 74}
        if question == "recent":
            if not self.running:
                self.running, self.pid = True, self.pid + 1
            self.stack = [one for one in self.stack if one != "outside"] or ["home"]
            return {"tasks": 1}
        if question in ("open", "card"):
            self.stack = ["home", "details"]
            self.menu = None
            self.title = f"The Copper {extras.get('words', '')}"
            self.at["details"] = (0, 0)
            return {"opened": extras.get("words", "")}
        if question == "pref":
            value = extras.get("value")
            self.prefs[extras["name"]] = value == "true" if extras.get("kind") == "switch" else value
            return {"set": True}
        if question == "drawn":
            return {"frames": 10}
        if question == "copies":
            return {"copies": [{"name": "copy", "state": "FINISHED", "done": 10, "size": 10, "file": "/sdcard/copy.mkv",
                                "why": "", "hold": "", "tries": 1, "on_disk": 10}], "scanning": False}
        if question in ("report", "use", "gather", "check", "people", "fill", "result"):
            self.last = question if question != "result" else getattr(self, "last", "none")
            return {"job": self.last, "running": False, "saved": True, "java_kb": 40000, "native_kb": 50000,
                    "tasks": 40, "threads": {"main": 1}, "open": {"pipe": 3}, "folders": {"cache": 100}, "cpu_ms": 100}
        return {"asked": question}

    def wrote(self, name, what, **answer):
        self.files[name] = json.dumps(what, ensure_ascii=False).encode()
        return answer

    # ---- adb ----

    def shell(self, command):
        self.shells.append(command)
        key = re.search(r"input keyevent (?:--longpress )?((?:KEYCODE_\w+ ?)+)", command)
        if key:
            for name in key.group(1).split():
                self.press(name.removeprefix("KEYCODE_"))
            return ""
        asked = re.search(r"--es ask (\w+)(.*)$", command, re.S)
        if asked:
            if not self.running and asked.group(1) != "recent":
                return "Broadcast completed: result=0"
            extras = dict(re.findall(r"--es (\w+) '([^']*)'", asked.group(2)))
            answer = json.dumps(self.ask(asked.group(1), extras), ensure_ascii=False)
            return f'Broadcast completed: result=0, data="{answer}"'
        if "topResumedActivity" in command:
            outside = self.stack[-1] == "outside" or not self.running
            name = "com.android.launcher/.Launcher" if outside else f"app.supernova.player/com.archos.{self.screen()}"
            return f"  topResumedActivity=ActivityRecord{{1 u0 {name} t1}}"
        if command.startswith("am start") and "PlayerActivity" in command:
            self.running, self.film, self.position = True, "playing", 1000
            self.stack = ["home", "player"]
            return "Starting"
        if command.startswith("am start"):
            if not self.running:
                self.running, self.pid, self.stack, self.menu = True, self.pid + 1, ["home"], None
            self.stack = [one for one in self.stack if one != "outside"] or ["home"]
            return "TotalTime: 900"
        if command.startswith("ping "):
            return f"PING {command.split()[5]} (10.0.2.2) 56(84) bytes of data."
        if command.startswith("df "):
            return "/dev/data 9000000 1000000 8000000 12% /data"
        if command.startswith("am kill"):
            # Android ends the process and keeps where it was, to come back to
            self.running, self.film = False, None
            return ""
        if "force-stop" in command or re.search(r"(?<!p)kill", command) or "pm clear" in command:
            self.running, self.film, self.stack, self.menu = False, None, ["home"], None
            return ""
        if command.startswith("pidof"):
            return str(self.pid) if self.running else ""
        for wanted, said in self.answers.items():
            if wanted.startswith("$") and wanted[1:] in command:
                return said(self, command) if callable(said) else said
        return ""

    def picture(self):
        """A black screen, where there is a picture library to paint it with."""
        try:
            from PIL import Image
        except ImportError:
            return b""
        painted = io.BytesIO()
        Image.new("RGB", (1920, 1080)).save(painted, "PNG")
        return painted.getvalue()

    def run(self, command, **options):
        """In the place of subprocess.run: adb is answered here, and nothing else is really run."""
        words = command if isinstance(command, list) else ["sh", str(command)]
        words = [str(word) for word in words]
        said = b""
        if words[0] == "adb":
            if words[1] == "shell":
                said = self.shell(" ".join(words[2:])).encode()
            elif words[1] == "get-state":
                said = b"device"
            elif words[1] == "logcat":
                said = self.log.encode()
            elif words[1] == "exec-out" and "screencap" in " ".join(words):
                said = self.picture()
            elif words[1] == "exec-out":
                named = re.search(r"cat files/(\S+)", words[2])
                said = self.files.get(named.group(1), b"") if named else b""
        elif words[0] in ("ffmpeg", "exiftool"):
            Path(words[-1]).parent.mkdir(parents=True, exist_ok=True)
            Path(words[-1]).write_bytes(b"\x1aE\xdf\xa3 a pretend film" * 10)
        text = options.get("text") or options.get("universal_newlines") or options.get("encoding")
        return subprocess.CompletedProcess(command, 0, said.decode() if text else said, "" if text else b"")

    def patches(self):
        return [mock.patch("subprocess.run", self.run), mock.patch("time.sleep", self.sleep),
                mock.patch("subprocess.Popen", mock.MagicMock()),
                mock.patch("time.time", self.time), mock.patch("time.monotonic", self.time),
                # GitHub keeps nothing here: every check has to do without an earlier run
                mock.patch("kept.artifacts", return_value=[])]


def rehearse(module, bench):
    """Runs one check from start to end against the pretend television."""
    module.run(bench)
    return bench
