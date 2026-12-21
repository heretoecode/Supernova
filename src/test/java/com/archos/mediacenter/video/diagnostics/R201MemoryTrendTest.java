package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R201 (owner, 17 Dec): the report said "Memory trend: no readings in this report" with 46 memory_sample and 199
 * performance_trend lines in it, then "1 reading" per session. The lines below are in the shape of a real export:
 * every record carries the playback "session" (empty when nothing plays), "app_session", "process" and "pid".
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28)
public class R201MemoryTrendTest
{
    private static final String TREND = "{\"utc_ms\":%d,\"elapsed_ms\":5000,\"severity\":\"INFO\",\"sequence\":%d,"
        + "\"pid\":%d,\"last_operation\":\"heartbeat\",\"process\":\"app.supernova.player\",\"session\":\"%s\","
        + "\"app_session\":\"%s\",\"event\":\"performance_trend\",\"app_version\":1608,\"samples\":6,"
        + "\"heap_min\":1,\"heap_max\":2,\"heap_average\":1,\"native_max\":3,\"pss_kb\":400000,\"java_kb\":%d,"
        + "\"native_kb\":%d,\"graphics_kb\":%d,\"code_kb\":1,\"other_kb\":1,\"page\":\"home\",\"page_mode\":\"\","
        + "\"screen\":\"%s\",\"foreground\":1,\"gc_count\":\"12\","
        + "\"classification\":\"observed_trend_not_leak_diagnosis\"}";
    private static final String SAMPLE = "{\"utc_ms\":%d,\"elapsed_ms\":5000,\"severity\":\"INFO\",\"sequence\":%d,"
        + "\"pid\":%d,\"last_operation\":\"heartbeat\",\"process\":\"app.supernova.player\",\"session\":\"\","
        + "\"app_session\":\"a1\",\"event\":\"memory_sample\",\"app_version\":1608,\"reason\":\"backgrounded\","
        + "\"heap_used\":%d,\"native_heap\":%d,\"foreground\":0}";

    private static JSONObject trend(long at, int pid, String playing, String appSession, long javaMb, String screen)
        throws Exception
    {
        return new JSONObject(String.format(TREND, at, at, pid, playing, appSession, javaMb * 1024, 200 * 1024,
                                            50 * 1024, screen));
    }

    @Test
    public void readingsFromAnExportAreGroupedByRunOfTheApp() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        // One run (pid 4100): three readings on Home, Details, then one while playing (a playback session id).
        window.add(trend(1_000_000, 4100, "", "a1", 100, "MainActivityLeanback"));
        window.add(trend(1_060_000, 4100, "", "a1", 180, "PreviewShowActivity"));
        window.add(trend(1_120_000, 4100, "play-7", "a2", 140, "PlayerActivity"));
        // A second run (pid 5200).
        window.add(trend(2_000_000, 5200, "", "b1", 90, "MainActivityLeanback"));
        window.add(new JSONObject(String.format(SAMPLE, 1_130_000, 9, 4100, 300L << 20, 400L << 20)));
        String section = DiagnosticFindings.memoryTrend(window);
        assertFalse(section, section.contains("no readings"));
        String[] lines = section.split("\n");
        assertTrue(section, lines[0].startsWith("Memory trend per session"));
        assertTrue(lines[1], lines[1].contains("3 readings: start 100 · 200 · 50 MB"));
        assertTrue(lines[1], lines[1].contains("on PreviewShowActivity"));
        assertTrue(lines[2], lines[2].contains("1 reading:"));
    }

    @Test
    public void aRunWithOnlyMemorySamplesStillReads() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(new JSONObject(String.format(SAMPLE, 1_000_000, 1, 4100, 100L << 20, 200L << 20)));
        window.add(new JSONObject(String.format(SAMPLE, 1_060_000, 2, 4100, 120L << 20, 260L << 20)));
        String section = DiagnosticFindings.memoryTrend(window);
        assertTrue(section, section.contains("2 readings: start 100 · 200 MB"));
        assertTrue(section, section.contains("end 120 · 260 MB"));
        assertTrue("R275: no column of noughts", section.startsWith("Memory trend per session (app heap · native)\n"));
    }
}
