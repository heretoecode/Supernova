package com.archos.mediacenter.video.leanback;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * R46 (11 Dec report): library reads piled up (seven at 19:09–19:10, each about 5 s). R18's lock let only one read
 * run at a time, but every page that waited then made its own read, one after another. Now a request that waited
 * is served by the read that started after it arrived: a burst of requests makes at most one read beyond the one
 * already running, and never two at once.
 */
final class LibraryReadQueue
{
    private final ReentrantLock lock = new ReentrantLock(true);
    private final AtomicLong started = new AtomicLong();
    private volatile long lastGood;

    /** Taken when a request arrives, before it waits. */
    long arrive()
    {
        return started.get();
    }

    void lock()
    {
        lock.lock();
    }

    void unlock()
    {
        lock.unlock();
    }

    /** True when a read that started after this request arrived has finished well: its answer serves this one. */
    boolean servedSince(long ticket)
    {
        return lastGood > ticket;
    }

    /** A read starts (under the lock); returns its number. */
    long begin()
    {
        return started.incrementAndGet();
    }

    /** The read finished and its answer was kept. */
    void succeeded(long read)
    {
        lastGood = Math.max(lastGood, read);
    }
}
