package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R485 (#414): a report saved a day after an update left out the film of the evening before, and took the owner's own
 * pause for a connection that fell behind.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R485WholePeriodTest
{
    private static final long EVENING = 1_766_404_800_000L;
    private static final long MORNING = EVENING + 12 * 3_600_000L;
    private static final int BEFORE = 1622;
    private static final int NOW = 1623;

    private static JSONObject record(int version, long utc, String event, Object... fields)
    {
        try
        {
            JSONObject record = new JSONObject().put("event", event).put("utc_ms", utc).put("app_version", version);
            for (int i = 0; i < fields.length; i += 2)
                record.put((String) fields[i], fields[i + 1]);
            return record;
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    /** A film of almost two hours on the old version, paused once, and a minute of an episode on the new one. */
    private static List<JSONObject> kept()
    {
        List<JSONObject> kept = new ArrayList<>();
        kept.add(record(BEFORE, EVENING - 1_000, "startup", "version", "0.162.1"));
        kept.add(record(BEFORE, EVENING, "playback_begin", "session", "a", "source", "sftp", "place", "SFTP 1"));
        kept.add(record(BEFORE, EVENING, "first_frame", "session", "a", "ms", 900));
        for (int minute = 0; minute < 113; minute++)
            kept.add(record(BEFORE, EVENING + minute * 60_000L, "performance_trend", "foreground", 1));
        kept.add(record(BEFORE, EVENING + 3_000_000L, "playback_buffering_end", "session", "a", "duration_ms", 2_042,
                        "after_pause", true));
        kept.add(record(BEFORE, EVENING + 113 * 60_000L, "playback_end", "session", "a"));
        kept.add(record(NOW, MORNING - 1_000, "startup", "version", "0.162.2"));
        kept.add(record(NOW, MORNING, "performance_trend", "foreground", 1));
        kept.add(record(NOW, MORNING, "playback_begin", "session", "b", "source", "sftp", "place", "SFTP 1"));
        kept.add(record(NOW, MORNING, "first_frame", "session", "b", "ms", 700));
        kept.add(record(NOW, MORNING + 60_000, "playback_end", "session", "b"));
        return kept;
    }

    @Test
    public void everyPlayOfTheReportsTimeIsThereWithItsVersion()
    {
        List<JSONObject> period = DiagnosticReportWindow.period(kept(), EVENING);
        Map<Integer, String> versions = DiagnosticReportWindow.versions(kept());
        String plays = DiagnosticPlays.all(period, NOW, versions);
        assertTrue(plays, plays.contains("SFTP 1 · 113 min"));
        assertEquals("only the older one says so", 2, plays.split(" · on 0\\.162\\.1\n", -1).length);
        assertFalse(plays, plays.contains("on 0.162.2"));
        List<JSONObject> window = DiagnosticReportWindow.window(kept(), EVENING, NOW);
        String findings = DiagnosticFindings.all(window, period);
        assertTrue(findings, findings.contains("Playback (2 plays)"));
    }

    @Test
    public void whatWasBeforeTheLastReportStaysOut()
    {
        assertEquals(5, DiagnosticReportWindow.period(kept(), MORNING - 1_000).size());
    }

    @Test
    public void theTimeOnTheVersionBeforeIsSaid()
    {
        JSONObject digest = DiagnosticSinceLast.withEarlier(
            DiagnosticSinceLast.digest(DiagnosticReportWindow.window(kept(), EVENING, NOW), "0.162.2", MORNING),
            DiagnosticReportWindow.period(kept(), EVENING), NOW);
        String text = DiagnosticSinceLast.compare(digest, digest);
        assertTrue(text, text.contains("1 min now on this version, and 1 h before it)"));
    }

    @Test
    public void aPauseOfTheOwnersIsNoStall()
    {
        List<JSONObject> period = DiagnosticReportWindow.period(kept(), EVENING);
        assertTrue(DiagnosticFindings.playback(period).contains("Rebuffering: 0 times"));
        assertFalse(DiagnosticPlays.all(period).contains("rebuffered"));
        ConnectionFigures figures = new ConnectionFigures(new File(
            RuntimeEnvironment.getApplication().getCacheDir(), "r485"));
        figures.heard("playback_begin", new Object[] {"place", "SFTP 1"}, EVENING, 0);
        figures.heard("playback_buffering_start", new Object[] {"after_pause", true}, EVENING, 3_000_000);
        assertEquals(0, figures.week(EVENING).get("SFTP 1").pauses());
        figures.heard("playback_buffering_start", new Object[] {"after_pause", false}, EVENING, 4_000_000);
        assertEquals(1, figures.week(EVENING).get("SFTP 1").pauses());
    }
}
