package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.SystemClock;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * R38 (owner's report, 10 Dec 2026): no startup_ready or startup_focus_ready since 7 Dec, on three cold starts. A
 * start-up is now never missing: if Home has not reported 30 s after the main screen opened, the start-up is logged
 * from the window's first frame with the step Home stopped at; a start whose beginning isn't known is logged too; and
 * both lines are kept with the important events.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R38StartupLoggedTest
{
    private Application app;

    @Before
    public void enable() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        Diagnostics.clearAll(app);
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "startupReported", false);
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "firstScreen", "");
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "firstScreenAt", 0L);
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "checkPosted", false);
    }

    @After
    public void disable()
    {
        Diagnostics.setEnabled(app, false);
    }

    private static List<JSONObject> lines(String event) throws Exception
    {
        Object flight = ReflectionHelpers.getStaticField(Diagnostics.class, "FLIGHT");
        Method snapshot = flight.getClass().getDeclaredMethod("snapshot", long.class);
        snapshot.setAccessible(true);
        List<JSONObject> found = new ArrayList<>();
        for (String line : ((String) snapshot.invoke(flight, SystemClock.elapsedRealtime())).split("\n"))
        {
            if (line.isEmpty())
                continue;
            JSONObject record = new JSONObject(line);
            if (record.optString("event").equals(event))
                found.add(record);
        }
        return found;
    }

    @Test
    public void aStartUpHomeNeverReportsIsStillLoggedWithWhereHomeStopped() throws Exception
    {
        DiagnosticTimings.homeStep("waiting for Home's rows");
        DiagnosticTimings.startupCheck();
        List<JSONObject> ready = lines("startup_ready");
        assertEquals("one start-up line", 1, ready.size());
        assertEquals("cold", ready.get(0).optString("start"));
        assertEquals("waiting for Home's rows", ready.get(0).optString("home_reached"));
        DiagnosticTimings.startupCheck();
        assertEquals("never twice", 1, lines("startup_ready").size());
    }

    @Test
    public void homeReadyAlwaysWritesTheStartUp() throws Exception
    {
        DiagnosticTimings.homeReady(null);
        assertEquals(1, lines("startup_ready").size());
        DiagnosticTimings.startupCheck();
        assertEquals("the check adds nothing once Home reported", 1, lines("startup_ready").size());
    }

    /** R38 narrowed (owner, 10 Dec): the player opened first from the TV's home screen, Home never shown. */
    @Test
    public void aStartThatOpensAnotherScreenFirstIsLoggedByTheCheck() throws Exception
    {
        org.robolectric.android.controller.ActivityController<android.app.Activity> player =
            org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup();
        DiagnosticTimings.firstScreen(player.get());
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(java.time.Duration.ofMillis(DiagnosticTimings.STARTUP_CHECK_MS + 1000));
        List<JSONObject> ready = lines("startup_ready");
        assertEquals("the check ran from the main thread's queue", 1, ready.size());
        assertEquals("Activity", ready.get(0).optString("first_screen"));
        player.destroy();
    }

    /** R38 narrowed: the window closing before the check no longer loses it. */
    @Test
    public void theCheckRunsEvenIfTheFirstWindowClosed() throws Exception
    {
        org.robolectric.android.controller.ActivityController<android.app.Activity> first =
            org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup();
        DiagnosticTimings.firstScreen(first.get());
        first.pause().stop().destroy();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(java.time.Duration.ofMillis(DiagnosticTimings.STARTUP_CHECK_MS + 1000));
        assertEquals(1, lines("startup_ready").size());
    }

    /** R38 narrowed: a process a scan had started long before is timed from its first screen, and says so. */
    @Test
    public void aProcessAlreadyRunningIsTimedFromItsFirstScreen()
    {
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "firstScreenAt", 60_000L);
        assertEquals("already_running", DiagnosticTimings.process(1_000L));
        assertEquals(60_000L, DiagnosticTimings.coldStart(1_000L));
        assertEquals("launch", DiagnosticTimings.process(58_000L));
        assertEquals(58_000L, DiagnosticTimings.coldStart(58_000L));
    }

    @Test
    public void startUpLinesAreKeptWithTheImportantEvents()
    {
        assertTrue(Diagnostics.important("startup_ready"));
        assertTrue(Diagnostics.important("startup_focus_ready"));
    }
}
