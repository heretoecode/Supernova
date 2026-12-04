package com.archos.mediacenter.video.player;

import android.view.KeyEvent;
import android.view.View;

import java.lang.ref.WeakReference;

/**
 * P92 (REVIEW_0158_18; BRIEF_0158_E §3): while Preparing playback shows, nothing is drawn over it. A key pressed while
 * it loaded brought up the controls with 00:00:00 and a second title block a few pixels off the first. Until the
 * first picture, the controls never show; Back cancels and returns, volume works, any other key does nothing.
 */
public final class PreparingGate
{
    private static WeakReference<View> preparing = new WeakReference<>(null);

    private PreparingGate()
    {
    }

    /** The Preparing playback screen of the player now open. */
    public static void watch(View view)
    {
        preparing = new WeakReference<>(view);
    }

    /** True while Preparing playback is on the screen. */
    public static boolean holds()
    {
        View view = preparing.get();
        return view != null && view.getVisibility() == View.VISIBLE && view.isAttachedToWindow();
    }

    /** True for a key that does nothing while Preparing playback shows: all but Back and the volume keys. */
    public static boolean holdsKey(int keyCode)
    {
        switch (keyCode)
        {
        case KeyEvent.KEYCODE_BACK:
        case KeyEvent.KEYCODE_ESCAPE:
        case KeyEvent.KEYCODE_VOLUME_UP:
        case KeyEvent.KEYCODE_VOLUME_DOWN:
        case KeyEvent.KEYCODE_VOLUME_MUTE:
        case KeyEvent.KEYCODE_HOME:
            return false;
        default:
            return true;
        }
    }
}
