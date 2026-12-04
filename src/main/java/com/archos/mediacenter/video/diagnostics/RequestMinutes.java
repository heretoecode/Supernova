package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * G2 (owner, 4 Dec 2026; BRIEF_0158_D §3): the streaming sweep wrote seven or eight events for every request, so 300
 * requests pushed the earlier minutes out of the routine logs and the 4 Dec reports lost what came before. Requests
 * are now counted, and one line a minute says how many there were, to which service, the slowest, the failures and
 * the "not on TMDB" answers. A real failure (not a 404, not offline) still writes its own event.
 */
public final class RequestMinutes
{
    static final long MINUTE_MS = 60_000;
    private static final ScheduledExecutorService LATER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaRequestMinutes");
        thread.setDaemon(true);
        return thread;
    });

    /** One minute's requests. */
    static final class Minute
    {
        final long index;
        final Map<String, Integer> services = new TreeMap<>();
        int requests;
        int failures;
        int notFound;
        long slowestMs;
        String slowestService = "";

        Minute(long index)
        {
            this.index = index;
        }

        Object[] fields()
        {
            StringBuilder split = new StringBuilder();
            for (Map.Entry<String, Integer> service : services.entrySet())
            {
                if (split.length() > 0)
                    split.append(' ');
                split.append(service.getKey()).append('=').append(service.getValue());
            }
            return new Object[] {"requests", requests, "services", split.toString(), "slowest_ms", slowestMs,
                                 "slowest_service", slowestService, "failures", failures, "not_found", notFound};
        }
    }

    private static Minute current;
    private static boolean flushBooked;

    private RequestMinutes()
    {
    }

    /**
     * Adds one request to its minute. Returns the minute before it when this request starts a new one (to be written),
     * else null. Pure but for the running minute.
     */
    static synchronized Minute add(long now, String service, long durationMs, boolean failed, boolean notFound)
    {
        long index = now / MINUTE_MS;
        Minute finished = null;
        if (current != null && current.index != index)
        {
            finished = current;
            current = null;
        }
        if (current == null)
            current = new Minute(index);
        current.requests++;
        current.services.merge(service == null ? "other" : service, 1, Integer::sum);
        if (failed)
            current.failures++;
        if (notFound)
            current.notFound++;
        if (durationMs > current.slowestMs)
        {
            current.slowestMs = durationMs;
            current.slowestService = service == null ? "other" : service;
        }
        return finished;
    }

    /** The running minute, taken out if it has ended by {@code now} (or always, with force). */
    static synchronized Minute takeIfEnded(long now, boolean force)
    {
        if (current == null || (!force && current.index == now / MINUTE_MS))
            return null;
        Minute finished = current;
        current = null;
        return finished;
    }

    /** Counts one request; a minute's line is written when the minute ends. */
    public static void record(String service, long durationMs, boolean failed, boolean notFound)
    {
        long now = SystemClock.elapsedRealtime();
        write(add(now, service, durationMs, failed, notFound));
        book();
    }

    private static synchronized void book()
    {
        if (flushBooked)
            return;
        flushBooked = true;
        LATER.schedule(() -> {
            synchronized (RequestMinutes.class)
            {
                flushBooked = false;
            }
            write(takeIfEnded(SystemClock.elapsedRealtime(), false));
            if (takeWaiting())
                book();
        }, MINUTE_MS + 1000, TimeUnit.MILLISECONDS);
    }

    private static synchronized boolean takeWaiting()
    {
        return current != null;
    }

    /** Writes whatever the running minute holds now, e.g. before a report is made. */
    public static void flush()
    {
        write(takeIfEnded(0, true));
    }

    private static void write(Minute minute)
    {
        if (minute != null && minute.requests > 0)
            Diagnostics.event("metadata_requests_summary", minute.fields());
    }

    /** Tests: forget the running minute. */
    public static synchronized void reset()
    {
        current = null;
    }
}
