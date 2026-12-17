package com.archos.mediacenter.video.diagnostics;

import android.app.Application;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 0.159.1 step 1 items 3 and 4: the slow-work catcher and memory over a long session. Before this build the report had
 * no "Slow work on screen" section (StrictMode was commented out and never ran in release builds) and the minute
 * memory readings carried neither the screen nor the run of the app, so no per-session trend could be drawn.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class SlowWorkTest
{
    private static StackTraceElement frame(String type, String method, int line)
    {
        return new StackTraceElement(type, method, type + ".java", line);
    }

    @Test
    public void theCallSiteIsTheFirstSupernovaFrameOutsideTheDiagnostics()
    {
        StackTraceElement[] stack = {
            frame("android.os.StrictMode$AndroidBlockGuardPolicy", "onReadFromDisk", 1),
            frame("com.archos.mediacenter.video.diagnostics.Diagnostics", "event", 2),
            frame("com.archos.mediacenter.video.leanback.PreviewPages", "bind", 812),
            frame("android.os.Handler", "dispatchMessage", 3),
        };
        assertEquals("PreviewPages.bind:812", SlowWork.site(stack));
        assertEquals("android", SlowWork.site(new StackTraceElement[] {frame("android.app.Activity", "x", 1)}));
    }

    @Test
    public void sqliteWorkCountsAsDatabase()
    {
        StackTraceElement[] stack = {
            frame("android.database.sqlite.SQLiteConnection", "nativeExecute", 1),
            frame("com.archos.mediacenter.video.leanback.HomeRows", "load", 40),
        };
        assertEquals("database", SlowWork.kind(null, stack));
    }

    @Test
    public void slowWorkOnScreenListsTheWorstFirstWithRepeatsCounted() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(new JSONObject().put("event", "slow_work").put("kind", "file_read")
                       .put("site", "PreviewPages.bind:812").put("screen", "MainActivityLeanback").put("ms", 40)
                       .put("repeats", 0));
        window.add(new JSONObject().put("event", "slow_work").put("kind", "database")
                       .put("site", "HomeRows.load:40").put("screen", "MainActivityLeanback").put("ms", 30)
                       .put("repeats", 4));
        String section = DiagnosticFindings.slowWork(window);
        assertTrue(section, section.startsWith("Slow work on screen (worst first)"));
        int database = section.indexOf("database · HomeRows.load:40: 150 ms in all, 5 times");
        int file = section.indexOf("file_read · PreviewPages.bind:812: 40 ms in all, 1 time");
        assertTrue(section, database > 0 && file > database);
        assertEquals("Slow work on screen: none recorded\n\n", DiagnosticFindings.slowWork(new ArrayList<>()));
        assertTrue(DiagnosticFindings.all(window).startsWith("Slow work on screen"));
    }

    @Test
    public void memoryTrendReadsSessionBySessionWithTheScreenAtThePeak() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(trend("s1", 1000, 100, 200, 50, "MainActivityLeanback"));
        window.add(trend("s1", 2000, 150, 400, 80, "VideoDetailsActivity"));
        window.add(trend("s1", 3000, 120, 300, 60, "PlayerActivity"));
        window.add(trend("s2", 4000, 90, 150, 40, "MainActivityLeanback"));
        String section = DiagnosticFindings.memoryTrend(window);
        String[] lines = section.split("\n");
        assertEquals("Memory trend per session (app heap · native · graphics)", lines[0]);
        assertTrue(lines[1], lines[1].contains("3 readings: start 100 · 200 · 50 MB"));
        assertTrue(lines[1], lines[1].contains("on VideoDetailsActivity; end"));
        assertTrue(lines[2], lines[2].contains("1 reading"));
        assertEquals(3, lines.length);
    }

    @Test
    public void theCatcherIsOnInReleaseBuildsAndOnlyLogs() throws Exception
    {
        String app = read("src/main/java/com/archos/mediacenter/video/CustomApplication.java");
        int install = app.indexOf("SlowWork.install();");
        assertTrue(install > 0);
        assertTrue("not behind a debug switch", app.lastIndexOf("BuildConfig.DEBUG", install) < 0
            || app.lastIndexOf("if (BuildConfig.DEBUG)", install) < app.lastIndexOf("}", install));
        String catcher = read("src/main/java/com/archos/mediacenter/video/diagnostics/SlowWork.java");
        assertTrue(catcher.contains(".penaltyListener("));
        assertFalse(catcher.contains(".penaltyDeath"));
        assertFalse(catcher.contains(".penaltyDialog"));
        assertFalse(catcher.contains(".penaltyFlashScreen"));
        String diagnostics = read("src/main/java/com/archos/mediacenter/video/diagnostics/Diagnostics.java");
        assertTrue(diagnostics.contains("\"screen\",\n                      uiScreen, \"session\", SESSION"));
    }

    private static JSONObject trend(String session, long at, long javaMb, long nativeMb, long graphicsMb,
                                    String screen) throws Exception
    {
        // R201: a run of the app is its process id; "session" is the playback session, empty when nothing plays.
        return new JSONObject().put("event", "performance_trend").put("session", "").put("process", "main")
            .put("pid", session).put("utc_ms", at)
            .put("java_kb", javaMb * 1024).put("native_kb", nativeMb * 1024).put("graphics_kb", graphicsMb * 1024)
            .put("screen", screen);
    }

    private static String read(String path) throws Exception
    {
        return new String(Files.readAllBytes(Path.of(path)), StandardCharsets.UTF_8);
    }
}
