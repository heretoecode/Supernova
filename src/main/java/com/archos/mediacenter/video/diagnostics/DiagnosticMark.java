package com.archos.mediacenter.video.diagnostics;

import android.view.KeyEvent;

/**
 * P121 (1), mark this moment (owner approved 11 Dec): pressing the remote's Menu button three times within a second
 * and a half drops a marker in the report with the page, the focused item and the time, so the owner's notes and
 * videos line up with the report. Pure, for tests.
 */
final class DiagnosticMark
{
    static final int PRESSES = 3;
    static final long WINDOW_MS = 1500;

    private final long[] times = new long[PRESSES];
    private int count;

    /** True on the press that completes the combo; the count then starts again. */
    synchronized boolean press(int keyCode, long uptimeMs)
    {
        if (keyCode != KeyEvent.KEYCODE_MENU)
        {
            count = 0;
            return false;
        }
        if (count > 0 && uptimeMs - times[0] > WINDOW_MS)
        {
            int kept = 0;
            for (int i = 0; i < count; i++)
                if (uptimeMs - times[i] <= WINDOW_MS)
                    times[kept++] = times[i];
            count = kept;
        }
        times[count++] = uptimeMs;
        if (count < PRESSES)
            return false;
        count = 0;
        return true;
    }
}
