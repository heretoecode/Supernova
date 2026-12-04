package com.archos.mediacenter.video.diagnostics;

import android.app.Application;
import android.os.SystemClock;
import android.widget.FrameLayout;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * G1 and G6 (owner, 4 Dec 2026; BRIEF_0158_D §3). The 4 Dec reports could not say how the last run ended when Android
 * ended it in the background, nor how long the Files tabs took to switch. From those reports' state: a background
 * kill holding 590 MB, and a Library Care switch of 1.2 s while the self-repair ran.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class LastRunAndFilesTabsTest
{
    private Application app;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
    }

    @After
    public void tearDown()
    {
        Diagnostics.setEnabled(app, false);
    }

    private static JSONObject exit(int reason, int importance, long pssKb, long at) throws Exception
    {
        return new JSONObject().put("event", Diagnostics.exitEventName(reason)).put("reason", reason)
            .put("importance", importance).put("pss_kb", pssKb).put("exit_utc_ms", at);
    }

    @Test
    public void theTopLineSaysHowTheLastRunEndedInPlainWordsWithItsMemory() throws Exception
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            exit(10, 100, 300 * 1024, 1000),
            exit(2, 400, 590 * 1024, 2000)));
        String[] lines = text.split("\n");
        assertEquals("Last run ended: Ended by Android while in the background, holding 590 MB", lines[1]);
    }

    @Test
    public void everyReasonHasPlainWordsNeverOnlyANumber() throws Exception
    {
        assertEquals("Last run ended: Closed by you, holding 300 MB",
                     DiagnosticHealthSummary.lastRunEnded(exit(10, 100, 300 * 1024, 1)));
        assertEquals("Last run ended: Ended by Android to free memory while in the background, holding 512 MB",
                     DiagnosticHealthSummary.lastRunEnded(exit(3, 400, 512 * 1024, 1)));
        assertEquals("Last run ended: Crashed (a fault in the video engine)",
                     DiagnosticHealthSummary.lastRunEnded(exit(5, 100, 0, 1)));
        assertEquals("Last run ended: Stopped by you (Force stop)",
                     DiagnosticHealthSummary.lastRunEnded(exit(11, 100, 0, 1)));
        for (int reason = 0; reason <= 16; reason++)
        {
            String line = DiagnosticHealthSummary.lastRunEnded(exit(reason, 400, 0, 1));
            assertTrue(line, line.startsWith("Last run ended: ") && line.length() > 24);
        }
    }

    @Test
    public void aSlowFilesTabIsListedOverItsLimitWithWhatWasRunning() throws Exception
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            new JSONObject().put("event", "files_tab_switch").put("from", "Connections").put("to", "Library Care")
                .put("drawn_ms", 1200).put("background", "SupernovaSelfRepair"),
            new JSONObject().put("event", "files_tab_switch").put("from", "This Device").put("to", "Connections")
                .put("drawn_ms", 140).put("background", "none")));
        assertTrue(text, text.contains(
            "OVER  Files tab Library Care: slowest 1200 ms (Connections → Library Care, background: "
            + "SupernovaSelfRepair; limit 400 ms)"));
        assertTrue(text, text.contains("ok    Files tab Connections: slowest 140 ms"));
        assertTrue(text.indexOf("OVER  Files tab") < text.indexOf("ok    Files tab"));
    }

    @Test
    public void aTabSwitchIsTimedFromTheKeyPressToTheTabDrawn() throws Exception
    {
        android.app.Activity activity = org.robolectric.Robolectric.buildActivity(android.app.Activity.class)
            .setup().get();
        FrameLayout page = new FrameLayout(activity);
        activity.setContentView(page);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        long pressed = SystemClock.elapsedRealtime();
        DiagnosticTimings.filesTabSwitch(page, "This Device", "Connections", pressed);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(120));
        page.getViewTreeObserver().dispatchOnPreDraw();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        String evidence = flight();
        assertTrue(evidence, evidence.contains("\"files_tab_switch\""));
        for (String line : evidence.split("\n"))
        {
            if (!line.contains("files_tab_switch"))
                continue;
            JSONObject event = new JSONObject(line);
            assertEquals("Connections", event.getString("to"));
            assertTrue(event.has("background"));
            assertTrue(event.getLong("drawn_ms") >= 120);
        }
    }

    @Test
    public void onlySupernovasBusyWorkersAreNamed()
    {
        Thread idle = new Thread(() -> { }, "SupernovaEnrichment");
        assertEquals("none", DiagnosticTimings.busy(new Thread[] {idle, Thread.currentThread()}));
    }

    private static String flight() throws Exception
    {
        Object recorder = ReflectionHelpers.getStaticField(Diagnostics.class, "FLIGHT");
        Method snapshot = recorder.getClass().getDeclaredMethod("snapshot", long.class);
        snapshot.setAccessible(true);
        return (String) snapshot.invoke(recorder, SystemClock.elapsedRealtime());
    }
}
