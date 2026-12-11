package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P116 (report of 10 Dec 2026): of ten focus_lost lines, eight were a panel opening from a Connections row and one was
 * Up into the tabs, both asked for; one was R37, Left jumping to a tab. A slip is now a focus move no key asked for
 * (none in the last 300 ms), or one that lands in the top bar or tabs by any key but Up.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class P116FocusSlipTest
{
    @Test
    public void aPanelOpenedByOkIsNotASlip()
    {
        assertFalse(Diagnostics.slip(40, false, KeyEvent.KEYCODE_DPAD_CENTER));
    }

    @Test
    public void upIntoTheTabsIsNotASlip()
    {
        assertFalse(Diagnostics.slip(60, true, KeyEvent.KEYCODE_DPAD_UP));
    }

    @Test
    public void leftJumpingToATabIsASlip()
    {
        assertTrue(Diagnostics.slip(50, true, KeyEvent.KEYCODE_DPAD_LEFT));
    }

    @Test
    public void focusMovingWithNoKeyIsASlip()
    {
        assertTrue(Diagnostics.slip(2_000, false, KeyEvent.KEYCODE_DPAD_DOWN));
        assertTrue("no key since the app started", Diagnostics.slip(-1, false, 0));
    }
}
