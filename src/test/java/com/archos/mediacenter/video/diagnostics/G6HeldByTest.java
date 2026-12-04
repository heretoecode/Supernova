package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * G6 (DIAGNOSTICS_0158_19, R13): the 4 Dec report named "SupernovaDiagnostics" as the background work behind a 4 s
 * Library Care switch, when the main thread itself was frozen in the match check. The recorder is never the work;
 * a slow switch with nothing else running names the main thread and what it was doing.
 */
public class G6HeldByTest
{
    @Test
    public void theRecorderIsNeverNamedAsBackgroundWork()
    {
        Thread recorder = new Thread(() -> { }, "SupernovaDiagnostics");
        assertEquals("none", DiagnosticTimings.busy(new Thread[] {recorder}));
    }

    @Test
    public void aSlowSwitchNamesWhatHeldIt()
    {
        assertEquals("none", DiagnosticTimings.heldBy(120, "none", "drawing Library Care"));
        assertEquals("main thread: drawing Library Care",
                     DiagnosticTimings.heldBy(4107, "none", "drawing Library Care"));
        assertEquals("main thread", DiagnosticTimings.heldBy(900, "none", ""));
        assertEquals("background: MediaScanner", DiagnosticTimings.heldBy(900, "MediaScanner", "drawing Connections"));
    }
}
