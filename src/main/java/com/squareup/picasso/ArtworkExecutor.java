package com.squareup.picasso;

import android.net.NetworkInfo;

/**
 * R270 (0.159.5): Picasso's own queue, which takes a picture a card is showing before one loaded ahead of its card
 * (Priority.LOW). The plain two-thread pool used before took them strictly in the order asked, so a card could wait
 * behind every picture loaded ahead. Still two threads whatever the network, to leave the screen room to draw. In
 * Picasso's package because its queue is not public.
 */
public final class ArtworkExecutor extends PicassoExecutorService
{
    private static final int THREADS = 2;

    public ArtworkExecutor()
    {
        setCorePoolSize(THREADS);
        setMaximumPoolSize(THREADS);
    }

    @Override
    void adjustThreadCount(NetworkInfo info)
    {
        // Always two threads.
    }
}
