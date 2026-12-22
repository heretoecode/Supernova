package com.archos.mediacenter.video.diagnostics;

import com.archos.filecorelibrary.TransportOperationTrace;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 0.160.4 item 5: what the app reads from plugged-in drives, added up and written down once a minute (a scan opens
 * thousands of small files); a read that fails is written down at once. It only listens: it reads nothing itself.
 */
final class DriveReads
{
    static final long MINUTE_MS = 60_000;

    /** One drive's minute. */
    private static final class Sum
    {
        long files;
        long bytes;
        long nanos;
        long openNanos;
        long slowestOpenNanos;
    }

    private final Map<String, Sum> sums = new HashMap<>();
    private final BiConsumer<String, Object[]> sink;
    private long since = -1;

    DriveReads(BiConsumer<String, Object[]> sink)
    {
        this.sink = sink;
    }

    /** One stream's news from {@code place}; only its end counts. */
    synchronized void heard(String place, TransportOperationTrace.Event event, long nowMs)
    {
        if (since < 0)
            since = nowMs;
        switch (event.boundary())
        {
            case FAILED:
            case TIMEOUT:
                sink.accept("drive_read_fault", new Object[] {"place", place, "failure",
                                                              event.failure() == null ? "not said" : event.failure(),
                                                              "bytes", event.bytes()});
                add(place, event);
                break;
            case CLOSED:
                add(place, event);
                break;
            default:
                break;
        }
        if (nowMs - since >= MINUTE_MS)
            write(nowMs);
    }

    private void add(String place, TransportOperationTrace.Event event)
    {
        Sum sum = sums.computeIfAbsent(place, k -> new Sum());
        sum.files++;
        sum.bytes += event.bytes();
        sum.nanos += event.readNanos();
        sum.openNanos += Math.max(0, event.openNanos());
        sum.slowestOpenNanos = Math.max(sum.slowestOpenNanos, event.openNanos());
    }

    /** What has been added up so far, now: the minute is over, or a report is being made. */
    synchronized void write(long nowMs)
    {
        for (Map.Entry<String, Sum> drive : sums.entrySet())
        {
            Sum sum = drive.getValue();
            sink.accept("drive_minute", new Object[] {"place", drive.getKey(), "files", sum.files, "bytes", sum.bytes,
                                                      "read_ns", sum.nanos, "open_ns", sum.openNanos,
                                                      "slowest_open_ns", sum.slowestOpenNanos});
        }
        sums.clear();
        since = nowMs;
    }
}
