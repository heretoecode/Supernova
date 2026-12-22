package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * P50 (owner approved): recording costs almost nothing on the calling thread. The "last operation" preference was
 * written on every event; it is now written only when it changes, at most once a second.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P50CheapRecordingTest
{
    @Test
    public void theLastOperationIsSavedRarely()
    {
        assertTrue("first change is saved", Diagnostics.saveOperation("startup", "scan_started", 0, 5_000));
        assertFalse("unchanged is never saved", Diagnostics.saveOperation("scan_started", "scan_started", 0, 5_000));
        assertFalse("not twice in a second", Diagnostics.saveOperation("a", "b", 5_000, 5_400));
        assertTrue("a second later it is", Diagnostics.saveOperation("a", "b", 5_000, 6_000));
    }

    /**
     * 0.159.5: while an error's files were being written, the next event (a key press on the screen's own thread)
     * waited for the same lock. The files here can't be written at all until the test lets go.
     */
    @Test
    public void anEventNeverWaitsForAnIncidentToBeWritten() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        Diagnostics.install(app);
        Diagnostics.setEnabled(app, true);
        Object files = ReflectionHelpers.getStaticField(Diagnostics.class, "LOCK");
        ExecutorService screen = Executors.newSingleThreadExecutor();
        try
        {
            synchronized (files)
            {
                Diagnostics.event("made_up_failed", "outcome", "test");
                Thread.sleep(300);
                Future<?> pressed = screen.submit(() -> Diagnostics.event("made_up_key", "key", "down"));
                pressed.get(60, TimeUnit.SECONDS);
            }
        }
        finally
        {
            screen.shutdownNow();
        }
    }

    @Test
    public void aPlainWordSkipsTheSearchesAndNothingElseDoes()
    {
        for (String word : new String[] {"ready", "home.row", "FHD", "-1", "SocketTimeoutException", "a_b-c,d;e'f"})
        {
            assertTrue(word, DiagnosticRedactor.plain(word));
            assertEquals(word, DiagnosticRedactor.clean(word));
        }
        for (String text : new String[] {"/storage/film", "sftp://host.test/film", "password=abc", "token:abc",
                                         "Bearer abcdef", "two words", "line\nbreak", "caf\u00e9"})
            assertFalse(text, DiagnosticRedactor.plain(text));
    }

    @Test
    public void whatAnEventCostsTheScreen()
    {
        Application app = RuntimeEnvironment.getApplication();
        Diagnostics.install(app);
        Diagnostics.setEnabled(app, true);
        int events = 4000;
        long started = 0;
        for (int i = -events; i < events; i++)
        {
            if (i == 0)
                started = System.nanoTime();
            Diagnostics.event("made_up_step", "screen", "home", "row", "continue", "style", "ROW", "outcome", "shown",
                              "source_type", "local", "ms", i);
        }
        System.out.println("P50 cost of one event: " + (System.nanoTime() - started) / events / 1000f + " µs");
    }
}
