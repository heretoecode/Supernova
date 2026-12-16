package com.archos.mediacenter.video.player;

import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * R55 + R56 (owner, 11 Dec): Preparing playback is drawn whole on its first frame from what is already on the screen.
 * The curtain raised on OK (see {@link PreparingCurtain}) hands its finished picture, logo and badge to the player's
 * own Preparing playback, which draws them at once and waits for nothing. One hand-off at a time, for a short while.
 */
final class PlaybackHandOff
{
    static final long KEEP_MS = 15000;

    static final class Parts
    {
        final Bitmap backdrop;
        final Drawable logo;
        final String rating;

        Parts(Bitmap backdrop, Drawable logo, String rating)
        {
            this.backdrop = backdrop;
            this.logo = logo;
            this.rating = rating == null ? "" : rating;
        }
    }

    private static long videoId = -1;
    private static Parts parts;
    private static long givenAt;

    private PlaybackHandOff()
    {
    }

    static synchronized void give(long id, Bitmap backdrop, Drawable logo, String rating)
    {
        videoId = id;
        parts = new Parts(backdrop != null && !backdrop.isRecycled() ? backdrop : null, logo, rating);
        givenAt = SystemClock.elapsedRealtime();
    }

    /** The parts handed over for this video, or null; taken once. */
    static synchronized Parts take(long id)
    {
        Parts taken = parts;
        boolean fresh = SystemClock.elapsedRealtime() - givenAt <= KEEP_MS;
        boolean same = id >= 0 && id == videoId;
        parts = null;
        videoId = -1;
        return taken != null && fresh && same ? taken : null;
    }
}
