package com.archos.mediacenter.video.player;

/** Pure admission policy. Every accepted recovery replaces both transport and decoder at a presentation checkpoint. */
public final class NetworkRecoveryPolicy
{
    public static final long LONG_PAUSE_MS = 60000;
    public static final long RETRY_WINDOW_MS = 30000;
    /** So many are made at once; the ones after them wait a little first, for the server may be on its way back. */
    public static final int MAX_RECOVERIES = 2;
    /** A film that stops again after this many isn't the server's doing: the file itself can't be read there. */
    static final int MAX_IN_ALL = 6;
    /** A server that has gone away is given this long to come back before the film is given up (0.161.2, R421). */
    public static final long GIVE_UP_AFTER_MS = 60_000;
    /** One opening may take this long; then it is let go and another tried. */
    static final long ONE_TRY_MS = 30_000;
    static final long BETWEEN_TRIES_MS = 3_000;
    private long pausedAt = -1, windowAt = -1;
    private int attempts;
    private boolean recovering;

    public static boolean readError(int code, int detail)
    {
        return code == -1004 || code == -110 || (code == 1 && (detail == -1004 || detail == -110)) ||
            ((code == 1001 || code == 1003) && detail == 1000);
    }

    /** Whether another opening may put this right: the source failed or stayed silent, not the picture or the sound. */
    static boolean mayComeBack(int code)
    {
        return code == 1 || code == 1001 || code == 1002 || code == 1003 || code == -1004 || code == -110;
    }

    /** Whether there is time for one more try, after so long without the film. */
    static boolean keepTrying(long awayMs)
    {
        return awayMs + BETWEEN_TRIES_MS < GIVE_UP_AFTER_MS;
    }

    /** How long the next opening may take: never past the end of the minute. */
    static long nextTryMs(long awayMs)
    {
        return Math.max(1, Math.min(ONE_TRY_MS, GIVE_UP_AFTER_MS - awayMs));
    }

    public void paused(long now)
    {
        if (pausedAt < 0)
            pausedAt = now;
    }
    public long idleMs(long now)
    {
        return pausedAt < 0 ? 0 : Math.max(0, now - pausedAt);
    }
    public boolean longPause(long now)
    {
        return pausedAt >= 0 && idleMs(now) > LONG_PAUSE_MS;
    }
    public void resumed()
    {
        pausedAt = -1;
    }
    public boolean begin(long now)
    {
        return begin(now, true);
    }

    public boolean begin(long now, boolean readFailure)
    {
        if (recovering)
            return false;
        if (windowAt < 0 || now - windowAt > RETRY_WINDOW_MS)
        {
            windowAt = now;
            attempts = 0;
        }
        if (readFailure)
        {
            if (attempts >= MAX_IN_ALL)
                return false;
            attempts++;
        }
        recovering = true;
        return true;
    }

    /**
     * How long the recovery just begun waits (#394). A server that comes back may drop the line once or twice more;
     * the third stop within half a minute ended the film, though a server has a whole minute to come back.
     */
    long delayMs()
    {
        return attempts > MAX_RECOVERIES ? BETWEEN_TRIES_MS : 0;
    }

    public void finished()
    {
        recovering = false;
    }
    public void reset()
    {
        pausedAt = windowAt = -1;
        attempts = 0;
        recovering = false;
    }
}
