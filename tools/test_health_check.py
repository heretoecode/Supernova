"""0.160.3: the emulator check's own reading and reckoning, without an emulator."""
import json
import sys
import tempfile
import unittest
from unittest import mock
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "health"))
import monkey  # noqa: E402
import remote  # noqa: E402
import report  # noqa: E402
import stopped  # noqa: E402
import drawing  # noqa: E402
import walk as walking  # noqa: E402

MEMINFO = """
 App Summary
                       Pss(KB)                        Rss(KB)
           Java Heap:    20480                          30000
         Native Heap:    51200                          60000
            Graphics:    10240                          10240
           TOTAL PSS:   204800            TOTAL RSS:   300000
 Objects
               Views:      321         ViewRootImpl:        1
         AppContexts:        6           Activities:        2
"""
CRASH = """12-22 10:00:01.000  100  100 E AndroidRuntime: FATAL EXCEPTION: main
12-22 10:00:01.000  100  100 E AndroidRuntime: Process: app.supernova.player, PID: 100
12-22 10:00:01.000  100  100 E AndroidRuntime: java.lang.IllegalStateException: made up
12-22 10:00:01.000  100  100 E AndroidRuntime: \tat android.view.View.performClick(View.java:1)
12-22 10:00:01.000  100  100 E AndroidRuntime: \tat com.archos.mediacenter.video.Example.press(Example.java:7)
12-22 10:00:09.000  100  100 E AndroidRuntime: FATAL EXCEPTION: main
12-22 10:00:09.000  100  100 E AndroidRuntime: Process: com.example.other, PID: 200
"""
FREEZE = """12-22 10:00:30.000  1  1 I ActivityManager: long before
12-22 10:00:55.000  1  1 I ActivityTaskManager: MainThread asks for focus
12-22 10:01:00.000  1  1 E ActivityManager: ANR in app.supernova.player (app.supernova.player/.Main)
12-22 10:01:00.000  1  1 E ActivityManager: Reason: Input dispatching timed out
12-22 10:01:01.000  1  1 E ActivityManager: ANR in app.supernova.player (app.supernova.player/.Main)
12-22 10:01:01.000  1  1 E ActivityManager: Reason: Input dispatching timed out
"""
DROPBOX = """Drop box contents: 2 entries

========================================
2026-12-22 10:01:00 data_app_anr (compressed text, 100 bytes)
Process: com.example.other
Load: 1.0 / 1.0 / 1.0
========================================
2026-12-22 10:01:00 data_app_anr (compressed text, 100 bytes)
Process: app.supernova.player
Load: 9.1 / 8.2 / 7.3

"main" prio=5 tid=1 Waiting
  at com.archos.mediacenter.video.Example.wait(Example.java:7)

"RenderThread" daemon prio=7 tid=2 Native
  native: #00 libc.so (ioctl+7)

"other" prio=5 tid=3 Runnable
"""
LEAK = """====================================
2 APPLICATION LEAKS

References underlined with "~~~" are likely causes.

1234 bytes retained by leaking objects
Signature: 0123456789abcdef
┬───
│ GC Root: Global variable in native code
│
├─ com.archos.Example instance
│    ↓ Example.listener
│              ~~~~~~~~
╰→ com.archos.mediacenter.video.PageActivity instance
     Leaking: YES
====================================
0 LIBRARY LEAKS
"""


HANG = """========================================
2026-12-30 23:02:59 data_app_anr (compressed text, 10 bytes)
Process: app.supernova.player

CPU usage from 0ms to 5000ms later:
  180% 4352/app.supernova.player: 170% user + 10% kernel

"main" prio=5 tid=1 Native
  at android.graphics.HardwareRenderer.nSyncAndDrawFrame(Native method)

"RenderThread" daemon prio=7 tid=20 Native
  native: #00 pc 0001 /system/lib64/libhwui.so (drawRenderNode+1)

"Idle" prio=5 tid=21 Waiting
  at java.lang.Object.wait(Native method)

"SupernovaLibraryCopy" prio=5 tid=22 Runnable
  | group="main"
  at com.archos.mediacenter.video.Example.copy(Example.java:9)
"""


class Stopped(unittest.TestCase):
    def test_a_hang_names_the_thread_that_draws_and_what_else_was_at_work(self):
        told = "\n".join("\n".join(block) for block in stopped.screens(HANG))
        self.assertIn("nSyncAndDrawFrame", told)
        self.assertIn("drawRenderNode", told)
        self.assertIn("180% 4352", told)
        self.assertIn("Example.copy", told)
        named = [block[0].split('"')[1] for block in stopped.threads(HANG)]
        self.assertEqual(["RenderThread", "SupernovaLibraryCopy"], named, "a thread at rest says nothing")


class HealthCheckTests(unittest.TestCase):
    def test_the_probes_answer_is_read_from_androids_words(self):
        reply = 'Broadcasting: Intent { }\nBroadcast completed: result=0, data="{"page":"home","focus":{"words":"A"}}"'
        self.assertEqual({"page": "home", "focus": {"words": "A"}}, remote.answered(reply))
        self.assertEqual({}, remote.answered("Broadcast completed: result=1, data=\"failed\""))

    def test_memory_is_read_in_megabytes(self):
        self.assertEqual({"java": 20.0, "native": 50.0, "graphics": 10.0, "total": 200.0, "views": 321,
                          "activities": 2}, remote.parsed_memory(MEMINFO))

    def test_the_same_seed_presses_the_same_buttons(self):
        self.assertEqual(monkey.script(5, 200, 120), monkey.script(5, 200, 120))
        self.assertNotEqual(monkey.script(5, 200, 120), monkey.script(6, 200, 120))
        keys = {line for line in monkey.script(5, 3000, 120).splitlines() if line.startswith("DispatchPress")}
        # Every button of the remote but Home, which leaves Supernova
        pressed = {f"DispatchPress(KEYCODE_{key})" for name, key in remote.KEYS.items() if name != "home"}
        self.assertEqual(pressed, keys)

    def test_only_supernovas_own_crashes_count(self):
        found = monkey.faults(CRASH)
        self.assertEqual(1, len(found))
        self.assertIn("made up", found[0]["what"])
        self.assertIn("Example.press", found[0]["frame"])

    def test_one_freeze_is_counted_once_and_says_where_the_app_stood(self):
        self.assertEqual(["freeze"], [fault["kind"] for fault in monkey.faults(FREEZE)])
        self.assertEqual(["MainThread asks for focus"],
                         [line.split(": ", 1)[1] for line in monkey.before_it(FREEZE)])
        stood = monkey.standing(DROPBOX)
        self.assertEqual(1, len(stood))
        self.assertEqual("Load: 9.1 / 8.2 / 7.3", stood[0]["load"])
        self.assertEqual("at com.archos.mediacenter.video.Example.wait(Example.java:7)", stood[0]["main"][1])
        self.assertEqual(['"RenderThread" daemon prio=7 tid=2 Native', "native: #00 libc.so (ioctl+7)"],
                         stood[0]["drawing"])

    def test_a_kept_page_is_named_with_what_holds_it(self):
        found = report.leaks(LEAK)
        self.assertEqual("com.archos.mediacenter.video.PageActivity", found[0]["held"])
        self.assertEqual(["Example.listener"], found[0]["by"])

    def test_the_report_names_every_problem(self):
        with tempfile.TemporaryDirectory() as folder:
            walk = {"stops": [{"where": "Home", "settled_s": 1, "memory": {"total": 200}}],
                    "problems": [{"where": "Files", "what": "nothing has focus after down"}],
                    "findings": {"findings": [{"times": 3, "kind": "database", "site": "Example.read:9", "page": "home",
                                               "screen": ""}]}}
            (Path(folder) / "walk.json").write_text(json.dumps(walk))
            words = report.report(Path(folder))
        self.assertIn("nothing has focus after down", words)
        self.assertIn("Example.read:9", words)


class DrawingTests(unittest.TestCase):
    """0.162.1 (#340): whether a page draws while nobody presses."""

    def test_androids_own_count_is_read(self):
        self.assertEqual(812, drawing.frames("Total frames rendered: 812"))
        self.assertIsNone(drawing.frames("No process found for: app.supernova.player"))

    def test_only_a_silence_longer_than_android_allows_is_a_freeze(self):
        """#340: the app's own diary says whether its screen's thread answered, whatever became of the question."""
        diary = ("282041 started, process 4702\n417875 no answer for 3085 ms; pages drawn: 312; now at a.b\n"
                 "419014 answered again after 3961 ms; pages drawn: 315\n")
        self.assertEqual([], drawing.silences(diary))
        self.assertEqual([], drawing.silences(""))
        self.assertEqual([9100], drawing.silences(diary + "500000 answered again after 9100 ms; pages drawn: 320\n"))
        self.assertEqual([7000], drawing.silences(diary + "600000 no answer for 7000 ms; pages drawn: 321\n"))

    def test_a_huge_library_is_weighed_without_asking_the_app(self):
        """#340: the next question waited behind the weighing until Android ended the app."""
        asked = []
        with mock.patch.object(remote, "shell", lambda command: asked.append(command) or MEMINFO), \
                mock.patch.object(remote, "from_outside", True):
            remote.memory()
        remote_words = "dumpsys meminfo --local app.supernova.player"
        self.assertEqual([remote_words], asked)


class WalkTests(unittest.TestCase):
    """0.160.5: the third walk gave up on two pages it had only just asked for, while the emulator wrote its memory."""

    def test_the_top_bar_is_given_time_to_arrive(self):
        places = iter(["semantic:topnav.tv", "semantic:topnav.tv", "semantic:topnav.custom"])
        with mock.patch.object(walking, "focus", lambda: next(places)), mock.patch.object(walking.time, "sleep"):
            self.assertTrue(walking.arrived("semantic:topnav.custom"))

    def test_ok_waits_for_the_film_that_was_asked_for(self):
        """0.162.1: on a busy emulator OK came first and opened the film under the remote on Movies instead."""
        pages = iter([("app", "MainActivityLeanback"), ("app", "VideoDetailsActivity"), ("app", "VideoDetailsActivity")])
        titles = iter([["The Silent Almanac", "Play"], ["The Clockwork Orchard", "Play"]])
        # The library is away for a moment while it is read afresh, after a film has been watched
        answers = iter([{"failed": "not in the library"}, {"opened": "The Clockwork Orchard"}])
        with mock.patch.object(walking, "ask", lambda *_, **__: next(answers)), \
                mock.patch.object(walking.time, "sleep"), \
                mock.patch.object(walking, "focus", lambda: "semantic:details.action.play"), \
                mock.patch.object(walking.remote, "front", lambda: next(pages)), \
                mock.patch.object(walking.remote, "words", lambda: (next(titles), 0)):
            self.assertTrue(walking.opened("Orchard"))
        self.assertIsNone(next(pages, None))
        self.assertIsNone(next(titles, None))
        self.assertIsNone(next(answers, None))

    def test_the_walk_waits_until_the_memory_is_written_down(self):
        sizes = iter(["", "0", "900", "5000", "5000"])
        asked = []
        with mock.patch.object(walking, "shell", lambda command: asked.append(command) or next(sizes)), \
                mock.patch.object(walking, "state", lambda: {"focus": "x"}), mock.patch.object(walking.time, "sleep"):
            self.assertTrue(walking.finished("/data/local/tmp/after-01.hprof"))
        self.assertEqual(5, len(asked))

    def test_what_the_app_wrote_down_as_failed_is_told_once_each(self):
        lines = [json.dumps({"event": "backup_auto_failed", "reason": reason, "utc_ms": 1, "app_version": 1617})
                 for reason in ("IOException", "SQLiteException")]
        lines += [json.dumps({"event": "backup_auto_done", "bytes": 5}), "half a li"]
        self.assertEqual(['backup_auto_failed ×2: {"reason": "SQLiteException"}'],
                         walking.failures("\n".join(lines)))


class PicturesTest(unittest.TestCase):
    def test_a_picture_comes_back_from_the_log_as_it_went_in(self):
        import base64
        import pictures
        words = base64.b64encode(bytes(range(256)) * 20).decode()
        half = len(words) // 2
        log = (f"2026-12-22T01:00:00Z PICTURE 03-home 1/2 {words[:half]}\n2026-12-22T01:00:00Z other\n"
               f"2026-12-22T01:00:00Z PICTURE 03-home 2/2 {words[half:]}\n")
        with tempfile.TemporaryDirectory() as folder:
            file = Path(folder) / "log.txt"
            file.write_text(log)
            self.assertEqual(["03-home"], pictures.read(file, Path(folder) / "out"))
            self.assertEqual(bytes(range(256)) * 20, (Path(folder) / "out/03-home.jpg").read_bytes())


if __name__ == "__main__":
    unittest.main()
