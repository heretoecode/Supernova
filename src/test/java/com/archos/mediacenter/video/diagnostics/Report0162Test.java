package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 0.162.1: the report says why, where and how sure (#312, #336, #337, #338), with made-up records. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class Report0162Test
{
    private static final long NOON = 1_766_404_800_000L;
    private static final double FILM = 23.976;

    @After
    public void theUsualScreen()
    {
        ScreenRate.is(ScreenRate.USUAL_HZ);
        ScreenRate.takeChange();
    }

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

    private static void has(String text, String part)
    {
        assertTrue(text, text.contains(part));
    }

    /** #312: at the film's 23.976 pictures a second every one comes 42 ms after the last: 89.4 % were "slow". */
    @Test
    public void picturesAreJudgedByTheScreensOwnRate()
    {
        List<Object[]> lines = new ArrayList<>();
        DiagnosticFrameMetrics frames = new DiagnosticFrameMetrics("PlayerActivity", 1, (name, all) -> lines.add(all));
        long now = 1_000_000_000L;
        for (int i = 0; i < 100; i++)
            frames.frame(now += 16_683_000, 59.94, i < 50);
        frames.frame(now += 1_000_000_000L, FILM, false);
        for (int i = 0; i < 100; i++)
            frames.frame(now += 41_708_000, FILM, false);
        frames.frame(now + 90_000_000, FILM, true);
        frames.flush(now, "end");
        assertEquals("one line for each rate", 2, lines.size());
        JSONObject usual = record("ui_frame_summary", lines.get(0));
        assertEquals("rate_changed", usual.optString("reason"));
        assertEquals(0, usual.optInt("slow_frames"));
        assertEquals("the first picture starts the clock", 49, usual.optInt("moving_frames"));
        JSONObject film = record("ui_frame_summary", lines.get(1));
        assertEquals("only the late one, never the change itself", 1, film.optInt("slow_frames"));
        assertEquals(1, film.optInt("moving_slow"));
        assertEquals(80, film.optInt("threshold_ms"));
        assertEquals(100, ScreenRate.answerMs(60));
        assertEquals(160, ScreenRate.answerMs(FILM));
    }

    @Test
    public void theTvsModeChangeIsItsOwnLine()
    {
        ScreenRate.changeAskedForFilm();
        assertTrue("a wait now is the TV's, no freeze", ScreenRate.changing());
        ScreenRate.is(FILM);
        assertFalse(ScreenRate.changing());
        ScreenRate.playerLeft();
        assertTrue("and once more as the player closes", ScreenRate.changing());
        List<JSONObject> window = Arrays.asList(
            record("playback_begin", "source", "content"), record("playback_file", "source", "SFTP"),
            record("tv_mode_change", "from_hz", 59.94, "to_hz", FILM, "ms", 350),
            record("first_frame", "source", "SFTP", "ms", 3_350, "mode_change_ms", 350),
            record("first_frame", "source", "SFTP", "ms", 2_000, "mode_change_ms", 0),
            record("first_frame", "source", "SFTP", "ms", 1_000, "mode_change_ms", 0),
            record("playback_attempt", "operation", "OPEN", "boundary", "FIRST_OUTPUT", "attempt_elapsed_ms", 900));
        String playback = DiagnosticFindings.playback(window);
        has(playback, "TV mode change: 350 ms median, 350 ms slowest, 1 time\n");
        has(playback, "Time to start, SFTP: 900 ms median, 900 ms slowest (1 play: too few to judge)\n");
        has(DiagnosticHealthSummary.build(window),
            "ok    Play to first picture, SFTP: slowest 3000 ms, average 2000 ms over 3 starts (limit 3000 ms), "
                + "and the TV's mode change 116 ms on average on top\n");
    }

    /** #338: slow while moving is a stutter; standing still, nobody sees it. */
    @Test
    public void slowPicturesAreSplitAndPagesJudgedApart()
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            record("ui_frame_summary", "screen", "MainActivityLeanback", "page", "movies", "frames", 1_000,
                   "slow_frames", 60, "moving_frames", 500, "moving_slow", 50),
            record("ui_frame_summary", "screen", "PlayerActivity", "frames", 100, "slow_frames", 60)));
        has(text, "OVER  Slow frames on movies: 6.0 % (limit 2.0 %), moving 10.0 %, standing still 2.0 %\n");
        has(text, "ok    Slow frames on PlayerActivity: 60.0 % (limit 2.0 %): too few to judge\n");
    }

    @Test
    public void aFailedPictureSaysWhy()
    {
        assertEquals("no artwork file", ArtworkFault.words(new FileNotFoundException("gone"), "local"));
        assertEquals("the server had none (404)", ArtworkFault.words(new IOException("HTTP 404"), "network"));
        assertEquals("the server refused (503)", ArtworkFault.words(new IOException("HTTP 503"), "network"));
        assertEquals("the address failed (no connection)",
                     ArtworkFault.words(new UnknownHostException("made up"), "network"));
        assertEquals("too big to decode",
                     ArtworkFault.words(new RuntimeException(new OutOfMemoryError("made up")), "network"));
        assertEquals("what came was not a picture",
                     ArtworkFault.words(new IOException("Failed to decode bitmap."), "network"));
        assertEquals("not known", ArtworkFault.words(null, "network"));
    }

    /** #336: nine identical lines in one minute hid the close that mattered. */
    @Test
    public void closesOfTheSameMinuteAreOneLine()
    {
        List<JSONObject> window = new ArrayList<>();
        for (int i = 0; i < 9; i++)
            window.add(record("android_process_exit", "reason", 13, "importance", 400, "exit_utc_ms", NOON + i * 5_000,
                              "pss_kb", (20 + i) * 1024, "process_name", "made.up:helper"));
        window.add(record("previous_session_unclean_exit", "reason", 5, "importance", 100, "exit_utc_ms", NOON + 1,
                          "process_name", "made.up", "last_page", "movies, 100 %"));
        String text = DiagnosticCloses.all(window);
        has(text, "9 × Closed by Android as it tidied up (its reason 13, “other”: no fault of Supernova’s), "
            + "holding 28 MB · Supernova’s helper processes, not the app itself\n");
        has(text, "Crashed (a fault in the video engine) · on movies, 100 % · FINDING\n");
        assertEquals("a heading, two lines and a gap", 4, text.split("\n", -1).length - 1);
    }

    @Test
    public void eachSlipIsNamed()
    {
        String text = DiagnosticSlips.all(Arrays.asList(
            record("focus_anomaly_suspected", "kind", "restoration_fallback", "page", "network", "left", "SFTP 1",
                   "landed", "This Device", "last_key", "DPAD_CENTER", "after_key_ms", 1_240),
            record("focus_lost", "screen", "MainActivityLeanback", "lost", "semantic:row", "taken_by", "none",
                   "after_key_ms", 12_000),
            record("slow_press", "page", "home", "key", "DPAD_DOWN", "ms", 400, "busy", "read library"),
            record("slow_press", "page", "movies", "key", "DPAD_DOWN", "ms", 640, "busy", "read library")));
        has(text, " · network · a panel closed and its row had gone: left “SFTP 1”, landed on “This Device” · "
            + "DPAD_CENTER 1240 ms before\n");
        has(text, "its item left the screen: left semantic:row, landed on nothing · the last key 12 s before\n");
        has(text, "read library: 2×, slowest 640 ms (home 1, movies 1)\n");
    }

    @Test
    public void whatWasDoneIsToldByTheMinute()
    {
        String text = DiagnosticTimeline.all(Arrays.asList(
            record("app_session_begin"), record("owner_action", "words", "opened movies"),
            record("owner_action", "words", "OK on A Film (MainActivityLeanback › movies)"),
            record("page_switch"), record("playback_begin", "utc_ms", NOON + 60_000)));
        has(text, "  Supernova on the screen · opened movies · OK on A Film (movies)\n");
        has(text, "  a video started\n");
        assertEquals(4, text.split("\n", -1).length - 1);
    }

    @Test
    public void aLibraryReadSaysWhatItWasFor()
    {
        String text = DiagnosticFindings.spotChecks(Arrays.asList(
            record("page_switch"), record("indexed_library_counts", "trigger", "the library itself changed"),
            record("indexed_library_counts", "trigger", "the library itself changed"),
            record("indexed_library_counts", "trigger", "someone else is watching")));
        has(text, "Library reads: 3 for 1 page visits · FINDING");
        has(text, "    2×: the library itself changed\n");
        has(text, "    1×: someone else is watching\n");
    }

    @Test
    public void whatIsCutOffIsNamed()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        TextView heading = new TextView(activity);
        heading.setTag("home.heading");
        heading.setText("Made-up row");
        TextView title = new TextView(activity);
        title.setTag("card.title");
        title.setText("A Film With A Long Name");
        page.addView(heading);
        page.addView(title);
        activity.setContentView(page);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("a title", DiagnosticLooks.role(title));
        assertEquals("a heading", DiagnosticLooks.role(heading));
        assertEquals("Made-up row", DiagnosticLooks.row(title, page));
        assertEquals("", DiagnosticLooks.row(heading, page));
        has(DiagnosticFindings.looks(Arrays.asList(
                record("look_issue", "screen", "home", "kind", "text ends in …", "item", "card.title", "words",
                       "A Film", "role", "a title", "row", "Made-up row", "position", "100,200 300×40"))),
            "home · text ends in … · card.title “A Film” · a title · under “Made-up row” · at 100,200 300×40 (1×)\n");
    }
}
