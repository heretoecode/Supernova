package com.archos.mediacenter.video.leanback;

import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * R46 (11 Dec report): library reads piled up (seven at 19:09–19:10, each about 5 s). R18's lock let only one read
 * run at a time, but every page that waited then made its own read, one after another. Now a request that waited
 * is served by the read that started after it arrived: a burst of requests makes at most one read beyond the one
 * already running, and never two at once.
 *
 * R111/R165 (Brief H item 12): a new request replaces a waiting one. Each request joins the waiting list; when it
 * gets its turn while a newer request is still waiting, it steps aside so the newest request makes the one read,
 * and the older one is then served by that read (the newest answer, never an older one).
 */
final class LibraryReadQueue
{
    private final ReentrantLock lock = new ReentrantLock(true);
    private final AtomicLong started = new AtomicLong();
    private volatile long lastGood;
    private final AtomicLong arrivals = new AtomicLong();
    private final ConcurrentSkipListSet<Long> waiting = new ConcurrentSkipListSet<>();

    /** Taken when a request arrives, before it waits. */
    long arrive()
    {
        return started.get();
    }

    /** A request joins the waiting list; returns its place, to pass to newerWaiting and leave. */
    long join()
    {
        long place = arrivals.incrementAndGet();
        waiting.add(place);
        return place;
    }

    /** True when a request that arrived after this one is still waiting: this one steps aside for it. */
    boolean newerWaiting(long place)
    {
        return waiting.higher(place) != null;
    }

    /** The request has its answer, or makes the read: it is no longer waiting. */
    void leave(long place)
    {
        waiting.remove(place);
    }

    /**
     * Holding the lock, hands the turn to a newer waiting request and waits for it to finish. Returns with the lock
     * held again. Only called while a newer request is waiting (newerWaiting).
     */
    void stepAside()
    {
        lock.unlock();
        Thread.yield();
        lock.lock();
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
