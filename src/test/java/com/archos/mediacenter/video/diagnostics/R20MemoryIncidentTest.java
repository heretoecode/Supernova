package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** R20 (owner, 6 Dec 2026): the app froze holding 1.2 GB and the report had no incident for it. Over 800 MB is one. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R20MemoryIncidentTest
{
    private static final long MB = 1024L * 1024;

    @Test
    public void overEightHundredMegabytesIsAnIncidentOnceInTenMinutes()
    {
        assertTrue(Diagnostics.memoryIncidentDue(30 * MB, 1160 * MB, 600_000, -600_000));
        assertFalse(Diagnostics.memoryIncidentDue(30 * MB, 1160 * MB, 600_000, 300_000));
        assertTrue(Diagnostics.memoryIncidentDue(30 * MB, 1160 * MB, 900_000, 300_000));
        assertFalse(Diagnostics.memoryIncidentDue(120 * MB, 300 * MB, 600_000, -600_000));
    }
}
