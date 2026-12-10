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
    public void enable()
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        Diagnostics.clearAll(app);
        ReflectionHelpers.setStaticField(DiagnosticTimings.class, "startupReported", false);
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

    @Test
    public void startUpLinesAreKeptWithTheImportantEvents()
    {
        assertTrue(Diagnostics.important("startup_ready"));
        assertTrue(Diagnostics.important("startup_focus_ready"));
    }
}
