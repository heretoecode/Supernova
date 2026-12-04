package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.archos.mediaprovider.video.ScanRest;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * P96 (REVIEW_0158_19; BRIEF_0158_E §1.5). The owner's log (10:16–10:36): the seedbox scanned at start, then by the
 * timer at 10:22, 10:26 and 10:32, twice each from two processes, and a local scan after saving a backup and a
 * report. No rule stopped a source being scanned again soon. ScanRest did not exist before this build (fails before:
 * it does not compile); after, the rules hold.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class P96ScanRestTest
{
    private static final long HOUR = 60L * 60 * 1000;
    private static final long NOW = 1_000L * HOUR;

    @Test
    public void anAutomaticScanRestsSixHoursAfterTheLast()
    {
        assertTrue("10:26 after 10:22", ScanRest.holds(NOW, NOW - 4 * 60_000L, 0));
        assertTrue(ScanRest.holds(NOW, NOW - 5 * HOUR, 0));
        assertFalse("six hours on, it scans", ScanRest.holds(NOW, NOW - 6 * HOUR, 0));
        assertFalse("never scanned: it scans", ScanRest.holds(NOW, 0, 0));
    }

    @Test
    public void noAutomaticScanWhileAVideoPlays()
    {
        assertTrue(ScanRest.holds(NOW, NOW - 7 * HOUR, NOW - 20 * 60_000L));
        assertFalse("a mark left by a crash long ago is ignored", ScanRest.holds(NOW, NOW - 7 * HOUR, NOW - 13 * HOUR));
    }

    @Test
    public void theMarksAreSharedThroughFiles()
    {
        Application app = RuntimeEnvironment.getApplication();
        ScanRest.playing(app, false);
        new java.io.File(app.getFilesDir(), "supernova-scan-started").delete();
        assertFalse(ScanRest.holdsAutomatic(app));
        ScanRest.started(app);
        assertTrue("just scanned: the timer and a return to the app wait", ScanRest.holdsAutomatic(app));
        new java.io.File(app.getFilesDir(), "supernova-scan-started").delete();
        ScanRest.playing(app, true);
        assertTrue(ScanRest.holdsAutomatic(app));
        ScanRest.playing(app, false);
        assertFalse(ScanRest.holdsAutomatic(app));
    }

    @Test
    public void oneProcessStartsAScanAtATime()
    {
        Application app = RuntimeEnvironment.getApplication();
        boolean[] inner = {true};
        boolean outer = ScanRest.alone(app, () -> inner[0] = ScanRest.alone(app, () -> { }));
        assertTrue(outer);
        assertFalse("a second start while the first holds the lock is skipped", inner[0]);
    }
}
