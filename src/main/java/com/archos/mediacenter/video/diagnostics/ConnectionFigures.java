package com.archos.mediacenter.video.diagnostics;

import android.util.AtomicFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

/**
 * 0.161 (#121): how each connection and each drive did over the last 7 days, added up a day at a time from the events
 * the report is made of (0.160.4), so Files and the report can't tell different stories. A place is its number in the
 * report ("SMB 1", "Drive 2"); no address, name or title is kept.
 */
public final class ConnectionFigures
{
    /** Today and the six days before it. */
    static final int DAYS = 7;
    /** Days kept: the week, and as many again that a wrong clock put ahead of today. */
    static final int KEPT_DAYS = 2 * DAYS;
    /** A pause this soon after the start or a jump is the film being fetched, not the connection falling behind. */
    static final long SETTLED_MS = 10_000;
    /** Too little read to say how fast a place is. */
    static final long ENOUGH_BYTES = DiagnosticPlaces.ENOUGH_BYTES;
    private static final double MB = 1024.0 * 1024;
    private static final long DAY_MS = 86_400_000L;

    /** One place's figures: a day's, or the week's added together. */
    public static final class Did
    {
        long bytes;
        long nanos;
        long plays;
        long pauses;
        long drops;
        long scans;

        public Did()
        {
        }

        /** For tests and for adding places together. */
        public Did(long bytes, long nanos, long plays, long pauses, long drops, long scans)
        {
            this.bytes = bytes;
            this.nanos = nanos;
            this.plays = plays;
            this.pauses = pauses;
            this.drops = drops;
            this.scans = scans;
        }

        public Did plus(Did other)
        {
            return new Did(bytes + other.bytes, nanos + other.nanos, plays + other.plays, pauses + other.pauses,
                           drops + other.drops, scans + other.scans);
        }

        public long plays()
        {
            return plays;
        }

        /** Times a film stopped to fill up in the middle of playing. */
        public long pauses()
        {
            return pauses;
        }

        /** Reconnects, and reads that failed or were never answered. */
        public long drops()
        {
            return drops;
        }

        public long scans()
        {
            return scans;
        }

        public boolean used()
        {
            return bytes + plays + pauses + drops + scans > 0;
        }

        /** Megabytes a second while reading, or -1 when too little was read to say. */
        public double speed()
        {
            return bytes < ENOUGH_BYTES || nanos <= 0 ? -1 : bytes / MB / (nanos / 1e9);
        }

        private JSONArray kept()
        {
            return new JSONArray().put(bytes).put(nanos).put(plays).put(pauses).put(drops).put(scans);
        }

        private static Did of(JSONArray kept)
        {
            return new Did(kept.optLong(0), kept.optLong(1), kept.optLong(2), kept.optLong(3), kept.optLong(4),
                           kept.optLong(5));
        }
    }

    private final TreeMap<Long, Map<String, Did>> days = new TreeMap<>();
    private final Map<String, String> lastScan = new TreeMap<>();
    private final AtomicFile file;
    private String playing = "";
    private long movedAt;
    private boolean read;
    private boolean changed;

    ConnectionFigures(File directory)
    {
        file = new AtomicFile(new File(directory, "connection-figures-v1.json"));
    }

    /** One of the report's events, as it is written down. Only sums change; nothing is read or saved here. */
    synchronized void heard(String event, Object[] fields, long utcMs, long elapsedMs)
    {
        switch (event)
        {
            case "transport_read":
                stream(fields, utcMs);
                break;
            case "drive_minute":
                add(text(fields, "place"), new Did(number(fields, "bytes"), number(fields, "read_ns"), 0, 0, 0, 0),
                    utcMs);
                break;
            case "drive_read_fault":
                add(text(fields, "place"), new Did(0, 0, 0, 0, 1, 0), utcMs);
                break;
            case "playback_begin":
                playing = text(fields, "place");
                movedAt = elapsedMs;
                add(playing, new Did(0, 0, 1, 0, 0, 0), utcMs);
                break;
            case "playback_end":
                playing = "";
                break;
            case "seek_complete":
                movedAt = elapsedMs;
                break;
            case "playback_attempt":
                if (text(fields, "operation").equals(Diagnostics.PlaybackOperation.SEEK.name()))
                    movedAt = elapsedMs;
                break;
            case "playback_buffering_start":
                // R485: nor is a pause of the owner's own, after which the connection is opened again.
                if (elapsedMs - movedAt >= SETTLED_MS && !Boolean.TRUE.equals(field(fields, "after_pause")))
                    add(playing, new Did(0, 0, 0, 1, 0, 0), utcMs);
                break;
            case "scan_complete":
            case "scan_partial":
                scanned(text(fields, "place"), text(fields, "batch_id"), utcMs);
                break;
            default:
                break;
        }
    }

    /** A stream's last word holds its totals. */
    private void stream(Object[] fields, long utcMs)
    {
        String boundary = text(fields, "boundary");
        boolean failed = boundary.equals("FAILED") || boundary.equals("TIMEOUT");
        if (!failed && !boundary.equals("CLOSED") && !boundary.equals("STOPPED"))
            return;
        long drops = Math.max(0, number(fields, "explicit_retries")) + (failed ? 1 : 0);
        add(text(fields, "place"),
            new Did(Math.max(0, number(fields, "bytes")), Math.max(0, number(fields, "read_ns")), 0, 0, drops, 0),
            utcMs);
    }

    /** A connection's folders are scanned one after another: together they are one scan. */
    private void scanned(String place, String batch, long utcMs)
    {
        if (place.isEmpty() || batch.equals(lastScan.get(place)))
            return;
        lastScan.put(place, batch);
        add(place, new Did(0, 0, 0, 0, 0, 1), utcMs);
    }

    private void add(String place, Did more, long utcMs)
    {
        if (place.isEmpty() || !more.used())
            return;
        days.computeIfAbsent(day(utcMs), k -> new TreeMap<>()).merge(place, more, Did::plus);
        changed = true;
    }

    /** The day by the clock on the wall, so a day starts at midnight here. */
    static long day(long utcMs)
    {
        return Math.floorDiv(utcMs + TimeZone.getDefault().getOffset(utcMs), DAY_MS);
    }

    /**
     * A day that is more than a week ago. One that hasn't come yet stays: a Shield that lost its power starts years
     * behind and hears the time a little later, and the whole week would be gone by then (R336).
     */
    private static boolean over(long day, long nowUtcMs)
    {
        return day <= day(nowUtcMs) - DAYS;
    }

    /** Each place's last 7 days added together. */
    synchronized Map<String, Did> week(long nowUtcMs)
    {
        long today = day(nowUtcMs);
        Map<String, Did> week = new TreeMap<>();
        for (Map.Entry<Long, Map<String, Did>> day : days.entrySet())
        {
            if (day.getKey() > today || day.getKey() <= today - DAYS)
                continue;
            for (Map.Entry<String, Did> place : day.getValue().entrySet())
                week.merge(place.getKey(), place.getValue(), Did::plus);
        }
        return week;
    }

    /** What was kept from earlier runs joins what has been heard since this one started. Off the screen's thread. */
    void read(long nowUtcMs)
    {
        JSONObject kept = new JSONObject();
        try
        {
            kept = new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
        }
        catch (IOException | JSONException nothingKept)
        {
            // The first run, or a file cut short: the week starts again.
        }
        synchronized (this)
        {
            if (read)
                return;
            read = true;
            Iterator<String> names = kept.keys();
            while (names.hasNext())
                join(names.next(), kept, nowUtcMs);
        }
    }

    private void join(String name, JSONObject kept, long nowUtcMs)
    {
        JSONObject places = kept.optJSONObject(name);
        if (places == null || !name.matches("\\d{1,9}"))
            return;
        long day = Long.parseLong(name);
        if (over(day, nowUtcMs))
            return;
        Iterator<String> each = places.keys();
        while (each.hasNext())
        {
            String place = each.next();
            JSONArray figures = places.optJSONArray(place);
            if (figures != null)
                days.computeIfAbsent(day, k -> new TreeMap<>()).merge(place, Did.of(figures), Did::plus);
        }
    }

    /** Saves what changed, a week at most. Off the screen's thread; the file is written outside the lock. */
    void save(long nowUtcMs)
    {
        byte[] text;
        synchronized (this)
        {
            if (!read || !changed)
                return;
            changed = false;
            days.keySet().removeIf(day -> over(day, nowUtcMs));
            while (days.size() > KEPT_DAYS)
                days.pollLastEntry();
            text = written().getBytes(StandardCharsets.UTF_8);
        }
        FileOutputStream out = null;
        try
        {
            out = file.startWrite();
            out.write(text);
            file.finishWrite(out);
        }
        catch (IOException unavailable)
        {
            file.failWrite(out);
            synchronized (this)
            {
                changed = true;
            }
        }
    }

    private String written()
    {
        try
        {
            JSONObject kept = new JSONObject();
            for (Map.Entry<Long, Map<String, Did>> day : days.entrySet())
            {
                JSONObject places = new JSONObject();
                for (Map.Entry<String, Did> place : day.getValue().entrySet())
                    places.put(place.getKey(), place.getValue().kept());
                kept.put(String.valueOf(day.getKey()), places);
            }
            return kept.toString();
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    synchronized int daysForTest()
    {
        return days.size();
    }

    private static Object field(Object[] fields, String name)
    {
        for (int i = 0; i + 1 < fields.length; i += 2)
            if (name.equals(fields[i]))
                return fields[i + 1];
        return null;
    }

    private static String text(Object[] fields, String name)
    {
        Object value = field(fields, name);
        return value == null ? "" : value.toString();
    }

    private static long number(Object[] fields, String name)
    {
        Object value = field(fields, name);
        return value instanceof Number ? ((Number) value).longValue() : 0;
    }

    /** The report's section: the same figures as Files › Your Library › How Your Connections Did. Pure. */
    static String report(Map<String, Did> week)
    {
        if (week.isEmpty())
            return "How the connections did (Files › Your Library): nothing measured in the last 7 days\n\n";
        StringBuilder text = new StringBuilder("How the connections did (Files › Your Library, the last 7 days)\n");
        for (Map.Entry<String, Did> place : week.entrySet())
        {
            Did did = place.getValue();
            text.append("  ").append(place.getKey()).append(": ")
                .append(did.speed() < 0 ? "too little read to say how fast"
                                        : String.format(Locale.UK, "%.1f MB/s", did.speed()));
            for (String part : List.of(counted(did.plays, "play"), counted(did.pauses, "pause") + " to fill up",
                                       counted(did.drops, "drop"), counted(did.scans, "scan")))
                text.append(", ").append(part);
            text.append(did.pauses > 0 ? " · FINDING: playing stopped to fill up\n" : "\n");
        }
        return text.append('\n').toString();
    }

    private static String counted(long n, String one)
    {
        return n + " " + one + (n == 1 ? "" : "s");
    }
}
