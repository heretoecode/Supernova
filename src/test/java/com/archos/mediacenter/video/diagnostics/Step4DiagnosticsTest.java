package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Step 4 (owner, 6 Dec 2026: "a week without reporting: diagnostics that find the faults"), items 1, 2, 4–13: the
 * report's own window, crashes first with the last actions, step timings and repeats, folded noise, the hero line
 * never "None", spot-checks, measured looks with an outline, playback quality and frustration signals.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Step4DiagnosticsTest
{
    private static JSONObject record(String event, long utc, Object... fields) throws Exception
    {
        JSONObject record = new JSONObject();
        record.put("event", event);
        record.put("utc_ms", utc);
        record.put("app_version", 1604);
        for (int i = 0; i + 1 < fields.length; i += 2)
            record.put((String) fields[i], fields[i + 1]);
        return record;
    }

    @Test
    public void item1TheWindowIsThisReportAndThisVersionOnly() throws Exception
    {
        List<JSONObject> all = new ArrayList<>();
        all.add(record("page_switch", 1_000));
        all.add(record("page_switch", 5_000));
        JSONObject older = record("uncaught_exception", 6_000);
        older.put("app_version", 1601);
        all.add(older);
        List<JSONObject> window = DiagnosticReportWindow.window(all, 2_000, 1604);
        assertEquals("only after the last report, only this version", 1, window.size());
        assertEquals(4_000, DiagnosticReportWindow.start(4_000, 1_000));
        assertEquals(1_000, DiagnosticReportWindow.start(0, 1_000));
        assertTrue(DiagnosticReportWindow.header("0.158.24", 1_000, 3_601_000, 1_000, 2).contains("(1 h)"));
    }

    @Test
    public void item2CrashesComeFirstWithTheLastActions() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(record("uncaught_exception", 10_000, "last_actions",
                          "opened TV Shows · long press on Fixture Show · chose Delete all episode files"));
        String crashes = DiagnosticReportWindow.crashes(window);
        assertTrue(crashes, crashes.contains("chose Delete all episode files"));
        DiagnosticActions.clear();
        for (int i = 0; i < 12; i++)
            DiagnosticActions.add("action " + i, i);
        assertEquals("the last ten actions", DiagnosticActions.KEPT, DiagnosticActions.last().size());
        assertTrue(DiagnosticActions.joined().endsWith("action 11"));
    }

    @Test
    public void items4And5JobsAreTimedAndRepeatsFlagged() throws Exception
    {
        DiagnosticJobs.Job first = DiagnosticJobs.begin("Fixture job");
        DiagnosticJobs.Job second = DiagnosticJobs.begin("Fixture job");
        assertEquals("two runs at once", 2, DiagnosticJobs.running("Fixture job"));
        first.step("read");
        first.step("sort");
        assertTrue(first.steps(), first.steps().matches("read \\d+ ms · sort \\d+ ms"));
        first.end();
        second.end();
        second.end();
        assertEquals(0, DiagnosticJobs.running("Fixture job"));
        List<JSONObject> window = new ArrayList<>();
        window.add(record("indexed_library_counts", 1_000));
        window.add(record("indexed_library_counts", 1_500));
        window.add(record("indexed_library_counts", 9_000));
        window.add(record("job_overlap", 9_100, "job", "Backup"));
        String jobs = DiagnosticFindings.jobs(window);
        assertTrue(jobs, jobs.contains("FINDING: Library read ran again straight after itself 1 time"));
        assertTrue(jobs, jobs.contains("Backup (running twice at once)"));
    }

    /** #335 (0.162.1): two places one after the other is no repeat, and a repeat says why it began. */
    @Test
    public void aScanIsARepeatOnlyOfItsOwnPlace() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(record("scan_started", 1_000, "domain", "local_import", "trigger", "startup"));
        window.add(record("scan_started", 1_200, "place", "SFTP 1", "trigger", "schedule"));
        window.add(record("scan_started", 1_400, "place", "SMB 1", "trigger", "schedule"));
        assertTrue(DiagnosticFindings.jobs(window).contains("No job ran twice at once"));
        window.add(record("scan_started", 2_300, "domain", "local_import", "trigger", "drive_mounted"));
        String jobs = DiagnosticFindings.jobs(window);
        assertTrue(jobs, jobs.contains("Scan of local import (drive mounted) ran again straight after itself 1 time"));
    }

    @Test
    public void item6IdleScannerAndBindsFoldIntoOneLineAMinute()
    {
        DiagnosticQuiet quiet = new DiagnosticQuiet();
        Object[] idle = {"network_active", false, "network_files", 0, "local_import", false, "metadata_remaining", 0};
        Object[] busy = {"network_active", true, "network_files", 4, "local_import", false, "metadata_remaining", 0};
        assertTrue(quiet.fold("scanner_state", idle, 0));
        assertFalse("a busy scanner is written", quiet.fold("scanner_state", busy, 10));
        assertTrue(quiet.fold("artwork_bind", new Object[0], 20));
        assertFalse("artwork timings stay (R24)", quiet.fold("artwork_ready", new Object[0], 30));
        assertFalse("a failure is never folded", quiet.fold("backup_auto_failed", new Object[0], 40));
        assertNull(quiet.due(30_000));
        assertEquals("artwork_bind 1 · scanner idle 1", quiet.due(60_000));
        assertNull("nothing folded since", quiet.due(130_000));
    }

    @Test
    public void item7TheHeroLineIsNeverNone() throws Exception
    {
        String none = DiagnosticFindings.hero(new ArrayList<>());
        assertFalse(none, none.contains("None"));
        List<JSONObject> window = new ArrayList<>();
        window.add(record("home_hero_minute", 1, "changes", 7, "held_by", "", "pill_percent", 100));
        window.add(record("home_hero_minute", 2, "changes", 0, "held_by", "recent key press", "pill_percent", 40));
        String line = DiagnosticFindings.hero(window);
        assertTrue(line, line.contains("2 minutes on Home, 7 changes, pill filled to 100 % at most"));
        assertTrue(line, line.contains("held by recent key press for 1 min"));
    }

    @Test
    public void item8SpotChecksAndR39MemoryClimb() throws Exception
    {
        long mb = 1024L * 1024;
        List<JSONObject> window = new ArrayList<>();
        window.add(record("page_switch", 1));
        window.add(record("indexed_library_counts", 2));
        window.add(record("indexed_library_counts", 5_000));
        window.add(record("setting_written", 6, "key", "fixture", "playing", true));
        window.add(record("memory_sample", 7, "native_heap", 360 * mb, "foreground", true));
        window.add(record("memory_sample", 8, "native_heap", 1_200 * mb, "foreground", true));
        String checks = DiagnosticFindings.spotChecks(window);
        assertTrue(checks, checks.contains("Library reads: 2 for 1 page visits · FINDING"));
        assertTrue(checks, checks.contains("Settings written while playing: 1 · FINDING"));
        String memory = DiagnosticFindings.memory(window);
        assertTrue(memory, memory.contains("FINDING: climbed 840 MB"));
    }

    @Test
    public void item10PressesWithNowhereToGoAndBackRepeated()
    {
        DiagnosticActions.Presses presses = new DiagnosticActions.Presses();
        Object row = new Object();
        assertNull(presses.press(KeyEvent.KEYCODE_DPAD_UP, row, 0));
        assertNull(presses.press(KeyEvent.KEYCODE_DPAD_UP, row, 100));
        assertNull(presses.press(KeyEvent.KEYCODE_DPAD_UP, row, 200));
        assertEquals("key_nowhere", presses.press(KeyEvent.KEYCODE_DPAD_UP, row, 300));
        assertNull(presses.press(KeyEvent.KEYCODE_BACK, row, 1_000));
        assertNull(presses.press(KeyEvent.KEYCODE_BACK, row, 1_200));
        assertEquals("back_repeated", presses.press(KeyEvent.KEYCODE_BACK, row, 1_400));
        assertTrue(DiagnosticActions.leftQuickly(1_000, 1_800));
        assertFalse(DiagnosticActions.leftQuickly(1_000, 2_200));
        DiagnosticActions.Settings settings = new DiagnosticActions.Settings();
        assertFalse(settings.changedBack("k", "a", "b", 0));
        assertTrue("put back within a minute", settings.changedBack("k", "b", "a", 30_000));
    }

    @Test
    public void item11TextCutShortIsFoundAndTheOutlineGivesBoxesAndWords()
    {
        android.app.Activity activity = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        FrameLayout page = new FrameLayout(activity);
        TextView title = new TextView(activity);
        title.setTag("fixture.title");
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setText("A Very Long Fixture Title That Cannot Possibly Fit In So Narrow A Box");
        page.addView(title, new FrameLayout.LayoutParams(60, 40));
        activity.setContentView(page);
        page.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 400, 200);
        List<DiagnosticLooks.Issue> issues = DiagnosticLooks.issues(page);
        assertEquals(1, issues.size());
        assertEquals("text ends in …", issues.get(0).kind);
        assertEquals("fixture.title", issues.get(0).item);
        String outline = DiagnosticLooks.outline(page);
        assertTrue(outline, outline.contains("fixture.title ["));
        assertTrue(outline, outline.contains("A Very Long Fixture Title"));
    }

    @Test
    public void items12And13PlaybackQualityAndMarkedMoments() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(record("playback_begin", 1, "source", "smb"));
        window.add(record("playback_attempt", 2, "operation", "OPEN", "boundary", "FIRST_OUTPUT",
                          "attempt_elapsed_ms", 1_800));
        window.add(record("playback_buffering_end", 3, "duration_ms", 7_000));
        window.add(record("subtitles_not_found", 4));
        window.add(record("manual_problem_marker", 5, "screen", "Movies"));
        String playback = DiagnosticFindings.playback(window);
        assertTrue(playback, playback.contains("Time to start, smb: 1800 ms median"));
        assertTrue(playback, playback.contains("FINDING: one stall of 7 s"));
        // R53: found, not found and not looked for, told apart.
        assertTrue(playback,
                   playback.contains("Subtitle files next to the video: 0 found, 1 not found, 0 not looked for"));
        assertTrue(DiagnosticFindings.marks(window).contains("Movies"));
        // 0.159.1 item 3: the report opens with slow work on screen, then memory.
        String all = DiagnosticFindings.all(window);
        assertTrue(all, all.startsWith("Slow work on screen: none recorded\n\nMemory"));
    }
}
