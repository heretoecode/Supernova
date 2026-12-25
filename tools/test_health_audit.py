"""0.161.1: the deep audit's emulator tools, their reckoning and their bad network, without an emulator."""
import io
import socket
import sys
import threading
import time
import unittest
import zipfile
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent / "health"))
import cuts  # noqa: E402
import explore  # noqa: E402
import network  # noqa: E402
import poor  # noqa: E402
import remote  # noqa: E402
import soak  # noqa: E402


def one_round(**more):
    flat = {name: 100 for name in soak.MAY_GROW}
    flat.update(more)
    return flat


class SoakTest(unittest.TestCase):
    def test_a_few_rounds_say_nothing(self):
        self.assertEqual({}, soak.grown([one_round()] * 8))

    def test_only_what_grew_after_settling_counts(self):
        rounds = [one_round(tasks=number) for number in (10, 40, 60, 80, 80, 80, 81, 90, 100, 110)]
        more = soak.grown(rounds)
        self.assertEqual(20, more["tasks"])
        self.assertEqual(0, more["files"])

    def test_names_what_there_is_more_of(self):
        before = {"threads": {"pool-#": 2, "Transfers": 1}, "open": {"socket": 1}, "folders": {"files": 5_000_000}}
        after = {"threads": {"pool-#": 9, "Transfers": 1}, "open": {"socket": 2}, "folders": {"files": 9_000_000}}
        self.assertEqual(["threads: pool-# 2 → 9", "folders: files 5000000 → 9000000"],
                         soak.names_that_grew(before, after))

    def test_what_fills_the_diary(self):
        diary = "\n".join(['{"event": "key", "at": 1}'] * 3 + ['{"event": "frames", "drawn": "' + "9" * 4000 + '"}'])
        self.assertEqual([("frames", 1, 4), ("key", 3, 0)], soak.written(diary))


class CutsTest(unittest.TestCase):
    def test_a_page_in_front_is_told_by_itself_and_the_main_one_by_its_name(self):
        details, main = ("VideoDetailsActivity", "a"), ("MainActivityLeanback", "a")
        self.assertTrue(cuts.came_back("Details", details, details, "home", ""))
        self.assertFalse(cuts.came_back("Details", details, main, "home", "home"))
        self.assertTrue(cuts.came_back("Movies", main, main, "movies", "movies"))
        self.assertFalse(cuts.came_back("Movies", main, main, "movies", "home"))


class EveningTest(unittest.TestCase):
    def test_only_what_is_over_the_reports_limit_is_named(self):
        self.assertEqual(["Playing"], poor.walking.heavy({"Home": 262.0, "Playing": 450.4, "Movies": 450.0}))


class PoorTest(unittest.TestCase):
    def test_what_the_player_wrote_down(self):
        diary = '{"event": "stream_reconnect", "result": "ready", "session_id": 7}\nbroken off\n{"event": "key"}'
        self.assertEqual(['{"event": "stream_reconnect", "result": "ready"}'],
                         poor.walking.told(diary, ("stream_", "open_failure")))

    def test_the_whole_diary_is_read_oldest_first(self):
        packed = io.BytesIO()
        with zipfile.ZipFile(packed, "w") as report:
            for name, line in (("events.jsonl", "now"), ("events.jsonl.1", "before\n"), ("events.jsonl.2", "first\n"),
                               ("playback.jsonl", "not this")):
                report.writestr(name, line)
        with zipfile.ZipFile(packed) as report:
            self.assertEqual("first\nbefore\nnow", poor.walking.pages(report))

    def test_the_players_own_lines_of_the_log(self):
        ours = "12-24 20:17:53.417 W/com.archos.mediacenter.video.player.Player( 3567): onError: Error: 1,0"
        androids = "12-24 20:17:53.475 I/PlayerSettingsManager( 1119): getPlayerRepeatMode: no active player"
        self.assertEqual([ours], poor.said(ours + "\n" + androids + "\nanother app"))

    def test_a_film_that_goes_on_moves_in_the_last_half(self):
        playing = [(number, "playing", number, "") for number in range(20)]
        self.assertTrue(poor.moved(playing))
        waiting = playing[:10] + [(number, "waiting for data", 10, "") for number in range(10, 20)]
        self.assertFalse(poor.moved(waiting))


class RemoteTest(unittest.TestCase):
    def said(self, line, ask):
        with mock.patch.object(remote, "shell", return_value=line):
            return ask()

    def test_the_players_state_and_place(self):
        with mock.patch.object(remote, "ask", return_value={"state": "paused", "at": 12500, "of": 90000}):
            self.assertEqual(("paused", 12.5), remote.playing())
        with mock.patch.object(remote, "ask", return_value={"state": "busy"}):
            self.assertEqual(("busy", -1.0), remote.playing())
        with mock.patch.object(remote, "ask", return_value={}):
            self.assertEqual(("no answer", -1.0), remote.playing())

    def test_what_is_in_front(self):
        line = ("  topResumedActivity=ActivityRecord{1f u0 app.supernova.player/"
                "com.archos.mediacenter.video.leanback.MainActivityLeanback t12}")
        self.assertEqual(("app.supernova.player", "MainActivityLeanback"), self.said(line, remote.front))
        own = "  topResumedActivity=ActivityRecord{1f u0 com.google.android.tvlauncher/.MainActivity t1}"
        self.assertEqual(("com.google.android.tvlauncher", "MainActivity"), self.said(own, remote.front))

    def test_a_job_is_not_waited_for_once_the_app_has_gone(self):
        with mock.patch.object(remote, "ask", return_value={}), mock.patch.object(remote.time, "sleep"), \
                mock.patch.object(remote, "alive", side_effect=[["11"], ["11"], ["12"]]):
            self.assertEqual("the app ended while it worked on it", remote.job("fill", limit=5)["failed"])


class ExploreTest(unittest.TestCase):
    def test_a_row_is_told_by_its_tag_and_words(self):
        now = {"focus": {"tag": "", "type": "LinearLayout", "words": "Subtitles · On", "says": ""}}
        self.assertEqual("LinearLayout Subtitles · On", explore.name(explore.spot(now)))
        self.assertEqual("nothing", explore.name(explore.spot({})))

    def test_a_row_stays_itself_when_its_words_change(self):
        self.assertTrue(explore.same(("semantic:settings:preference:sdh", "Subtitles · On"),
                                     ("semantic:settings:preference:sdh", "Subtitles · Off")))
        self.assertTrue(explore.same(("files.row", "Check matches · Last: 17 Nov"),
                                     ("files.row", "Check matches · Checking…")))
        self.assertFalse(explore.same(("files.row", "Check matches · Last: 17 Nov"),
                                      ("files.row.first", "Missing files · None")))
        self.assertFalse(explore.same(("semantic:keyboard:T", "t"), ("semantic:keyboard:R", "r")))
        self.assertFalse(explore.same(("TextView", "Open"), ("TextView", "Remove")))

    def test_a_page_is_told_by_most_of_its_words(self):
        page = ["Files", "Library Care", "Missing files", "To fix", "Check matches"]
        self.assertTrue(explore.stays(page, page[:-1] + ["Checking…"]))
        self.assertFalse(explore.stays(page, ["Files", "Library Care", "Not matched", "Accept all best guesses"]))


class LineTest(unittest.TestCase):
    """A server that answers each word with 200,000 letters, behind a line."""

    def setUp(self):
        self.server = socket.socket()
        self.server.bind(("127.0.0.1", 0))
        self.server.listen(8)
        threading.Thread(target=self.serve, daemon=True).start()
        with socket.socket() as free:
            free.bind(("127.0.0.1", 0))
            port = free.getsockname()[1]
        self.line = network.Line(port, self.server.getsockname()[1])

    def tearDown(self):
        self.line.go()
        self.server.close()

    def serve(self):
        while True:
            try:
                end, _ = self.server.accept()
            except OSError:
                return
            threading.Thread(target=self.answer, args=(end,), daemon=True).start()

    @staticmethod
    def answer(end):
        try:
            while end.recv(100):
                end.sendall(b"x" * 200_000)
        except OSError:
            pass

    def read(self, limit=3.0):
        began, got = time.time(), 0
        with socket.create_connection(("127.0.0.1", self.line.port), timeout=limit) as end:
            end.sendall(b"please")
            while got < 200_000:
                try:
                    piece = end.recv(65536)
                except OSError:
                    break
                if not piece:
                    break
                got += len(piece)
        return got, time.time() - began

    def test_it_can_be_slow_cut_hanging_gone_and_back(self):
        self.assertEqual(200_000, self.read()[0])
        self.line.speed = 400_000
        got, took = self.read()
        self.assertEqual(200_000, got)
        self.assertGreater(took, 0.3)
        self.line.speed = 100_000
        threading.Timer(0.3, self.line.drop).start()
        self.assertLess(self.read()[0], 200_000)
        self.line.speed = 0
        self.line.state = self.line.HANGING
        self.assertEqual(0, self.read(limit=0.7)[0])
        self.line.state = self.line.UP
        self.line.go()
        with self.assertRaises(OSError):
            self.read()
        self.line.back()
        self.assertEqual(200_000, self.read()[0])


if __name__ == "__main__":
    unittest.main()
