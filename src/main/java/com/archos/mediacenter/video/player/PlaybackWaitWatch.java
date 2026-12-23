package com.archos.mediacenter.video.player;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/**
 * Looks at the film while it plays or while something is awaited, and passes on when the loading ring shows (R352)
 * and when the film stopped to fill up (R353). A paused film that waits for nothing isn't looked at.
 */
final class PlaybackWaitWatch implements Runnable
{
    /** What is looked at, and who is told. */
    interface Film
    {
        PlaybackWait.Look look();

        void waits(boolean ring);

        void fills(boolean filling, long since);
    }

    private static final long EVERY_MS = 500;
    private static final long WAITING_EVERY_MS = 100;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PlaybackWait wait = new PlaybackWait();
    private final Film film;

    PlaybackWaitWatch(Film film)
    {
        this.film = film;
    }

    /** The film plays, was moved, or is being opened again: look now, and go on looking. */
    void begin()
    {
        handler.removeCallbacks(this);
        handler.post(this);
    }

    /** No film any more. */
    void end()
    {
        handler.removeCallbacks(this);
        boolean shown = wait.ring();
        wait.reset();
        if (shown)
            film.waits(false);
    }

    @Override public void run()
    {
        boolean shown = wait.ring();
        boolean filled = wait.filling();
        PlaybackWait.Look look = film.look();
        wait.look(SystemClock.elapsedRealtime(), look);
        if (wait.ring() != shown)
            film.waits(!shown);
        if (wait.filling() != filled)
            film.fills(!filled, wait.stoodSince());
        if (!PlaybackWait.settled(look))
            handler.postDelayed(this, wait.waiting() ? WAITING_EVERY_MS : EVERY_MS);
    }
}
