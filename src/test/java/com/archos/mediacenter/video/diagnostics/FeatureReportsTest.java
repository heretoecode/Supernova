package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 0.161: each new feature's own part of the report, with made-up events. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class FeatureReportsTest
{
    private static final long NOON = 1_766_404_800_000L;

    private static JSONObject record(String event, Object... fields)
    {
        try
        {
            JSONObject record = new JSONObject().put("event", event).put("utc_ms", NOON);
            for (int i = 0; i < fields.length; i += 2)
                record.put((String) fields[i], fields[i + 1]);
            return record;
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    @Test
    public void settingUpSaysTheWayTakenAndThatItWasFinished()
    {
        String text = DiagnosticFeatures.settingUp(Arrays.asList(
            record("onboarding_step", "path", "fresh", "step", "access", "from", "welcome"),
            record("onboarding_access", "allowed", true),
            record("onboarding_step", "path", "fresh", "step", "add_videos", "from", "access"),
            record("onboarding_step", "path", "fresh", "step", "languages", "from", "add_videos"),
            record("onboarding_finished", "path", "fresh", "step", "languages", "anything_chosen", true)));
        assertTrue(text, text.contains("Way taken: start fresh"));
        assertTrue(text, text.contains("Steps: access → add videos → languages"));
        assertTrue(text, text.contains("Access to files: allowed"));
        assertTrue(text, text.contains("  Finished "));
        assertFalse(text, text.contains("Left at"));
        assertFalse(text, text.contains("FINDING"));
    }

    @Test
    public void settingUpLeftHalfWaySaysWhere()
    {
        String text = DiagnosticFeatures.settingUp(Arrays.asList(
            record("onboarding_step", "path", "restore", "step", "choose_backup", "from", "welcome"),
            record("onboarding_backup_unreadable")));
        assertTrue(text, text.contains("Way taken: restore from a backup"));
        assertTrue(text, text.contains("Left at: choose backup"));
        assertTrue(text, text.contains("Problems: 1 · FINDING"));
    }

    @Test
    public void settingUpNotUsedIsOneLine()
    {
        assertEquals("Setting Supernova up: not used since the last report\n\n",
                     DiagnosticFeatures.settingUp(Collections.singletonList(record("playback_begin"))));
    }

    @Test
    public void traktRowsSayHowTheLastCheckEnded()
    {
        String text = DiagnosticFeatures.traktRows(Arrays.asList(
            record("trakt_list_chosen", "titles", 48, "yours", false),
            record("trakt_lists_unread", "group", "popular", "reason", "SocketTimeoutException"),
            record("trakt_row_failed", "reason", "UnknownHostException"),
            record("trakt_row_checked", "looked", 48, "found", 21)));
        assertTrue(text, text.contains("Checks: 2, of which 1 failed"));
        assertTrue(text, text.contains(": 21 of 48 titles on your services"));
        assertTrue(text, text.contains("Lists chosen in the window: 1"));
        assertTrue(text, text.contains("Times Trakt didn't answer the window: 1"));
        assertFalse("A later check went well", text.contains("FINDING"));
    }

    @Test
    public void aLastCheckThatFailedIsAFinding()
    {
        String text = DiagnosticFeatures.traktRows(Arrays.asList(
            record("trakt_row_checked", "looked", 48, "found", 21),
            record("trakt_row_failed", "reason", "UnknownHostException")));
        assertTrue(text, text.contains("failed (UnknownHostException) · FINDING"));
        assertEquals("Trakt list rows: none checked since the last report\n\n",
                     DiagnosticFeatures.traktRows(Collections.singletonList(record("playback_begin"))));
    }

    @Test
    public void theScreensaverSaysHowLongItRanAndWhatItMissed()
    {
        String text = DiagnosticFeatures.screensaver(Arrays.asList(
            record("screensaver_started", "titles", 412, "every_s", 20),
            record("screensaver_ended", "minutes", 42, "pictures", 126, "missed", 2),
            record("screensaver_started", "titles", 412, "every_s", 30)));
        assertTrue(text, text.contains("Times: 2, 42 min in all, 126 pictures"));
        assertTrue(text, text.contains("412 titles to choose from, a new one every 30 s"));
        assertTrue(text, text.contains("Pictures that couldn't be read: 2\n"));
        assertFalse(text, text.contains("FINDING"));
        String black = DiagnosticFeatures.screensaver(Arrays.asList(
            record("screensaver_started", "titles", 412, "every_s", 20),
            record("screensaver_ended", "minutes", 10, "pictures", 0, "missed", 30)));
        assertTrue(black, black.contains("No picture was shown · FINDING"));
        assertEquals("Screensaver: not used since the last report\n\n",
                     DiagnosticFeatures.screensaver(Collections.singletonList(record("playback_begin"))));
    }

    @Test
    public void copiesSayWhatCameAcrossHowFastAndWhatHeldThemUp()
    {
        assertEquals("Media Transfers: nothing copied since the last report\n\n",
                     DiagnosticFeatures.copies(Collections.emptyList()));
        String text = DiagnosticFeatures.copies(Arrays.asList(
            record("transfer_queued", "source", "smb", "new_episode", false),
            record("transfer_queued", "source", "sftp", "new_episode", true),
            record("transfer_started", "source", "smb", "mb", 4000, "from_percent", 0),
            record("transfer_paused", "why", "watching", "percent", 40, "mb_in_standby", 0),
            record("transfer_started", "source", "smb", "mb", 4000, "from_percent", 40),
            record("transfer_finished", "source", "smb", "mb", 4000, "listed", "matched", "source_removed", false,
                   "mb_a_second", 41.5, "mb_in_standby", 1200),
            record("transfer_waits", "source", "sftp", "why", "unreachable", "tries", 1, "mb_in_standby", 0),
            record("transfer_finished", "source", "sftp", "mb", 2000, "listed", "unmatched", "source_removed", false,
                   "mb_a_second", 11.2, "mb_in_standby", 300)));
        assertTrue(text, text.contains("Asked for: 2, 1 of them new episodes"));
        assertTrue(text, text.contains("Copied and checked: 2, 6000 MB, 11.2–41.5 MB a second"));
        assertTrue(text, text.contains("Copied with the TV in standby: 1500 MB"));
        assertTrue(text, text.contains("Went on from where they were: 1"));
        assertTrue(text, text.contains("Paused for (watching): 1"));
        assertTrue(text, text.contains("Tried again later (sftp unreachable): 1"));
        assertTrue(text, text.contains("Finished without a match to carry over: 1"));
        assertFalse("nothing went wrong", text.contains("FINDING"));
    }

    @Test
    public void copiesThatWentWrongAreFindings()
    {
        String text = DiagnosticFeatures.copies(Arrays.asList(
            record("transfer_check_failed", "source", "smb", "again", true),
            record("transfer_stopped", "source", "smb", "why", "cannot_write", "percent", 12),
            record("transfer_source_kept", "error", "IOException"),
            record("transfer_service_timeout"),
            record("transfers_queue_unreadable", "reason", "End of input")));
        assertTrue(text, text.contains("differed from the original and were made again: 1 · FINDING"));
        assertTrue(text, text.contains("Stopped (smb cannot write): 1 · FINDING"));
        assertTrue(text, text.contains("couldn't be removed: 1 · FINDING"));
        assertTrue(text, text.contains("Android stopped the job that keeps copies going: 1 · FINDING"));
        assertTrue(text, text.contains("couldn't be read or kept: 1 · FINDING"));
    }

    @Test
    public void usersAndTagsSayWhatHappenedAndNeverAName()
    {
        String text = DiagnosticFeatures.people(Arrays.asList(
            record("user_switched", "kind", "person", "users", 4, "duration_ms", 210),
            record("user_switched", "kind", "guest", "users", 4, "duration_ms", 180),
            record("folder_rule_applied", "for", "user", "titles", 18), record("tag_made", "titles", 9),
            record("suggested_tags_added", "tags", 19, "titles", 12, "new_tags", 2), record("suggestion_added"),
            record("suggestion_skipped"), record("guest_notice_shown")));
        assertTrue(text, text.contains("Switches: 2 (1 to Guest), between 4 users; the slowest took 210 ms\n"));
        assertTrue(text, text.contains("Titles given by folder rules: 18"));
        assertTrue(text, text.contains("Tags made: 3, added from suggestions: 20, suggestions skipped: 1"));
        assertTrue(text, text.contains("Times Guest was told no: 1"));
        assertFalse(text, text.contains("FINDING"));
        String slow = DiagnosticFeatures.people(Arrays.asList(
            record("user_switched", "kind", "person", "users", 4, "duration_ms", 2600), record("play_not_recorded")));
        assertTrue(slow, slow.contains("2600 ms · FINDING"));
        assertTrue(slow, slow.contains("Problems: 1 · FINDING"));
        assertEquals("Users and tags: not used since the last report\n\n",
                     DiagnosticFeatures.people(Collections.singletonList(record("playback_begin"))));
    }

    @Test
    public void theHomeScreenSaysWhatIsThereAndWhatAndroidRefused()
    {
        String text = DiagnosticFeatures.homeScreen(Arrays.asList(
            record("home_screen_updated", "why", "start", "rows", 1, "titles", 20, "play_next", 3, "written", 24,
                   "duration_ms", 640),
            record("home_screen_row_asked", "row", "watchnext", "allowed", true),
            record("home_screen_row_asked", "row", "own", "allowed", false),
            record("home_screen_updated", "why", "scan", "rows", 2, "titles", 31, "play_next", 4, "written", 12,
                   "duration_ms", 210),
            record("home_screen_row_taken_off", "row", "watchnext"),
            record("home_screen_opened", "how", "play", "found", true, "duration_ms", 90),
            record("home_screen_opened", "how", "details", "found", false, "duration_ms", 60)));
        assertTrue(text, text.contains("Updates: 2, 36 titles or rows written; the slowest took 640 ms\n"));
        assertTrue(text, text.contains("(scan): 2 rows, 31 titles, 4 in Play Next\n"));
        assertTrue(text, text.contains("Rows Android was asked for: 2, refused 1\n"));
        assertTrue(text, text.contains("Rows taken off on the Shield: 1\n"));
        assertTrue(text, text.contains("Titles opened from there: 2, of which 1 in Play Next; 1 had left the library\n"));
        assertFalse(text, text.contains("FINDING"));
        String refused = DiagnosticFeatures.homeScreen(Collections.singletonList(record("home_screen_failed")));
        assertTrue(refused, refused.contains("Problems: 1 · FINDING"));
        assertEquals("On the Shield's home screen: nothing since the last report\n\n",
                     DiagnosticFeatures.homeScreen(Collections.singletonList(record("playback_begin"))));
    }

    @Test
    public void whatWentWrongInAFeatureReachesTheTopOfTheReport()
    {
        String text = DiagnosticTopThree.build(Arrays.asList(
            record("transfer_check_failed"),
            record("transfer_check_failed"),
            record("screensaver_started", "titles", 0, "every_s", 20)));
        assertTrue(text, text.contains("Something went wrong in: Media Transfers\n   Evidence: Copies that differed from "
                                       + "the original and were made again: 2\n"));
        assertTrue(text, text.contains("Something went wrong in: Screensaver\n   Evidence: No title had a picture\n"));
        String quiet = DiagnosticTopThree.build(Collections.singletonList(
            record("screensaver_started", "titles", 40, "every_s", 20)));
        assertTrue(quiet, quiet.startsWith("Most worth fixing: nothing stands out"));
    }
}
