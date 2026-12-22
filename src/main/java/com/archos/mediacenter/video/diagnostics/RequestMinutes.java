package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;

import com.archos.medialib.ServiceCalls.Outcome;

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
 *
 * 0.160.6: each service (TMDB, Trakt, OMDb, IntroDB, JustWatch) also has a line of its own that minute, with its
 * answer time, its failures and how often it refused for being asked too much ({@link OnlineServices} reads them).
 */
public final class RequestMinutes
{
    static final long MINUTE_MS = 60_000;
    private static final ScheduledExecutorService LATER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaRequestMinutes");
        thread.setDaemon(true);
        return thread;
    });

    /** What a service answers when it is asked too often. */
    static final int TOO_MANY = 429;

    /** One service's answers in one minute. */
    static final class Service
    {
        int requests;
        int failures;
        int tooBusy;
        int notFound;
        int offline;
        long totalMs;
        long slowestMs;

        Object[] fields(String name)
        {
            return new Object[] {"service", name, "requests", requests, "total_ms", totalMs, "slowest_ms", slowestMs,
                                 "failures", failures, "too_busy", tooBusy, "not_found", notFound, "offline", offline};
        }
    }

    /** One minute's requests. */
    static final class Minute
    {
        final long index;
        final Map<String, Service> services = new TreeMap<>();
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
            for (Map.Entry<String, Service> service : services.entrySet())
            {
                if (split.length() > 0)
                    split.append(' ');
                split.append(service.getKey()).append('=').append(service.getValue().requests);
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
    static synchronized Minute add(long now, String service, int status, long durationMs, Outcome outcome)
    {
        long index = now / MINUTE_MS;
        Minute finished = null;
        if (current != null && current.index != index)
        {
            finished = current;
            current = null;
        }
        // Stopped from our side (the page was left): the service was never given the time to answer.
        if (outcome == Outcome.CANCELLED)
            return finished;
        if (current == null)
            current = new Minute(index);
        String name = service == null ? "other" : service;
        Service one = current.services.computeIfAbsent(name, k -> new Service());
        current.requests++;
        one.requests++;
        if (outcome == Outcome.OFFLINE)
        {
            one.offline++;
            return finished;
        }
        if (status == 404)
        {
            one.notFound++;
            current.notFound++;
        }
        else if (status == TOO_MANY)
        {
            one.tooBusy++;
        }
        else if (outcome == Outcome.FAILED || status >= 400)
        {
            one.failures++;
            current.failures++;
        }
        one.totalMs += durationMs;
        one.slowestMs = Math.max(one.slowestMs, durationMs);
        if (durationMs > current.slowestMs)
        {
            current.slowestMs = durationMs;
            current.slowestService = name;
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
    public static void record(String service, int status, long durationMs, Outcome outcome)
    {
        long now = SystemClock.elapsedRealtime();
        write(add(now, service, status, durationMs, outcome));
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
        if (minute == null || minute.requests == 0)
            return;
        Diagnostics.event("metadata_requests_summary", minute.fields());
        for (Map.Entry<String, Service> service : minute.services.entrySet())
            Diagnostics.event("service_answers", service.getValue().fields(service.getKey()));
    }

    /** Tests: forget the running minute. */
    public static synchronized void reset()
    {
        current = null;
    }
}
