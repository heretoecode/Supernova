package com.archos.mediacenter.video.player;

/**
 * R16 (DIAGNOSTICS_0158_19, fourth report; owner, 4 Dec 2026): in 7 minutes of one episode the viewed ranges were
 * written to settings 472 times, about once a second. They are kept in memory and written on pause, stop and leaving,
 * and otherwise at most every 30 seconds. Pure, for tests.
 */
final class CoverageWrites
{
    static final long EVERY_MS = 30_000L;
    private long writtenAt = -1;
    private boolean dirty;

    /** A new sample changed the ranges (kept in memory). The first starts the 30 s clock. */
    void changed(long now)
    {
        dirty = true;
        if (writtenAt < 0)
            writtenAt = now;
    }

    /** True when a periodic checkpoint is to write settings now: 30 s since the last write. */
    boolean due(long now)
    {
        if (writtenAt < 0)
        {
            writtenAt = now;
            return false;
        }
        return now - writtenAt >= EVERY_MS;
    }

    /** Pause, stop or leaving: true when there is something not yet written. */
    boolean flush()
    {
        return dirty;
    }

    /** The ranges were written. */
    void written(long now)
    {
        writtenAt = now;
        dirty = false;
    }

    /** Settings were written at a checkpoint (with or without new ranges): the next is 30 s away. */
    void checkpointed(long now)
    {
        writtenAt = now;
    }

    /** A new video. */
    void reset()
    {
        writtenAt = -1;
        dirty = false;
    }
}
