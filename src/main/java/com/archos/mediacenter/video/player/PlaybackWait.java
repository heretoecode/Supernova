package com.archos.mediacenter.video.player;

/**
 * Whether the film is waiting: for the picture of a seek, for its connection, or for more of the film to come in.
 * It says when the loading ring shows (R352) and when the film stopped to fill up (R353). No clock, no player: each
 * look at the film is told to it.
 */
final class PlaybackWait
{
    /** A shorter wait shows no ring: it would only blink. */
    static final long RING_AFTER_MS = 500;
    /** Standing still this long with nothing left to play is a stop to fill up. */
    static final long FILLING_AFTER_MS = 1_000;
    /** The film has gone on by itself this long: whatever was awaited has come, told or not. */
    static final long GONE_ON_MS = 1_000;
    /** A seek's picture that hasn't come by now won't: the ring doesn't turn for ever over a paused film. */
    static final long LONGEST_SEEK_MS = 30_000;

    /** The film at one moment. */
    record Look(boolean playing, Object seek, boolean reopening, long dryMs, long positionMs)
    {
    }

    /** No film to look at. */
    static final Look NOTHING = new Look(false, null, false, 0, 0);
    private static final long NEVER = -1;
    private long lookedAt = NEVER;
    private long position = NEVER;
    private long stoodSince = NEVER;
    private long goingSince = NEVER;
    private long seekAt = NEVER;
    private long waitingSince = NEVER;
    private Object seek;
    private boolean playing;
    private boolean ring;
    private boolean filling;

    /** Show the ring: the film has waited long enough to say so. */
    boolean ring()
    {
        return ring;
    }

    /** The film has nothing left to play and its picture stands still. */
    boolean filling()
    {
        return filling;
    }

    /** Since when the picture has stood still. */
    long stoodSince()
    {
        return stoodSince;
    }

    /** Something is awaited, whether or not the ring shows yet. */
    boolean waiting()
    {
        return waitingSince != NEVER;
    }

    /** There is nothing to look for until the film plays, is moved or is opened again. */
    static boolean settled(Look film)
    {
        return !film.playing && film.seek == null && !film.reopening;
    }

    void look(long now, Look film)
    {
        if (film.seek != seek)
        {
            seek = film.seek;
            seekAt = now;
            goingSince = NEVER;
        }
        followPicture(now, film.positionMs);
        if (film.playing != playing)
        {
            playing = film.playing;
            stoodSince = now;
        }
        long stood = now - stoodSince;
        boolean due = seek != null && now - seekAt < LONGEST_SEEK_MS;
        if (!film.reopening)
            filling = playing && seek == null &&
                      (filling ? stood > 0 : film.dryMs >= FILLING_AFTER_MS && stood >= FILLING_AFTER_MS);
        boolean dry = playing && film.dryMs >= RING_AFTER_MS && stood >= RING_AFTER_MS;
        boolean goneOn = goingSince != NEVER && now - goingSince >= GONE_ON_MS;
        if (goneOn || !(due || film.reopening || dry || filling))
            waitingSince = NEVER;
        else if (waitingSince == NEVER)
            waitingSince = dry || filling ? stoodSince : now;
        ring = waitingSince != NEVER && now - waitingSince >= RING_AFTER_MS;
    }

    /** Going on is a step no longer than the film could have played; a jump is a seek, not the film. */
    private void followPicture(long now, long shown)
    {
        long passed = lookedAt == NEVER ? 0 : now - lookedAt;
        long step = position == NEVER ? 0 : shown - position;
        if (position == NEVER || step != 0)
            stoodSince = now;
        if (step <= 0 || step > passed * 4 + RING_AFTER_MS)
            goingSince = NEVER;
        else if (goingSince == NEVER)
            goingSince = now;
        position = shown;
        lookedAt = now;
    }

    /** Another film, or none. */
    void reset()
    {
        lookedAt = NEVER;
        position = NEVER;
        stoodSince = NEVER;
        goingSince = NEVER;
        seekAt = NEVER;
        waitingSince = NEVER;
        seek = null;
        playing = false;
        ring = false;
        filling = false;
    }
}
