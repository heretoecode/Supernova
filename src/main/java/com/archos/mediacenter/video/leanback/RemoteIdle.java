package com.archos.mediacenter.video.leanback;

import android.os.SystemClock;

/**
 * R4 (owner, 4 Dec 2026): the streaming sweep ran while the owner was using the remote, so pages answered slowly.
 * Every key press anywhere in the app (the pages and the player) is noted here; background work waits until the
 * remote has been still for a few seconds. Work for what is on screen never waits.
 */
public final class RemoteIdle
{
    /** How long the remote must be still before background work goes on. */
    public static final long QUIET_MS = 5000;
    private static volatile long lastKey = -QUIET_MS;

    private RemoteIdle()
    {
    }

    /** A key was pressed. */
    public static void touch()
    {
        lastKey = SystemClock.elapsedRealtime();
    }

    /** When the last key was pressed (elapsed realtime), for timing what a press led to. */
    public static long lastKeyAt()
    {
        return lastKey;
    }

    /** Milliseconds to wait before background work may run: 0 when the remote has been still long enough. */
    public static long waitFor()
    {
        return waitFor(SystemClock.elapsedRealtime(), lastKey);
    }

    /** Pure. */
    static long waitFor(long now, long last)
    {
        long still = now - last;
        return still >= QUIET_MS ? 0 : QUIET_MS - still;
    }

    /** True for jobs that are background work: anything not for the page on screen. Pure. */
    static boolean background(int priority)
    {
        return priority >= PreviewEnrichmentQueue.NEXT;
    }
}
