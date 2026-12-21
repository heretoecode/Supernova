package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** D11 (0.158.8): a freeze report names the app's own methods and the call each one was waiting in. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class FreezeTraceTest
{
    @Test public void aFreezeTraceKeepsAppFramesAndTheCallTheyWaitIn()
    {
        StackTraceElement[] frames = {
            new StackTraceElement("java.lang.Object", "wait", "Object.java", 1),
            new StackTraceElement("android.database.sqlite.SQLiteConnection", "nativeExecute", "S.java", 2),
            new StackTraceElement("com.archos.mediacenter.video.leanback.details.Example", "bind", "E.java", 3),
            new StackTraceElement("android.view.View", "draw", "View.java", 4),
            new StackTraceElement("android.os.Looper", "loop", "Looper.java", 5),
        };
        String trace = Diagnostics.appFrames(frames);
        assertTrue(trace.contains("SQLiteConnection.nativeExecute"));
        assertTrue(trace.contains("details.Example.bind"));
        assertFalse("frames far from app code are left out", trace.contains("Looper.loop"));
    }

    @Test public void androidStoppingTheScreensDrawingIsNotOurFreeze()
    {
        StackTraceElement stop = new StackTraceElement("android.graphics.HardwareRenderer", "nSetStopped", "H.java", 1);
        StackTraceElement android = new StackTraceElement("android.view.ViewRootImpl", "setWindowStopped", "V.java", 2);
        StackTraceElement ours = new StackTraceElement("com.archos.mediacenter.video.Example", "leave", "E.java", 3);
        assertTrue(Diagnostics.systemStop(new StackTraceElement[] {stop, android}));
        assertFalse("ours when our own code waits", Diagnostics.systemStop(new StackTraceElement[] {ours, stop}));
        assertFalse(Diagnostics.systemStop(new StackTraceElement[] {android}));
    }

    @Test public void theScannersOwnNotesAreNotThePlayersWrites()
    {
        assertTrue(DiagnosticFindings.scannerKey("network_auto_scan_last"));
        assertTrue(DiagnosticFindings.scannerKey("supernova_backup_auto_last"));
        assertFalse(DiagnosticFindings.scannerKey("subtitle_size"));
    }
}
