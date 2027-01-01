package com.archos.mediacenter.video.player;

/**
 * Where the film was last sent, until its picture is there (R487). The engine's own clock goes on naming the old place
 * meanwhile, so a line that had to be opened again brought the film back to where it was before the jump.
 */
final class PendingJump
{
    /** The engine gave the jump up: for so long the film is still meant to be there, after that it has played on. */
    static final long AFTER_A_FAILURE_MS = 60_000;

    private int target = -1;
    private long failedAt = -1;

    void asked(int position)
    {
        target = position;
        failedAt = -1;
    }

    void made()
    {
        target = -1;
        failedAt = -1;
    }

    void failed(long now)
    {
        if (target >= 0)
            failedAt = now;
    }

    /** -1 when no jump is under way. */
    int target(long now)
    {
        if (failedAt >= 0 && now - failedAt > AFTER_A_FAILURE_MS)
            made();
        return target;
    }
}
