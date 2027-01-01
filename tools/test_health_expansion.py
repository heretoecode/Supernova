"""The test expansion's own tests: its plan, its reports, and every check rehearsed on a pretend television."""
import base64
import contextlib
import importlib
import io
import json
import os
import random
import re
import sys
import tempfile
import unittest
import unittest.mock
import zipfile
from pathlib import Path
from urllib.parse import quote

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools/health"))
sys.path.insert(0, str(ROOT / "tools"))
import bench as benches  # noqa: E402
import gather  # noqa: E402
import kept  # noqa: E402
import leaks  # noqa: E402
import library  # noqa: E402
import page  # noqa: E402
import plan  # noqa: E402
import places  # noqa: E402
import remote  # noqa: E402
import servers  # noqa: E402
import settings_list  # noqa: E402
import sheets  # noqa: E402
from pretend_tv import Television  # noqa: E402

BUILT = [check for check in plan.CHECKS.values() if check.built]


class PlanTest(unittest.TestCase):
    def test_all_eighty_checks_are_in_the_plan_and_in_the_checklist(self):
        self.assertEqual(list(range(1, 81)), sorted(plan.CHECKS))
        listed = (ROOT / "docs/testing/TEST_EXPANSION_CHECKLIST.md").read_text()
        for check in plan.CHECKS.values():
            self.assertIn(f"| {check.number} {check.name} | {check.tier} |", listed)

    def test_every_part_is_dealt_once_and_no_job_outlasts_github(self):
        jobs = plan.jobs(plan.CHECKS.values())
        dealt = [part for job in jobs for part in job["checks"].split()]
        self.assertEqual(sorted(part for check in plan.CHECKS.values() for part in plan.parts(check)), sorted(dealt))
        self.assertLessEqual(max(job["limit"] for job in jobs), 350)
        self.assertEqual(len(jobs), len({job["name"] for job in jobs}))

    def test_a_check_that_needs_its_own_machine_shares_none(self):
        for job in plan.jobs(plan.CHECKS.values()):
            numbers = {int(part.partition(":")[0]) for part in job["checks"].split()}
            if any(plan.CHECKS[number].apart for number in numbers):
                self.assertEqual(1, len(numbers), job["name"])

    def test_the_trends_wait_for_the_other_reports(self):
        files = plan.matrix(plan.CHECKS.values())["files"]
        self.assertNotIn("80", " ".join(job["checks"] for job in files).split())


class PageTest(unittest.TestCase):
    def view(self, box, number=0, **more):
        return page.View(dict({"box": box, "seen": box}, **more), number, {})

    def test_the_way_to_a_thing_is_by_row_first(self):
        here = self.view([100, 100, 200, 160])
        self.assertEqual(["down", "right"], page.way(here, self.view([500, 400, 600, 460])))
        self.assertEqual(["left"], page.way(here, self.view([0, 100, 50, 160])))
        self.assertEqual(["up"], page.way(here, self.view([100, 0, 200, 60])))

    def test_an_icon_is_known_through_what_wraps_it(self):
        wrapped = {"kind": "StateIcon", "now": {"kind": "PreviewIcon", "name": "Heart"}}
        self.assertEqual("Heart", page.icon_name(wrapped))
        self.assertIsNone(page.icon_name({"kind": "BitmapDrawable"}))


class GatherTest(unittest.TestCase):
    def report(self, folder, number, findings, part=1, failed=""):
        told = {"check": number, "name": plan.CHECKS[number].name, "seconds": 60, "covered": 3, "skipped": [],
                "measured": {}, "failed": failed, "findings": findings}
        (Path(folder) / f"report-{number:02d}-{part}of2.json").write_text(json.dumps(told))

    def finding(self, key, **more):
        return dict({"key": key, "where": "Home", "what": "a gap", "area": "home", "times": 1, "places": ["Home"],
                     "seed": 1, "serious": False, "emulator": "", "evidence": {}}, **more)

    def test_parts_are_put_together_and_the_same_fault_is_counted_once(self):
        with tempfile.TemporaryDirectory() as folder:
            self.report(folder, 11, [self.finding("a")])
            self.report(folder, 11, [self.finding("a", places=["Movies"]), self.finding("b")], part=2)
            checks = gather.read(folder)
        self.assertEqual(1, len(checks))
        self.assertEqual([2, 1], [found["times"] for found in checks[0]["findings"]])
        self.assertEqual(["Home", "Movies"], checks[0]["findings"][0]["places"])

    def test_new_known_and_gone_are_told_apart(self):
        before = {"checks": [{"check": 11, "findings": [{"key": "a"}, {"key": "old"}]}]}
        checks = [{"check": 11, "failed": [], "findings": [self.finding("a"), self.finding("b")]}]
        self.assertEqual([(11, "old")], gather.compared(checks, before))
        self.assertEqual([False, True], [found["new"] for found in checks[0]["findings"]])

    def test_a_check_that_stopped_halfway_clears_nothing(self):
        before = {"checks": [{"check": 11, "findings": [{"key": "old"}]}]}
        self.assertEqual([], gather.compared([{"check": 11, "failed": ["died"], "findings": []}], before))

    def test_a_machine_that_never_reported_is_named(self):
        self.assertEqual(["11 Focus: 1 of 2 parts reported"],
                         gather.missing([{"check": 11, "parts": 1}], [plan.CHECKS[11]]))

    def test_an_issue_has_what_the_brief_asks_for(self):
        found = self.finding("a", steps=["down", "ok"], check=11, job="supernova-checks-11")
        made = gather.issue(found, "Focus", "0.162.2")
        self.assertIn("health-run", made["labels"])
        self.assertIn("home-details-search", made["labels"])
        self.assertIn("--seed 1 11", made["body"])
        self.assertIn("down → ok", made["body"])

    def test_versions_are_ordered_as_numbers(self):
        self.assertGreater(kept.numbers("0.162.10"), kept.numbers("0.162.9"))


class PiecesTest(unittest.TestCase):
    """The parts of single checks that read something and decide."""

    def test_62_the_apps_own_libraries_are_told_from_androids(self):
        from checks import arm
        maps = ("7a-7b r-xp 0 0 1 /system/lib64/libc.so\n7c-7d r-xp 0 0 1 /data/app/x/lib/arm64/libavos.so\n"
                "7e-7f r-xp 0 0 1 /data/app/x/lib/arm64/libavos.so")
        self.assertEqual(["libavos.so"], arm.loaded(maps))

    def test_1_every_setting_the_code_lists_is_read_with_its_name(self):
        tabs, titles, choices = settings_list.read()
        self.assertEqual(["Playback", "Audio", "Subtitles", "Library", "Services", "System", "About"],
                         [tab["name"] for tab in tabs.values()])
        self.assertGreater(sum(len(tab["rows"]) for tab in tabs.values()), 70)
        self.assertEqual("Font", titles["subtitle_default_font"][0])
        offered = [value for value, _ in settings_list.choices_of("supernova_segment_intro", choices)]
        self.assertLessEqual({"NORMAL", "PROMPT", "AUTO", "SMART"}, set(offered))
        # Written with constants of other classes, its name and its values alike
        evening = settings_list.read('int[] TABS = {0}; TAB_NAMES = {"One"};\n'
                                     'CHOICES.put(Quiet.FROM, halfHours(23, 25));')[2]
        self.assertEqual([("23:00", "23:00"), ("23:30", "23:30"), ("00:00", "00:00"), ("00:30", "00:30")],
                         evening["Quiet.FROM"])
        coming = settings_list.constant("Requests.COMING_DAYS", settings_list.LAYOUT.read_text())
        if coming:
            self.assertEqual(["3", "7", "14", "30"], [value for value, _ in choices[coming]])

    def test_1_pairs_meet_in_far_fewer_rounds_than_all_combinations(self):
        values = {name: [1, 2, 3] for name in "abcdef"}
        rounds = settings_list.pairs(values, random.Random(1))
        self.assertLess(len(rounds), 25)
        met = {(a, one[a], b, one[b]) for one in rounds for a in values for b in values if a < b}
        self.assertEqual(15 * 9, len(met))

    def test_1_what_changed_leaves_out_the_apps_own_notes(self):
        from checks import settings
        self.assertEqual(["sort"], settings.changed({"sort": 1, "last_time": 1}, {"sort": 2, "last_time": 5}))
        self.assertEqual(["a", "e"], settings.few(list("abcde"), 2, random.Random(1)))

    def test_2_the_page_sheets_tables_are_read(self):
        every = sheets.every()
        self.assertTrue({"DETAILS", "FILES", "HOME", "LIBRARY", "PLAYER", "SEARCH", "SETTINGS"} <= set(every))
        self.assertGreater(sum(len(actions) for actions in every.values()), 100)
        self.assertEqual(["Play", "Resume"], sheets.labels("Play / Resume"))
        self.assertEqual([], sheets.labels("OK on a folder"))

    def test_2_an_action_that_leads_elsewhere_is_told_from_one_never_met(self):
        from checks import actions
        table = [("Fix match", "Files › Library Care's Fix match page"), ("Play / Resume", "Preparing playback"),
                 ("Artwork", "Side panel")]
        done = [("Fix match", "MainActivityLeanback", "opened", []), ("Resume 12 min", "PlayerActivity", "opened", [])]
        self.assertEqual([("Fix match", "went elsewhere: MainActivityLeanback, opened"),
                          ("Play / Resume", "went there"), ("Artwork", "not met")], actions.beside(done, table))

    def test_2_novas_screens_are_known(self):
        page_now = page.Page({"windows": [{"focused": True, "views": [
            {"in": -1, "type": "SpeechOrbView", "box": [0, 0, 9, 9], "seen": [0, 0, 9, 9]}]}]})
        self.assertEqual(2, len(places.old_screens(page_now, ("app", "WebViewActivity"))))
        self.assertEqual([], places.old_screens(page.Page({}), ("app", "PlayerActivity")))

    def test_11_a_lost_a_doubled_and_an_unpainted_focus_are_told_apart(self):
        from checks import focus
        white, clear = ({"kind": "GradientDrawable", "colour": colour} for colour in ("#FFF4F6FB", "#00000000"))

        def painted(*buttons):
            views = [{"in": -1, "type": "Decor", "box": [0, 0, 1920, 1080], "seen": [0, 0, 1920, 1080]}]
            for number, (focused, back) in enumerate(buttons):
                box = [100, 100 + number * 100, 400, 166 + number * 100]
                views.append({"in": 0, "type": "Button", "box": box, "seen": box, "focusable": True, "back": back,
                              "focused": focused, "text": f"Button {number}", "semantic": f"b.{number}"})
            return page.Page({"windows": [{"focused": True, "views": views}]})
        self.assertEqual([], focus.slips(painted((True, white), (False, clear)), "down"))
        self.assertEqual("lost", focus.slips(painted((False, clear)), "down")[0][0])
        self.assertEqual("two", focus.slips(painted((True, white), (False, white)), "down")[0][0])
        self.assertEqual("plain", focus.slips(painted((True, clear), (False, clear)), "down")[0][0])

    def test_42_what_is_not_as_it_was_is_told_and_a_closed_menu_is_not(self):
        from checks import ended
        before = {"screen": "MainActivityLeanback", "page": "movies", "focus": "card.1", "film": None}
        self.assertEqual([], ended.differs("Movies", before, dict(before)))
        self.assertEqual(1, len(ended.differs("Movies", before, dict(before, page="home"))))
        self.assertEqual(1, len(ended.differs("Movies", before, dict(before, focus="card.9"))))
        self.assertEqual([], ended.differs("Movies › Sort", before, dict(before, focus="card.9")))

    def test_35_a_secret_is_found_in_every_spelling_and_in_a_zip(self):
        secret = leaks.PLANTED["a password"]
        for way in (secret, secret.upper(), quote("x" + secret),
                    base64.b64encode(b"ab" + secret.encode() + b"c").decode(),
                    secret.encode().hex()):
            self.assertIn("a password", {kind for kind, _ in leaks.inside(b"before " + way.encode() + b" after")}, way)
        self.assertEqual(set(), leaks.inside(b"nothing to see here"))
        packed = io.BytesIO()
        with zipfile.ZipFile(packed, "w") as into:
            into.writestr("events.jsonl", f'{{"why": "{secret}"}}')
        self.assertIn(("a password", "events.jsonl"), leaks.inside(packed.getvalue()))

    def test_52_a_screen_that_stays_is_named_and_the_last_one_of_a_kind_is_not(self):
        from checks import running
        closed = [{"screen": "PlayerActivity", "closed_for_s": 40}] * 3 + [{"screen": "SettingsActivity",
                                                                           "closed_for_s": 40}]
        self.assertEqual({"PlayerActivity": 3}, running.held({"held": closed}))
        self.assertEqual({}, running.held({"held": [dict(one, closed_for_s=2) for one in closed]}))
        line = "com.archos.mediacenter.video.leanback.LibraryMark.with(LibraryMark.java:40)"
        self.assertEqual("LibraryMark.java:40", running.blamed({"stack": ["android.os.X.y(X.java:1)", line]}))

    def test_54_the_rulers_tell_right_from_wrong(self):
        from checks import rules
        self.assertTrue(rules.blue("#FF3D8BFF"))
        for quiet in ("#FFC9D3E6", "#FF9AA4B6", "#FFFFFFFF", "#FFF4F6FB"):
            self.assertFalse(rules.blue(quiet), quiet)

        def cards(*places_and_sizes):
            views = [{"in": -1, "type": "Decor", "box": [0, 0, 1920, 1080], "seen": [0, 0, 1920, 1080]}]
            for left, wide, tall, focused in places_and_sizes:
                box = [left, 700, left + wide, 700 + tall]
                views.append({"in": 0, "type": "Card", "box": box, "seen": box, "focusable": True, "focused": focused})
            return page.Page({"windows": [{"focused": True, "views": views}]})
        fine = rules.row_cards(cards((48, 432, 243, True), (504, 400, 225, False), (944, 400, 225, False)))
        self.assertTrue(fine and all(one[3] for one in fine), fine)
        wrong = rules.row_cards(cards((64, 400, 225, False), (488, 400, 225, False)))
        self.assertEqual(["row cards stand 40 px apart"], [one[0] for one in wrong if not one[3]])

    def test_54_the_ring_is_counted_in_pixels(self):
        from checks import rules
        try:
            from PIL import Image
        except ImportError:
            self.skipTest("no picture library on this machine")
        picture = Image.new("RGB", (60, 10))
        for x in range(20, 24):
            picture.putpixel((x, 5), (255, 255, 255))
        self.assertEqual(4, rules.white_line(picture, (30, 5), (-1, 0)))
        self.assertEqual(0, rules.white_line(picture, (30, 2), (-1, 0)))

    def test_60_untested_code_is_told_by_area(self):
        from checks import coverage
        told = coverage.by_area([(coverage.ROOT + "transfers/CopyMove", 0, 90),
                                 (coverage.ROOT + "player/PlayerActivity", 50, 50)])
        self.assertEqual([("CopyMove", 90)], told["Transfers"]["never"])
        self.assertEqual(50.0, told["Player"]["share"])

    def test_61_slow_cards_are_a_finding_and_one_in_a_hundred_is_not(self):
        from checks import artwork
        waits = [{"ms": 900, "card": "A Film"}]
        limits = artwork.LIMITS["at the owner's pace"]
        self.assertEqual([], artwork.judged({"cards": 200, "waits": waits, "most_at_once": 1}, limits)[0])
        self.assertEqual(1, len(artwork.judged({"cards": 50, "waits": waits, "most_at_once": 1}, limits)[0]))
        self.assertEqual(1, len(artwork.judged({"cards": 50, "waits": [], "most_at_once": 9}, limits)[0]))

    def test_3_a_box_that_moved_and_another_icon_are_told(self):
        from checks import drift
        before = {"settings.tab.0": [64, 116, 200, 66, "Play", 28], "gone": [0, 0, 9, 9, "", 0]}
        now = {"settings.tab.0": [64, 130, 200, 66, "Pause", 28]}
        self.assertEqual([("gone", "has gone"), ("settings.tab.0", "top 116 → 130"),
                          ("settings.tab.0", "its icon was Play and is Pause")], drift.drifted(before, now))
        self.assertEqual([], drift.drifted(now, now))

    def test_3_every_approved_picture_is_there(self):
        from checks import drift
        names = {place.name for place in places.all_places()}
        for name, file in drift.PICTURES.items():
            self.assertIn(name, names)
            self.assertTrue((drift.PROPOSALS / file).exists(), file)

    def test_4_words_never_meant_for_people(self):
        from checks import texts
        for wrong in ("null", "Copied %1$s of %d", "@string/menu_audio", "menu_audio_track", "Fish &amp; Chips",
                      "UnknownHostException: x", "1 films", "3 film", "-1", "CafÃ©"):
            self.assertTrue(texts.wrong_words(wrong), wrong)
        for fine in ("The Paper Lighthouse (1980)", "1 film", "12 films", "2 h 5 min", "S1 E3", "Annulled", "21 shows",
                     "/storage/Movies/a_b_c/qx7 holiday tape 03.mkv", "1.4 of 2.1 GB · 67%", "A 1984 film"):
            self.assertEqual([], texts.wrong_words(fine), fine)

    def test_5_a_menu_with_twin_icons_and_one_without(self):
        from checks import menus
        views = [{"in": -1, "type": "Decor", "box": [0, 0, 400, 400], "seen": [0, 0, 400, 400]}]
        for number, icon in enumerate(["Play", "Play", None]):
            box = [0, number * 74, 400, number * 74 + 74]
            views.append({"in": 0, "type": "Row", "box": box, "seen": box, "focusable": True, "text": f"Row {number}",
                          "semantic": f"semantic:dialog.choice.{number}",
                          "icons": [{"kind": "PreviewIcon", "name": icon}] if icon else []})
        front = page.Page({"windows": [{"focused": True, "views": views}]})
        self.assertEqual(["icon", "alike"], [rule for rule, _ in menus.broken(front)])

    def test_6_what_a_button_may_not_do(self):
        from checks import buttons
        main = (remote.APP, "MainActivityLeanback")
        empty = page.Page({})
        self.assertEqual([], buttons.outcome("menu", main, main, empty, False))
        self.assertEqual("played", buttons.outcome("menu", main, main, empty, True)[0][0])
        self.assertEqual("left",
                         buttons.outcome("menu", main, ("com.android.launcher", "Launcher"), empty, False)[0][0])
        self.assertEqual([], buttons.outcome("back", main, ("com.android.launcher", "Launcher"), empty, False))

    def test_9_what_undo_did_not_bring_back(self):
        from checks import undo
        before = {"words": ["A Film", "3 films"], "library": 75, "matched": 74, "settings": {"a": 1}}
        self.assertEqual([], undo.lost(before, before))
        after = {"words": ["2 films"], "library": 74, "matched": 73, "settings": {"a": 2}}
        self.assertEqual(3, len(undo.lost(before, after)))

    def test_9_an_action_without_a_notice_is_found(self):
        television = Television()
        television.dead = {"notice"}
        found = RehearsalTest().rehearsed_with(9, television)["findings"]
        self.assertTrue(any("no notice" in one["what"] for one in found))

    def test_10_notes_not_on_the_screen_are_told(self):
        from checks import whatsnew
        entry = {"version": "1", "notes": ["## 1", "- The **first** thing", "The second thing"]}
        self.assertEqual(["The second thing"], whatsnew.missing(entry, ["• The first thing."]))
        self.assertEqual(["0.161"], whatsnew.order(["0.162", "0.160", "0.161"]))

    @staticmethod
    def drawn_film(box, lamp, colours=None):
        """The screen with the sample film in this place on it."""
        from PIL import Image, ImageDraw
        import media
        picture = Image.new("RGB", (1920, 1080))
        draw = ImageDraw.Draw(picture)
        left, top, right, bottom = box
        wide, tall = right - left, bottom - top
        draw.rectangle(box, fill=(96, 96, 96))
        places = ((left, top), (right - wide / 4, top), (left, bottom - tall / 4),
                  (right - wide / 4, bottom - tall / 4))
        for (x, y), colour in zip(places, colours or [colour for _, colour in media.CORNERS]):
            draw.rectangle((x, y, x + wide / 4, y + tall / 4), fill=colour)
        x, side = left + wide * (0.5 + (lamp - 2) / 8), wide / 16
        draw.rectangle((x, (top + bottom - side) / 2, x + side, (top + bottom + side) / 2), fill=(255, 255, 255))
        return picture

    def test_15_a_film_is_looked_at(self):
        import cinema
        import media
        from checks import video
        sample = media.Sample("H264", media.H264, size=(1440, 800), aspect=2.4)
        box = cinema.frame(2.4)
        self.assertEqual((0, 140, 1920, 940), box)
        told = {"wide": 1440, "tall": 800}
        first, second = self.drawn_film(box, 0), self.drawn_film(box, 1)
        self.assertEqual([], video.judged(sample, told, first, second, box))
        self.assertEqual(["still"], [key for key, _ in video.judged(sample, told, first, first, box)])
        stretched = self.drawn_film((0, 0, 1920, 1080), 0)
        self.assertIn("shape", [key for key, _ in video.judged(sample, told, stretched, second, box)])
        swapped = self.drawn_film(box, 0, [(0, 0, 255), (0, 255, 0), (255, 0, 0), (0, 255, 255)])
        self.assertIn("colours", [key for key, _ in video.judged(sample, told, swapped, second, box)])

    def test_16_what_androids_meter_says(self):
        from checks import audio
        dump = "  Signal power history:\n 12-31 10:00:00.000: [ -21.3 -20.9 -90.0 ] sum(-20.0)\n\n  other 3.0"
        self.assertEqual(-20.9, audio.loudness(dump))
        self.assertIsNone(audio.loudness("nothing"))
        self.assertTrue(audio.sending("AudioPlaybackConfiguration u/pid:10120/99 usage state:started x", "10120"))
        self.assertFalse(audio.sending("AudioPlaybackConfiguration u/pid:10120/99 usage state:paused x", "10120"))

    def test_17_lines_of_words_are_counted_on_the_picture(self):
        from PIL import Image, ImageDraw
        import cinema
        from checks import subtitles
        picture = Image.new("RGB", (1920, 1080), (16, 20, 24))
        draw = ImageDraw.Draw(picture)
        draw.rectangle((700, 900, 1220, 940), fill=(255, 255, 255))
        draw.rectangle((600, 960, 1320, 1000), fill=(255, 255, 255))
        lines = cinema.lines_of_words(picture)
        self.assertEqual([(900, 940), (960, 1000)], [(top, bottom - 1) for top, bottom, _, _ in lines])
        self.assertEqual("", subtitles.judged(lines, 2, 2, "foot"))
        self.assertIn("2 lines", subtitles.judged(lines, 1, 1, "foot"))
        self.assertIn("not at the top", subtitles.judged(lines, 2, 2, "top"))
        self.assertEqual("nothing is shown", subtitles.judged([], 1, 1, ""))

    def test_17_the_made_blu_ray_subtitles_are_well_formed(self):
        import media
        body = media.pgs([(1, 2, (600, 900, 700, 60))])
        kinds, at = [], 0
        while at < len(body):
            self.assertEqual(b"PG", body[at:at + 2])
            kinds.append(body[at + 10])
            at += 13 + int.from_bytes(body[at + 11:at + 13], "big")
        self.assertEqual([0x16, 0x80, 0x16, 0x17, 0x14, 0x15, 0x80, 0x16, 0x17, 0x80], kinds)

    def test_19_a_run_of_presses_goes_as_far_as_the_app_says(self):
        from checks import seeking
        self.assertEqual([10, 30, 60, 120, 300, 420], [seeking.steps(n) for n in (1, 3, 4, 6, 9, 10)])

    def test_20_a_lost_place_is_told_from_a_kept_one(self):
        from checks import resume
        self.assertEqual("", resume.judged(50, 48, 3))
        self.assertIn("no place is kept", resume.judged(50, 0, 3))
        self.assertIn("20 s are lost", resume.judged(50, 30, 12))
        self.assertIn("further on", resume.judged(50, 70, 3))
        self.assertEqual("", resume.judged(50, 45, 4, resume.EARLIER))

    def test_25_a_scan_is_judged_file_by_file(self):
        from checks import scanning
        files = {"a/One.mkv": ("", "films", None, None), "a/Two.mkv": ("", "films", None, None),
                 "b/S01E02.mkv": ("", "episodes", 1, 2)}
        found = {"a/One.mkv": [("films", {"files": 2})], "b/S01E02.mkv": [("episodes", {"season": 1, "episode": 2})]}
        self.assertEqual([], scanning.judged(files, found))
        found["a/One.mkv"] = [("films", {"files": 1})] * 2
        found["b/S01E02.mkv"] = [("unmatched", {})]
        found["c/gone.mkv"] = [("films", {})]
        self.assertEqual(["a/One.mkv", "a/Two.mkv", "b/S01E02.mkv", "c/gone.mkv"],
                         [file for file, _ in scanning.judged(files, found)])

    def test_29_who_sees_what(self):
        from checks import people
        owned = {"Nobody's": set(), "Ada's": {2}, "Both": {2, 3}}
        self.assertEqual((["Ada's"], []), people.judged({"Nobody's", "Ada's", "Both"}, owned, 3, 9))
        self.assertEqual(([], ["Nobody's"]), people.judged({"Both"}, owned, 3, 9))
        self.assertEqual(([], []), people.judged(set(owned), owned, 9, 9))

    def test_34_what_lies_on_the_disk(self):
        from checks import passwords
        sealed = [("smbj://10.0.2.2:1445/films/", "robot", "k1:AbC=", "")]
        self.assertEqual("", passwords.judged(sealed, True, "secret"))
        self.assertEqual("", passwords.judged([], False, "secret"))
        self.assertIn("still kept", passwords.judged(sealed, False, "secret"))
        self.assertIn("to be read", passwords.judged([("smbj://a/", "robot", "secret", "")], True, "secret"))
        self.assertIn("isn't sealed", passwords.judged([("smbj://a/", "robot", "c2Vj", "")], True, "secret"))

    def test_36_a_restore_is_compared_piece_by_piece(self):
        from checks import backups
        before = {"places": {"/a.mkv": 40000}, "watched": ["/b.mkv"], "settings": {"one": True}}
        self.assertEqual([], backups.lost(before, {"places": {"/a.mkv": 40900}, "watched": ["/b.mkv"],
                                                   "settings": {"one": True, "two": 2}}))
        after = {"places": {}, "watched": [], "settings": {"one": False}}
        self.assertEqual(3, len(backups.lost(before, after)))
        self.assertEqual(5, len(set(backups.broken(backups.OLD.read_bytes()).values())))

    def test_37_the_film_after_the_climb(self):
        from checks import databases
        self.assertEqual("", databases.judged({"version": 67, "rows": 1, "place": 4444}, 67))
        self.assertIn("place was", databases.judged({"version": 67, "rows": 1, "place": 0}, 67))
        self.assertIn("0 times", databases.judged({"version": 67, "rows": 0}, 67))

    def test_44_two_clocks_are_compared_round_midnight(self):
        from checks import clocks
        self.assertEqual(1, clocks.apart("0:00", "23:59"))
        self.assertEqual(0, clocks.apart("9:15", "21:15"))
        self.assertEqual(60, clocks.apart("2:10", "3:10"))

    def test_55_what_an_upgrade_lost(self):
        import sqlite3
        from checks import installing
        before = {"rows": {"files": 75, "tags": None}, "settings": {f"pref_{n}": "1" for n in range(5)}}
        self.assertEqual([], installing.judged(before, before))
        after = {"rows": {"files": 70, "tags": 0}, "settings": {}}
        self.assertEqual(2, len(installing.judged(before, after)))
        with tempfile.TemporaryDirectory() as folder:
            file = Path(folder) / "rows.db"
            with contextlib.closing(sqlite3.connect(file)) as made:
                made.execute("CREATE TABLE files (a)")
                made.execute("INSERT INTO files VALUES (1)")
                made.commit()
            self.assertEqual({"files": 1, "tags": None}, installing.counts(file, ("files", "tags")))

    def test_12_the_way_out(self):
        from checks import back
        home, menu, bar = ("Main", 1, "home", "card", ()), ("Main", 2, "home", "row", ()), ("Main", 1, "home", "bar",
                                                                                            ())
        self.assertEqual("", back.judged([menu, home, bar]))
        self.assertIn("did nothing", back.judged([menu, home, home]))
        self.assertIn("came round", back.judged([home, menu, home]))

    def test_14_a_screen_that_opened_twice(self):
        from checks import rapid
        self.assertEqual([], rapid.twice(["Main"], ["Details", "Main"]))
        self.assertEqual(["Details"], rapid.twice(["Main"], ["Details", "Details", "Main"]))
        self.assertEqual([], rapid.twice(["Details", "Main"], ["Details", "Details", "Main"]))

    def test_18_every_kind_of_spoiled_film(self):
        from checks import badfiles
        good = b"\x1a\x45\xdf\xa3" + bytes(40) + b"\x18\x53\x80\x67" + bytes(8) + b"rest" * 900
        moved = b"ftyp" * 8 + bytes(5000) + b"size" + b"moov" + bytes(100)
        files = badfiles.spoiled(good, moved)
        self.assertEqual(len(good), len(files["A hundred gigabytes.mkv"]))
        self.assertEqual(100 << 30, int.from_bytes(files["A hundred gigabytes.mkv"][49:56], "big"))
        self.assertNotIn(b"moov", files["Contents missing.mp4"])
        self.assertNotEqual(good, files["With holes.mkv"][:len(good) - 1])

    def test_27_what_a_person_sorts_by(self):
        from checks import sorting
        names = [name for name, _ in sorting.HARD]
        self.assertEqual(names, sorted(names, key=sorting.human))
        known = {name: {"name": name, "of": at} for at, name in enumerate("abcd")}
        by = sorting.BY["Running time"]
        self.assertIsNone(sorting.out_of_order("abcd", known, by))
        self.assertIsNone(sorting.out_of_order("dcba", known, by))
        self.assertEqual(("c", "b"), sorting.out_of_order("acbd", known, by))
        self.assertEqual(2004, sorting.released({"released": "2004-05-06"}))
        self.assertEqual(1999, sorting.released({"file": "/a/Film (1999).mkv"}))
        self.assertIsNone(sorting.released({}))

    def test_28_the_three_states(self):
        from checks import watched
        self.assertEqual(["watched", "started", "not started"],
                         [watched.state(one) for one in ({"watched": True}, {"resume": 5}, {"resume": 0})])

    def test_30_the_words_typed_are_no_answer(self):
        from checks import searching
        self.assertNotIn("orchard", searching.answers(["Orchard", "q"], "orchard "))
        self.assertIn("orchard", searching.answers(["orchard", "The Copper Orchard"], "orchard"))

    def test_40_holes_by_all_their_names(self):
        holes = importlib.import_module("checks.holes")
        query = {"package": {"name": "a:b"}, "version": "1"}
        hole = {"id": "GHSA-1", "aliases": ["CVE-1"], "summary": "Bad", "affected": [
            {"package": {"name": "a:b"}, "ranges": [{"events": [{"introduced": "0"}, {"fixed": "1.2"}]}]},
            {"package": {"name": "a:other"}, "ranges": [{"events": [{"fixed": "9"}]}]}]}
        told = holes.told(hole, query)
        self.assertEqual(["1.2"], told["fixed"])
        again = dict(told, id="CVE-1", also=["GHSA-1"])
        gone = dict(told, id="CVE-2", also=[], withdrawn=True)
        self.assertEqual(1, len(holes.once([told, again, gone])))
        self.assertIn("org.jupnp:org.jupnp 3.0.6", [name for name, _ in holes.libraries()])

    def test_40_licences(self):
        holes = importlib.import_module("checks.holes")
        listed = [{"coordinate": "a:b:1", "licence": "Apache-2.0 OR EPL-1.0"},
                  {"coordinate": "c:d:1", "licence": "Odd-1"}]
        catalogue = [{"name": "zlib", "version": "v1", "licence": "Zlib", "text_asset": "z"}]
        engine = [{"name": "zlib", "tag": "v2"}, {"name": "lost", "tag": "v1"}]
        wrong = dict(holes.licence_faults(listed, catalogue, engine, lambda _: "x" * 500))
        self.assertEqual({"c:d:1", "zlib", "lost"}, set(wrong))

    def test_41_and_77_read_the_manifest(self):
        apk = importlib.import_module("apk")
        name = "    A: http://schemas.android.com/apk/res/android:"
        tree = "\n".join(["E: manifest (line=2)", "  E: uses-permission (line=3)",
                          name + 'name(0x01010003)="a.CAMERA" (Raw: "a")',
                          "  E: application (line=4)", name + "debuggable(0x0101000f)=true", "  E: activity (line=5)",
                          name + 'name(0x01010003)="a.Open"', name + "exported(0x01010010)=true"])
        new = dict(apk.manifest(tree), files={"lib/x.so": 1}, parts={"code": 4096}, size=9)
        self.assertEqual({"debuggable": "true"}, new["switches"])
        old = {"permissions": set(), "features": set(), "components": {}, "sdk": {}, "files": {}, "parts": {},
               "size": 9}
        changes = importlib.import_module("checks.apk_changes").compared(new, old)
        self.assertEqual(["a.CAMERA"], changes["permissions asked for"])
        self.assertEqual(["activity a.Open"], changes["newly open to other apps"])
        self.assertEqual({"code": 4}, changes["KB more, by part"])

    def test_41_old_names_and_creep(self):
        itself = importlib.import_module("checks.apk")
        self.assertEqual({"a": "Nova sponsor"},
                         itself.leftovers({"a": "Nova sponsor", "b": "A fork of NOVA", "c": "Innovation"}))
        self.assertIn("20 %", itself.grown([("3", 120), ("2", 110), ("1", 100)]))
        self.assertEqual("", itself.grown([("3", 105), ("2", 110), ("1", 100)]))

    def test_58_faults_only_where_tests_go(self):
        mutation = importlib.import_module("checks.mutation")
        text = 'int a() {\n    if (b == c)\n        return 1 + 1;\n    // d == e\n    log("f == g");\n}'
        self.assertEqual([(2, " == ", " != ")], mutation.places(text, {2, 4, 5}))
        self.assertIn("if (b != c)", mutation.changed(text, (2, " == ", " != ")))

    def test_59_wobbly_is_not_broken(self):
        wobbly = importlib.import_module("checks.wobbly")
        rounds = [{"a": "", "b": "x", "c": ""}, {"a": "", "b": "x", "c": "y"}]
        self.assertEqual({"c": ["", "y"]}, wobbly.wobbled(rounds))

    def test_73_every_reader_is_there(self):
        fuzzing = importlib.import_module("checks.fuzzing")
        source = Path(__file__).resolve().parents[1] / "src/main/java"
        for reader in fuzzing.readers():
            file = source / (reader["class"].replace(".", "/") + ".java")
            # The libraries' own are not in this checkout
            if file.exists():
                self.assertIn(reader["method"] + "(", file.read_text(), reader["name"])

    def test_74_judges_a_name(self):
        names = importlib.import_module("checks.names")
        film = ("way", "/a", "film", "Été & Kettle", 2001, None, None)
        self.assertEqual("", names.judged(film, {"kind": "film", "title": "Ete and Kettle", "year": "2001"}))
        self.assertIn("year", names.judged(film, {"kind": "film", "title": "Ete Kettle", "year": None}))
        self.assertIn("an episode", names.judged(film, {"kind": "episode", "title": "Ete"}))
        told = names.told_of([("w", "A", "a", "x"), ("w", "B", "b", "x"), ("v", "A", "c", "x")], {"w": 3, "v": 9})
        self.assertEqual(["name|w", "name|A"], [one[0] for one in told])

    def test_75_what_is_put_together_is_used(self):
        leftovers = importlib.import_module("checks.leftovers")
        self.assertEqual({"string audio_5_1"},
                         leftovers.put_together(["string audio_5_1", "string lone"], ['get("audio_" + a)']))
        code = {Path("A.java"): "class A\n{\n    void used()\n    {\n    }\n\n    void lone()\n    {\n    }\n}"}
        used = leftovers.words([*code.values(), "used"])
        self.assertEqual(["A.lone"], leftovers.unused_methods(code, used))

    def test_76_a_key_is_told_without_itself(self):
        scanners = importlib.import_module("checks.scanners")
        key = "AIza" + "x" * 35
        self.assertEqual([("a.java:2", "a Google key")], scanners.secrets({"a.java": "\n" + key}))

    def test_78_what_differs_between_two_builds(self):
        repeatable = importlib.import_module("checks.repeatable")
        first, second = {"a": ("1", 0), "b": ("2", 1), "c": ("3", 2)}, {"a": ("1", 0), "b": ("9", 1), "d": ("3", 2)}
        self.assertEqual({"only in the first": ["c"], "only in the second": ["d"], "not the same inside": ["b"]},
                         repeatable.differences(first, second))

    def test_79_the_newest_that_is_not_a_preview(self):
        updates = importlib.import_module("checks.updates")
        self.assertEqual("1.3", updates.newest("1.2", ["1.1", "1.3", "2.0-beta1", "20040616"]))
        self.assertEqual("", updates.newest("1.2", ["1.2", "1.1"]))
        self.assertEqual(["VER-2-16-0"], updates.like("VER-2-15-0", ["VER-2-16-0", "VER-2-16-0-docs", "v3"]))

    def test_80_slow_creep(self):
        trends = importlib.import_module("checks.trends")
        self.assertTrue(trends.creeping([("1", 300), ("2", 400), ("3", 390), ("4", 500), ("5", 600)], "ms"))
        self.assertFalse(trends.creeping([("1", 600), ("2", 300), ("3", 650), ("4", 300), ("5", 610)], "ms"))
        self.assertFalse(trends.creeping([("1", 10), ("2", 20), ("3", 30), ("4", 40)], "ms"))

    def test_24_46_48_51_what_grows_moves_or_slows(self):
        from checks import marathon, month, restarted, screens
        flat = [(at, 100 + at % 3) for at in range(40)]
        self.assertLess(marathon.grew(flat), 3)
        self.assertGreater(marathon.grew([(at, 100 + 4 * at) for at in range(40)]), 60)
        self.assertEqual(marathon.grew(flat[:3]), 0)
        self.assertEqual(screens.moved({"a": (0, 0, 10, 10), "b": (5, 5, 9, 9)},
                                       {"a": (0, 40, 10, 50), "b": (5, 5, 9, 9)}),
                         [("a", 40)])
        told = ("JOB SCHEDULER\n  JOB #u0a1/7: 1 app.supernova.player/com.archos.video.NetworkRefreshJob\n"
                "    PERIODIC: interval=+1d6h30m0s0ms flex\n"
                "  JOB #u0a1/8: 2 app.supernova.player/androidx.work.JobOne\n"
                "  JOB #u0a2/9: 3 com.other/.Thing\n")
        self.assertEqual(restarted.planned(told), [("NetworkRefreshJob", 1830), ("JobOne", None)])
        steady = [{"opens_ms": 900, "folders": {"files": 1024 * 20}} for _ in range(30)]
        self.assertEqual(month.slower(steady, "opens_ms"), 1)
        self.assertEqual(month.growth(steady, "files"), (0, False))
        worse = [{"opens_ms": 900 + 40 * at, "folders": {"files": (20 * at) << 20}} for at in range(30)]
        self.assertGreater(month.slower(worse, "opens_ms"), 1.35)
        self.assertEqual(month.growth(worse, "files"), (580, True))

    def test_53_contrast_and_what_is_read_aloud(self):
        from PIL import Image, ImageDraw
        from checks import access
        self.assertEqual(access.contrast((0, 0, 0), (255, 255, 255)), 21)
        self.assertEqual(access.contrast((119, 119, 119), (255, 255, 255)), 4.48)
        piece = Image.new("RGB", (100, 40), (0, 0, 0))
        ImageDraw.Draw(piece).rectangle((10, 10, 40, 30), fill=(90, 90, 90))
        self.assertLess(access.measured(piece), 4.5)
        ImageDraw.Draw(piece).rectangle((10, 10, 40, 30), fill=(255, 255, 255))
        self.assertGreater(access.measured(piece), 20)
        self.assertEqual(access.unclear("Play"), "")
        for wrong in ("", "settings_gear_rest", "Play button", "···"):
            self.assertTrue(access.unclear(wrong), wrong)

    def test_57_the_address_the_television_is_told(self):
        from checks import television
        self.assertIn("VideoSearchProvider", television.Television.declared())

    def test_64_pretend_devices(self):
        from checks import inputs
        told = inputs.device("controller", inputs.PAD)
        self.assertEqual(told["command"], "register")
        self.assertIn(inputs.PAD["a"], told["configuration"][1]["data"])
        pad = inputs.controller()
        self.assertEqual(pad["configuration"][2]["data"], [one["code"] for one in pad["abs_info"]])
        self.assertEqual([step["events"][:3] for step in inputs.on_pad("down") if "events" in step],
                         [[3, 17, 1], [3, 17, 0]])
        downs = [step for step in inputs.pressing([304, 305]) if step["command"] == "inject"]
        self.assertEqual([step["events"][:3] for step in downs], [[1, 304, 1], [1, 304, 0], [1, 305, 1], [1, 305, 0]])

    def test_68_what_a_report_may_not_hold(self):
        from checks import diagnostics

        def packed(**files):
            data = io.BytesIO()
            with zipfile.ZipFile(data, "w") as made:
                for name, text in files.items():
                    made.writestr(name, text)
            return data.getvalue()
        self.assertEqual(diagnostics.private(packed(log="Android 14, 3 films, 10:42, version 1.2.3.4")), set())
        told = diagnostics.private(packed(log="by someone.made.up@mail.example.com", net="smb://a:b@192.168.1.4/films"))
        self.assertEqual({what for what, _ in told},
                         {"an e-mail address", "an address inside a home", "a login in an address"})
        self.assertEqual(diagnostics.private(b"no zip"), {("no sound zip", "")})
        self.assertEqual(diagnostics.empty(packed(log="", other="a")), ["log"])

    def test_69_what_would_burn_in(self):
        from checks import screensaver
        moving = [[(spot * 7 + at * 50) % 256 for spot in range(100)] for at in range(8)]
        self.assertEqual(screensaver.still(moving), 0)
        for picture in moving:
            picture[3:9] = [200] * 6
        self.assertEqual(screensaver.still(moving), 6)
        self.assertEqual(screensaver.still([[0] * 100] * 8), 0, "a black spot burns nothing")

    def test_70_one_and_many(self):
        from checks import grammar
        for right in ("1 episode", "2 episodes · 1 season", "1 h 2 min", "The 1st of 21 films", "Up to date"):
            self.assertEqual(grammar.odd(right), [], right)
        for wrong in ("1 episodes", "3 film", "0 minutes ago", "2 films ()", "2016 · · Drama", "the the end",
                      "a episode"):
            self.assertTrue(grammar.odd(wrong), wrong)
        self.assertEqual(len(grammar.ways(["Added 21 December 2026", "21 Dec 2026", "2026-12-21"])), 3)
        self.assertEqual(len(grammar.ways(["21 May 2026", "3 May 2026"])), 0, "May is both long and short")
        with tempfile.TemporaryDirectory() as folder:
            Path(folder, "strings.xml").write_text(
                '<resources><plurals name="a"><item quantity="other">%d files</item></plurals><plurals name="b">'
                '<item quantity="one">%d file</item><item quantity="other">%d files</item></plurals></resources>')
            self.assertEqual([name for name, _ in grammar.forms(Path(folder))], ["a"])

    def test_62_where_the_threads_wait(self):
        import cinema
        told = """
----- pid 21 at 2027-01-01 -----

"player" sysTid=21
    #00 pc 1 libc.so (read)

"idle" sysTid=22
    #00 pc 1 libc.so (wait)

"codec" sysTid=23
    #00 pc 1 libavos.so (decode)
"""
        self.assertEqual([one[0].split('"')[1] for one in cinema.stacks(told)], ["player", "codec"])

    def test_71_halves(self):
        from checks import undo_killed
        before = {"library": 75, "matched": 70, "settings": {"a": 1, "b": 2}}
        done = {"library": 74, "matched": 69, "settings": {"a": 1, "b": 3}}
        self.assertEqual(undo_killed.halves(before, done, before), [])
        self.assertEqual(undo_killed.halves(before, done, done), [])
        half = {"library": 74, "matched": 69, "settings": {"a": 1, "b": 2}}
        self.assertEqual(undo_killed.halves(before, done, half),
                         ["one part of it is done and another isn't; done: library, matched; not done: b"])
        self.assertTrue(undo_killed.halves(before, done, {**done, "library": 60}))
        self.assertTrue(undo_killed.halves(before, done, {**done, "settings": {"a": 5, "b": 3}}))

    def test_47_what_android_complains_of(self):
        from checks import versions
        log = ("01-01 10:00:00.1 1 1 W Activity: app.supernova.player not allowed to start 12\n"
               "01-01 10:00:01.1 1 1 W Activity: app.supernova.player not allowed to start 13\n"
               "01-01 10:00:02.1 1 1 W Activity: com.other not allowed\n")
        self.assertEqual(len(versions.complaints(log)), 1)

    def test_26_56_66_67_the_pretend_services(self):
        import pretend
        world = pretend.World()
        status, kind, body = pretend.answer(world, "tmdb", "GET", "/3/search/movie", {"query": ["A Kettle"]}, {}, {})
        self.assertEqual((status, json.loads(body)["results"][0]["title"]), (200, "A Kettle"))
        self.assertEqual(json.loads(pretend.answer(world, "tmdb", "GET", "/3/tv/9/season/2", {}, {}, {})[2])
                         ["episodes"][0]["season_number"], 2)
        signed = {"Authorization": "Bearer " + pretend.TOKEN}
        activities = ("trakt", "GET", "/sync/last_activities", {}, {})
        self.assertEqual(pretend.answer(world, *activities, {})[0], 401)
        self.assertEqual(pretend.answer(world, *activities, signed)[0], 200)
        world.trakt["expired"] = True
        self.assertEqual(pretend.answer(world, *activities, signed)[0], 401)
        self.assertEqual(pretend.answer(world, "trakt", "POST", "/oauth/token", {}, {}, {})[0], 200)
        self.assertEqual(pretend.answer(world, *activities, signed)[0], 200, "renewed")
        pretend.answer(world, "trakt", "POST", "/sync/history", {}, {"movies": [{"ids": {"tmdb": 7}}]}, signed)
        self.assertEqual(world.trakt["sent"][0]["what"], [("movie", 7)])
        self.assertIsNone(pretend.spoiled("drop", 200, "application/json", b"{}"))
        self.assertEqual(pretend.spoiled("busy", 200, "application/json", b"{}")[0], 429)
        with self.assertRaises(ValueError):
            json.loads(pretend.spoiled("nonsense", 200, "application/json", b"{}")[2])

    def test_66_the_pretend_name_server(self):
        import pretend
        asked = (b"\0\1\1\0\0\1\0\0\0\0\0\0\3api\5trakt\2tv\0", b"\0\1")
        question, newer = asked[0] + b"\0\1" + asked[1], asked[0] + b"\0\x1c" + asked[1]
        self.assertEqual(pretend.asked_name(question)[:2], ("api.trakt.tv", 1))
        self.assertTrue(pretend.named(question, "fine").endswith(b"\x0a\0\2\2"))
        self.assertEqual(pretend.named(question, "unknown")[3] & 15, 3)
        self.assertIsNone(pretend.named(question, "silent"))
        self.assertEqual(pretend.named(question, "six")[6:8], b"\0\0")
        self.assertEqual(pretend.named(newer, "six")[6:8], b"\0\1")
        from checks import addresses
        self.assertEqual(addresses.found_names(pretend.named(question, "fine")), [("api.trakt.tv", "10.0.2.2")])

    def test_39_a_record_of_the_network(self):
        import socket
        import struct
        from checks import addresses

        def packet(there, port, carried, kind=6, source=40000):
            if kind == 6:
                body = struct.pack(">HHIIBBHHH", source, port, 1, 1, 5 << 4, 24, 999, 0, 0) + carried
            else:
                body = struct.pack(">HHHH", source, port, 8 + len(carried), 0) + carried
            head = struct.pack(">BBHHHBBH4s4s", 0x45, 0, 20 + len(body), 0, 0, 64, kind, 0,
                               socket.inet_aton("10.0.2.15"), socket.inet_aton(there))
            frame = b"\0" * 12 + b"\x08\0" + head + body
            return struct.pack("<IIII", 1, 0, len(frame), len(frame)) + frame
        name = b"api.trakt.tv"
        hello = b"\3\3" + b"r" * 32 + b"\0" + b"\0\2\x13\1" + b"\1\0"
        named = struct.pack(">HHHBH", 0, len(name) + 5, len(name) + 3, 0, len(name)) + name
        hello += struct.pack(">H", len(named)) + named
        hello = b"\x16\3\1" + struct.pack(">H", len(hello) + 4) + b"\1\0" + struct.pack(">H", len(hello)) + hello
        self.assertEqual(addresses.greeted(hello), "api.trakt.tv")
        record = (b"\xd4\xc3\xb2\xa1" + b"\0" * 20 + packet("1.2.3.4", 443, hello)
                  + packet("5.6.7.8", 80, b"GET /films?api_key=made-up HTTP/1.1"))
        names, lines = addresses.read(record)
        self.assertEqual(names, {"1.2.3.4": {"api.trakt.tv"}})
        self.assertEqual(lines[("1.2.3.4", 443)], "protected")
        self.assertTrue(lines[("5.6.7.8", 80)].startswith(b"GET"))
        table = ("  0: 0F02000A:9C40 04030201:01BB 01 0:0 00:0 0 10123 0 1\n"
                 "  1: 0F02000A:9C41 08070605:0050 01 0:0 00:0 0 10999 0 1\n")
        self.assertEqual(addresses.lines_of(table, 10123), {("1.2.3.4", 443)})
        with tempfile.TemporaryDirectory() as folder:
            report = benches.Report(folder, 39, "addresses")
            report.find = lambda where, what, **more: report.findings.append((where, what))
            with contextlib.redirect_stdout(io.StringIO()):
                addresses.judge(report, {("1.2.3.4", 443), ("5.6.7.8", 80), ("10.0.2.2", 445)}, names, lines)
            self.assertEqual([where for where, _ in report.findings], ["5.6.7.8, port 80"] * 3)

    def test_56_how_the_services_are_asked(self):
        from checks import services
        one = {"service": "tmdb", "host": "api.themoviedb.org", "address": "/3/movie/1?api_key=x", "method": "GET",
               "secure": True, "at": 0.0}
        self.assertEqual(services.unsafe([one]), [], "TMDB takes its key no other way")
        self.assertEqual(len(services.unsafe([{**one, "secure": False}, {**one, "address": "/a?access_token=b"}])), 2)
        self.assertEqual(services.too_often([one] * 5), [])
        self.assertEqual(len(services.too_often([{**one, "address": f"/{at}", "at": at / 10} for at in range(300)])), 1)
        self.assertEqual(len(services.too_often([{**one, "at": at * 90.0} for at in range(20)])), 1)

    def test_errors_that_android_swallows_are_told(self):
        start = "01-01 01:59:56.851  5289  5302 W Binder  : "
        log = "\n".join([start + "Caught a RuntimeException from the binder stub implementation.",
                         start + "java.lang.SecurityException: Permission Denial: reading",
                         "01-01 01:59:56.851  5289  5300 W Binder  : \tat com.archos.Other.one(Other.java:1)",
                         start + "\tat android.content.ContentProvider.query(ContentProvider.java:253)",
                         start + "\tat com.archos.mediascraper.Service.count(Service.java:988)"])
        told = benches.swallowed(log)
        self.assertEqual([("com.archos.mediascraper.Service.count(Service.java:988)", "java.lang.SecurityException")],
                         [one[:2] for one in told])
        self.assertEqual([], benches.swallowed(log.replace("com.archos", "com.other")), "another app's")

    def test_the_films_that_checks_ask_for_are_in_the_made_up_library(self):
        known = library.films()
        pair = re.compile(r"(?:" + "|".join(library.FIRST) + r") (?:" + "|".join(library.SECOND) + r")\b")
        for file in sorted((ROOT / "tools" / "health" / "checks").glob("*.py")):
            if file.name in ("names.py", "fuzzing.py"):
                continue
            words = file.read_text()
            asked = pair.findall(words)
            asked += re.findall(r'(?:bench\.film\(|\btour\("[^"]*", |\bsample\(\[)"([^"]+)"', words)
            for name in asked:
                self.assertTrue(any(name in film for film in known) or "Kettle and Quill" in name, (file.name, name))

    def test_the_page_in_front_is_read_on_android_11_too(self):
        import remote
        for line in ("  topResumedActivity=ActivityRecord{1 u0 app.supernova.player/com.archos.PlayerActivity t7}",
                     "    mResumedActivity: ActivityRecord{1 u0 app.supernova.player/com.archos.PlayerActivity t7}"):
            with unittest.mock.patch.object(remote, "shell", lambda command, line=line: line):
                self.assertEqual(("app.supernova.player", "PlayerActivity"), remote.front())

    def test_a_run_said_aloud_is_heard_whole(self):
        import aloud
        data = random.Random(4).randbytes(20_000)
        lines = ["2027-01-01T00:00:00Z " + line for line in aloud.packed("supernova-checks-1/01/finding-00.png.jpg",
                                                                         data)]
        self.assertGreater(len(lines), 2)
        self.assertEqual(aloud.heard("\n".join(["noise", *lines])), {"supernova-checks-1/01/finding-00.png.jpg": data})
        self.assertEqual(aloud.heard("\n".join(lines[1:])), {}, "half a file is none")

    def test_1_a_switch_that_does_nothing_is_found(self):
        television = Television()
        television.dead.add("switch")
        report = RehearsalTest().rehearsed(plan.CHECKS[1], (1, 3), television)
        self.assertTrue(any("should be" in found["what"] for found in report["findings"]))


class RehearsalTest(unittest.TestCase):
    """Every check runs from its start to its end, covers something, and leaves a report."""

    def rehearsed(self, check, shard=(1, 1), television=None):
        module = importlib.import_module("checks." + check.module)
        television = television or Television()
        remote.trail.clear()
        kind = benches.Bench if check.on in plan.WITH_ANDROID else benches.Report
        with contextlib.ExitStack() as patched, tempfile.TemporaryDirectory() as folder:
            for patch in television.patches():
                patched.enter_context(patch)
            for patch in getattr(module, "rehearsal", lambda folder: [])(Path(folder)):
                patched.enter_context(patch)
            with contextlib.redirect_stdout(io.StringIO()):
                bench = kind(folder, check.number, check.name, 1, shard)
                module.run(bench)
                return bench.save()

    def rehearsed_with(self, number, television, part=1):
        check = plan.CHECKS[number]
        return self.rehearsed(check, (part, check.parts), television)

    def test_every_check_runs_to_its_end(self):
        # HEALTH_SHARE=2/4 is the second quarter, for running them side by side
        mine, of = (int(part) for part in os.environ.get("HEALTH_SHARE", "1/1").split("/"))
        servers.SMB, servers.SFTP = 1445 + 10 * mine, 2022 + 10 * mine
        for check in BUILT[mine - 1::of]:
            for part in range(1, check.parts + 1):
                with self.subTest(check=check.number, part=part):
                    report = self.rehearsed(check, (part, check.parts))
                    self.assertTrue(report["covered"] or report["skipped"], "it tested nothing at all")


if __name__ == "__main__":
    unittest.main()
