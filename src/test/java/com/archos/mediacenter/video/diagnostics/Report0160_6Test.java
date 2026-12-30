package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 0.160.6: the report's second round of new parts, with made-up services, presses, warm evenings and faults. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class Report0160_6Test
{
    private static final long NOON = 1_766_404_800_000L;

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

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

    private static JSONObject answers(String service, int requests, long totalMs, long slowestMs, int failures,
                                      int tooBusy)
    {
        return record("service_answers", "service", service, "requests", requests, "total_ms", totalMs, "slowest_ms",
                      slowestMs, "failures", failures, "too_busy", tooBusy, "not_found", 0, "offline", 0);
    }

    @Test
    public void everyServiceHasItsLineEvenWhenItWasNotAsked()
    {
        String text = OnlineServices.report(Arrays.asList(answers("tmdb", 100, 20_000, 900, 1, 0),
                                                          answers("tmdb", 100, 30_000, 1_400, 0, 0),
                                                          answers("trakt", 40, 8_000, 700, 0, 6),
                                                          answers("omdb", 10, 45_000, 9_000, 4, 0)));
        assertTrue(text, text.contains("TMDB: 200 requests, answered in 250 ms on average, slowest 1,400 ms · 1 failure "
                                       + "· never too busy\n"));
        assertTrue(text, text.contains("Trakt: 40 requests, answered in 200 ms on average, slowest 700 ms · no failures "
                                       + "· too busy 6 times · FINDING: asked too often"));
        assertTrue(text, text.contains("OMDb: 10 requests, answered in 4,500 ms on average, slowest 9,000 ms · 4 failures"
                                       + " · never too busy · FINDING: failing, slow (over 2,000 ms)"));
        assertTrue(text, text.contains("IntroDB: not asked in this report\n"));
        assertTrue(text, text.contains("JustWatch (asked through TMDB): not asked in this report\n"));
    }

    @Test
    public void noInternetIsNotTheServicesFault()
    {
        JSONObject offline = record("service_answers", "service", "tmdb", "requests", 12, "offline", 12, "failures", 0);
        String text = OnlineServices.report(Collections.singletonList(offline));
        assertTrue(text, text.contains("TMDB: 12 requests, all while there was no internet\n"));
        assertFalse(text, text.contains("FINDING"));
    }

    private static JSONObject presses(String page, int presses, int slow, long totalMs, long slowestMs)
    {
        return record("remote_to_screen", "page", page, "presses", presses, "slow", slow, "total_ms", totalMs,
                      "slowest_ms", slowestMs, "slowest_key", "DPAD_DOWN");
    }

    @Test
    public void thePageThatLagsBehindTheRemoteIsOverItsLimit()
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            presses("home", 60, 1, 1_800, 140), presses("home", 40, 1, 1_200, 180),
            presses("movies", 50, 10, 4_500, 600), presses("Settings", 5, 5, 900, 300)));
        assertTrue(text, text.contains("ok    Remote to screen on home: 30 ms on average, slowest 180 ms (DPAD_DOWN), 2.0 % "
                                       + "of 100 presses over 100 ms (limit 5.0 %)\n"));
        assertTrue(text, text.contains("OVER  Remote to screen on movies: 90 ms on average, slowest 600 ms"));
        assertTrue("five presses say too little", text.contains("ok    Remote to screen on Settings"));
        assertTrue(text, text.contains("too few to judge"));
    }

    private static JSONObject heat(String during, int status, int headroom, int degrees, int speed)
    {
        return record("heat_reading", "during", during, "thermal_status", status, "headroom_percent", headroom,
                      "degrees", degrees, "speed_percent", speed);
    }

    @Test
    public void whatAndroidKeepsToItselfIsNotAvailable()
    {
        String text = DiagnosticHeat.report(Arrays.asList(heat("playing", -1, -1, -1, -1)));
        assertTrue(text, text.contains("Temperature: not available (Android does not let Supernova read it here)\n"));
        assertTrue(text, text.contains("Slowing down for heat: not available\n"));
        assertTrue(text, text.contains("Processor: not available\n"));
        assertTrue(text, text.contains("Room left before Android slows it: not available\n"));
        assertFalse(text, text.contains("FINDING"));
        assertTrue(DiagnosticHeat.report(Collections.emptyList()).contains("nothing played or was scanned"));
    }

    @Test
    public void aWarmEveningSaysHowWarmAndWhetherItSlowed()
    {
        String cool = DiagnosticHeat.report(Arrays.asList(heat("playing", 0, 50, 48, 85), heat("a scan", 1, 70, 56, 85)));
        assertTrue(cool, cool.contains("(2 minutes of playing and scanning)"));
        assertTrue(cool, cool.contains("Temperature: 56 °C at the hottest, 52 °C on average\n"));
        assertTrue("a limit that never moves is not heat",
                   cool.contains("Slowing down for heat: never (warm at times)\n"));
        assertTrue(cool, cool.contains("Room left before Android slows it: 70 % used at the most\n"));
        String hot = DiagnosticHeat.report(Arrays.asList(
            heat("playing", 0, 60, 60, 100), heat("playing", 2, 104, 81, 100), heat("a scan", 0, 90, 70, 60)));
        assertTrue(hot, hot.contains("Slowing down for heat: FINDING: 2 of 3 minutes (moderate), first on "));
        assertTrue(hot, hot.contains(" during playing\n"));
        assertTrue(hot, hot.contains("Processor: allowed 60 % of its full speed at the lowest\n"));
        assertTrue(hot, hot.contains("104 % used at the most · FINDING: none left"));
    }

    private File file(String path, String text) throws Exception
    {
        File file = new File(folder.getRoot(), path);
        assertTrue(file.getParentFile().isDirectory() || file.getParentFile().mkdirs());
        try (FileWriter out = new FileWriter(file))
        {
            out.write(text);
        }
        return file;
    }

    @Test
    public void theShieldsOwnSensorsAreReadWhereTheyCanBe() throws Exception
    {
        File thermal = new File(folder.getRoot(), "thermal");
        assertEquals("no such folder", -1, DiagnosticHeat.degrees(thermal));
        file("thermal/thermal_zone0/temp", "47500\n");
        file("thermal/thermal_zone1/temp", "61200\n");
        file("thermal/thermal_zone2/temp", "-40000\n");
        file("thermal/thermal_zone3/temp", "no\n");
        file("thermal/cooling_device0/temp", "99000\n");
        assertEquals(61, DiagnosticHeat.degrees(thermal));
        File cpu = new File(folder.getRoot(), "cpu");
        file("cpu/cpu0/cpufreq/cpuinfo_max_freq", "2000000\n");
        file("cpu/cpu0/cpufreq/scaling_max_freq", "2000000\n");
        file("cpu/cpu1/cpufreq/cpuinfo_max_freq", "2000000\n");
        file("cpu/cpu1/cpufreq/scaling_max_freq", "1500000\n");
        file("cpu/cpuidle/current_driver", "made up\n");
        assertEquals(75, DiagnosticHeat.speed(cpu));
        Object[] reading = DiagnosticHeat.reading(RuntimeEnvironment.getApplication(), "playing");
        assertEquals("during", reading[0]);
        assertEquals("playing", reading[1]);
        assertEquals("thermal_status", reading[2]);
    }

    @Test
    public void theReportOpensWithTheThreeThingsMostWorthFixing()
    {
        List<JSONObject> window = new ArrayList<>(Arrays.asList(
            record("performance_trend", "page", "movies", "pss_kb", 610 * 1024),
            record("page_switch", "from", "home", "to", "tv", "drawn_ms", 900),
            record("page_switch", "from", "tv", "to", "home", "drawn_ms", 200),
            record("page_switch", "from", "home", "to", "movies", "drawn_ms", 200),
            record("main_thread_freeze", "screen", "MainActivityLeanback", "page", "movies", "waited_ms", 3_100,
                   "trace", "android.os.MessageQueue.next:1\ncom.archos.mediacenter.video.leanback.MadeUpPage.rows:42\n"),
            record("player_error", "reason", "The server didn't answer", "step", "opening", "source_kind", "smb"),
            record("uncaught_exception", "reason", "IllegalStateException: made up", "top_frame",
                   "com.archos.mediacenter.video.leanback.MadeUpPage.rows(MadeUpPage.java:42)"),
            record("previous_session_unclean_exit", "reason", 4, "exit_utc_ms", NOON, "last_page", "movies")));
        String text = DiagnosticTopThree.build(window);
        assertTrue(text, text.startsWith("Most worth fixing\n1. Supernova crashed once\n   Evidence: "));
        assertTrue(text, text.contains("Crashed: IllegalStateException: made up (at com.archos."));
        assertTrue(text, text.contains("\n2. A video would not play (once)\n   Evidence: "));
        assertTrue(text, text.contains("The server didn't answer, while opening, from smb\n"));
        assertTrue(text, text.contains("\n3. The screen froze once (3 seconds or more)\n   Evidence: "));
        assertTrue(text, text.contains("on MainActivityLeanback › movies, doing MadeUpPage.rows:42\n"));
        assertTrue(text, text.contains("   (2 more below)\n"));
        assertFalse("the same crash is not told twice", text.contains("Android's own record"));
    }

    @Test
    public void whateverIsFurthestOverItsLimitComesFirstWhenNothingBroke()
    {
        List<JSONObject> window = Arrays.asList(
            record("page_switch", "from", "home", "to", "tv", "drawn_ms", 500),
            record("performance_trend", "page", "movies", "pss_kb", 1_500 * 1024),
            heat("playing", 3, 100, -1, -1), answers("trakt", 40, 8_000, 700, 0, 6));
        String text = DiagnosticTopThree.build(window);
        assertTrue(text, text.contains("1. Memory climbs too high on movies\n   Evidence: Memory on movies: peak 1500 MB"));
        assertTrue(text, text.contains("2. The Shield slows itself down for the heat\n   Evidence: 1 of 1 minutes (severe)"));
        assertTrue(text, text.contains("3. Trakt is asked too often and refuses\n   Evidence: 40 requests: 0 failed, "
                                       + "6 refused as too many"));
    }

    @Test
    public void aQuietReportSaysNothingStandsOut()
    {
        String text = DiagnosticTopThree.build(Arrays.asList(record("page_switch", "from", "home", "to", "tv", "drawn_ms",
                                                                    120)));
        assertEquals("Most worth fixing: nothing stands out (no crash, freeze or failed play, nothing over its limit)\n\n",
                     text);
    }
}
