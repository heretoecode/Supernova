package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;

/**
 * #312: how fast the TV draws now. With the film's own rate on (23.976 pictures a second) each picture takes 42 ms:
 * judged as at 60, nearly every one of them was late. While the TV changes its mode the screen is black and waits,
 * which is no freeze of the app's.
 */
public final class ScreenRate
{
    static final double USUAL_HZ = 60;
    /** A TV that has not finished changing by now is not going to. */
    static final long CHANGE_LASTS_MS = 5_000;
    /** At 60 pictures a second a picture later than 32 ms has missed its turn: 1.92 pictures' time, at any rate. */
    private static final double LATE_PICTURES = 1.92;

    private static volatile double hz = USUAL_HZ;
    /** The rate outside the player. */
    private static volatile double atRest = USUAL_HZ;
    private static volatile long changeAsked;
    private static volatile long lastChangeMs = -1;

    private ScreenRate()
    {
    }

    static void watch(Context context)
    {
        DisplayManager displays = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        if (displays == null)
            return;
        read(displays);
        atRest = hz;
        displays.registerDisplayListener(new DisplayManager.DisplayListener()
        {
            @Override
            public void onDisplayAdded(int id)
            {
            }

            @Override
            public void onDisplayRemoved(int id)
            {
            }

            @Override
            public void onDisplayChanged(int id)
            {
                if (id == Display.DEFAULT_DISPLAY)
                    read(displays);
            }
        }, new Handler(Looper.getMainLooper()));
    }

    private static void read(DisplayManager displays)
    {
        Display tv = displays.getDisplay(Display.DEFAULT_DISPLAY);
        if (tv != null)
            is(tv.getRefreshRate());
    }

    /** The TV draws at this rate now. */
    public static void is(double now)
    {
        if (now < 10 || Math.abs(now - hz) < 0.01)
            return;
        double before = hz;
        hz = now;
        long asked = changeAsked;
        long took = asked == 0 ? -1 : SystemClock.uptimeMillis() - asked;
        changeAsked = 0;
        lastChangeMs = took;
        Diagnostics.event("tv_mode_change", "from_hz", before, "to_hz", now, "ms", took);
    }

    /** Supernova has asked the TV to change its mode. */
    private static void changeAsked()
    {
        changeAsked = SystemClock.uptimeMillis();
        lastChangeMs = -1;
    }

    /** The player asks for the film's own rate. */
    public static void changeAskedForFilm()
    {
        atRest = hz;
        changeAsked();
    }

    /** The player's own mode goes with its page: the TV changes back, black once more. */
    static void playerLeft()
    {
        if (Math.abs(hz - atRest) >= 0.01)
            changeAsked();
    }

    /** The TV has not changed yet, or is still black from it. */
    static boolean changing()
    {
        long asked = changeAsked;
        return asked > 0 && SystemClock.uptimeMillis() - asked < CHANGE_LASTS_MS;
    }

    /** How long the change just made took, for the play it was made for; 0 when there was none. */
    public static long takeChange()
    {
        long took = Math.max(0, lastChangeMs);
        lastChangeMs = -1;
        return took;
    }

    static double hz()
    {
        return hz;
    }

    /** A picture that comes later than this is a slow one. Pure. */
    static long lateNanos(double hz)
    {
        return Math.round(LATE_PICTURES * 1_000_000_000 / hz);
    }

    /** A press is answered in time when its picture is out by now: 100 ms at 60, with slower pictures' own time added. */
    static long answerMs(double hz)
    {
        return Math.max(RemoteDelay.LIMIT_MS, Math.round(60 + 2.4 * 1000 / hz));
    }
}
