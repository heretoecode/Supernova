package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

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
}
