package com.squareup.picasso;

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
        super.setCorePoolSize(THREADS);
        super.setMaximumPoolSize(THREADS);
    }

    /** Picasso sets the number by the kind of network; here it is always two. */
    @Override
    public void setCorePoolSize(int ignored)
    {
        super.setCorePoolSize(THREADS);
    }

    @Override
    public void setMaximumPoolSize(int ignored)
    {
        super.setMaximumPoolSize(THREADS);
    }
}
