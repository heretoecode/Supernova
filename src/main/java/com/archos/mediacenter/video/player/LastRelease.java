package com.archos.mediacenter.video.player;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.medialib.IMediaPlayer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * R484 (#413): taking an engine down can last a second, for instance while it still waits for a server. On the way
 * out of the player nobody needs to wait for that, so it happens beside the page that comes up. The next film begins
 * only once it is done: two engines must not ask for the one decoder and the one sound output.
 */
final class LastRelease
{
    /** Most engines are gone by then, so that the picture's surface goes after them; no one sees so short a wait. */
    private static final long SHORT_MS = 80;
    private static final long LONGEST_MS = 8_000;
    private static final ExecutorService RELEASING =
        Executors.newSingleThreadExecutor(work -> new Thread(work, "SupernovaPlayerRelease"));
    private static volatile CountDownLatch last = new CountDownLatch(0);

    private LastRelease()
    {
    }

    /** Takes it down on a thread of its own, and waits for that only as long as nobody notices. */
    static void begin(IMediaPlayer player)
    {
        CountDownLatch done = new CountDownLatch(1);
        last = done;
        RELEASING.execute(() -> {
            try
            {
                player.release();
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("player_release_failed", failure);
            }
            finally
            {
                done.countDown();
            }
        });
        gone(SHORT_MS);
    }

    /** Before the next film is opened; never on the main thread. */
    static void await()
    {
        gone(LONGEST_MS);
    }

    /** Whether the last engine is down, after waiting for it at most so long. */
    static boolean gone(long ms)
    {
        try
        {
            return last.await(ms, TimeUnit.MILLISECONDS);
        }
        catch (InterruptedException asked)
        {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
