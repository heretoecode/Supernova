package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * 0.160.4 items 4 and 5: each connection and each drive on its own, from what the app reads anyway: how fast, how long
 * to answer, reconnects and errors. A place is a number ("SMB 1", "Drive 2"), never an address or a name. Pure.
 */
final class DiagnosticPlaces
{
    /** Slower than this and a 4K film can stall (about 100 megabits a second). */
    static final double SLOW_MB_PER_SECOND = 12;
    /** Too little read to say how fast a place is. */
    static final long ENOUGH_BYTES = 4L * 1024 * 1024;
    private static final double MB = 1024.0 * 1024;

    private DiagnosticPlaces()
    {
    }

    /** One place's reads. */
    private static final class Place
    {
        final List<Long> answers = new ArrayList<>();
        final Map<String, Integer> faults = new TreeMap<>();
        long opens;
        long bytes;
        long readNanos;
        long reconnects;
        long errors;
        long plays;
        long stalls;
        long slowest;
    }

    static String connections(List<JSONObject> window)
    {
        Map<String, Place> places = read(window, false);
        if (places.isEmpty())
            return "Connections: nothing read over the network in this report\n\n";
        StringBuilder text = new StringBuilder("Connections (what each one gave while in use)\n");
        for (Map.Entry<String, Place> place : places.entrySet())
            text.append("  ").append(line(place.getKey(), place.getValue(), false)).append('\n');
        return text.append('\n').toString();
    }

    /** Each drive's reads, with how Android has it: a damaged drive is often let in to be read only. */
    static String drives(List<JSONObject> window, Map<String, String> states)
    {
        Map<String, Place> places = read(window, true);
        for (String drive : states.keySet())
            places.computeIfAbsent(drive, k -> new Place());
        if (places.isEmpty())
            return "Drives: none read in this report\n\n";
        StringBuilder text = new StringBuilder(
            "Drives (the app's own small reads; the video engine reads films itself)\n");
        for (Map.Entry<String, Place> place : places.entrySet())
        {
            String state = states.getOrDefault(place.getKey(), "not plugged in now");
            text.append("  ").append(line(place.getKey(), place.getValue(), true)).append(" · ")
                .append(stateWords(state)).append('\n');
        }
        return text.append('\n').toString();
    }

    private static String stateWords(String state)
    {
        switch (state)
        {
            case "mounted":
                return "Android can read and write it";
            case "mounted_ro":
                return "Android has it as read only · FINDING: often the sign of a drive that needs checking";
            case "unmountable":
            case "nofs":
                return "Android can't open it · FINDING: check the drive";
            case "bad_removal":
                return "pulled out without being ejected · FINDING: check the drive";
            default:
                return state.replace('_', ' ');
        }
    }

    /** Each stream's last record holds its totals; streams are counted once. */
    private static Map<String, Place> read(List<JSONObject> window, boolean drives)
    {
        Map<String, JSONObject> streams = new LinkedHashMap<>();
        Map<String, Place> places = new TreeMap<>();
        Map<String, String> playing = new TreeMap<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("transport_read") && !drives)
                streams.put(record.optString("stream_id"), record);
            else if (event.equals("drive_minute") && drives)
                minute(places.computeIfAbsent(record.optString("place"), k -> new Place()), record);
            else if (event.equals("drive_read_fault") && drives)
            {
                Place place = places.computeIfAbsent(record.optString("place"), k -> new Place());
                place.errors++;
                place.faults.merge(record.optString("failure", "not said"), 1, Integer::sum);
            }
            else if (event.equals("playback_begin") && !record.optString("place").isEmpty())
            {
                playing.put(record.optString("session"), record.optString("place"));
                if (record.optString("source").equals("local") == drives)
                    places.computeIfAbsent(record.optString("place"), k -> new Place()).plays++;
            }
            else if (event.equals("playback_buffering_end") && !record.optBoolean("after_pause"))
            {
                Place place = places.get(playing.getOrDefault(record.optString("session"), ""));
                if (place != null)
                    place.stalls++;
            }
        }
        for (JSONObject stream : streams.values())
        {
            String name = stream.optString("place");
            add(places.computeIfAbsent(name.isEmpty() ? stream.optString("source", "unknown") : name,
                                       k -> new Place()), stream);
        }
        return places;
    }

    /** A minute of a drive's small reads: their count, and the average and slowest answer. */
    private static void minute(Place place, JSONObject minute)
    {
        long files = Math.max(1, minute.optLong("files"));
        place.opens += files;
        place.bytes += Math.max(0, minute.optLong("bytes"));
        place.readNanos += Math.max(0, minute.optLong("read_ns"));
        place.answers.add(minute.optLong("open_ns") / files / 1_000_000);
        place.slowest = Math.max(place.slowest, minute.optLong("slowest_open_ns") / 1_000_000);
    }

    private static void add(Place place, JSONObject stream)
    {
        place.opens++;
        place.bytes += Math.max(0, stream.optLong("bytes"));
        place.readNanos += Math.max(0, stream.optLong("read_ns", stream.optLong("read_duration_ns")));
        place.reconnects += Math.max(0, stream.optLong("explicit_retries"));
        if (stream.optLong("open_ns", -1) >= 0)
            place.answers.add(stream.optLong("open_ns") / 1_000_000);
        String boundary = stream.optString("boundary");
        if (!boundary.equals("FAILED") && !boundary.equals("TIMEOUT"))
            return;
        place.errors++;
        String fault = stream.optString("failure", "none");
        int status = stream.optInt("http_status", -1);
        String words = boundary.equals("TIMEOUT") ? "no answer in time" : fault.equals("none") ? "not said" : fault;
        place.faults.merge(status > 0 ? words + ", status " + status : words, 1, Integer::sum);
    }

    private static String line(String name, Place place, boolean drive)
    {
        StringBuilder text = new StringBuilder(name).append(": ");
        if (place.opens == 0)
            text.append("nothing read");
        else
        {
            text.append(place.opens).append(place.opens == 1 ? " file opened" : " files opened");
            text.append(", ").append(speed(place));
            if (!place.answers.isEmpty())
                text.append(", answers in ").append(median(place.answers)).append(" ms (slowest ")
                    .append(Math.max(place.slowest, Collections.max(place.answers))).append(" ms)");
            text.append(", ").append(place.reconnects).append(place.reconnects == 1 ? " reconnect" : " reconnects")
                .append(", ").append(place.errors).append(place.errors == 1 ? " error" : " errors");
        }
        if (place.plays > 0)
            text.append(", ").append(place.plays).append(place.plays == 1 ? " play" : " plays").append(" with ")
                .append(place.stalls).append(place.stalls == 1 ? " stall" : " stalls");
        for (Map.Entry<String, Integer> fault : place.faults.entrySet())
            text.append(" · ").append(fault.getKey()).append(" ×").append(fault.getValue());
        if (drive && place.errors > 0)
            text.append(" · FINDING: read errors on a drive");
        else if (!drive && place.bytes >= ENOUGH_BYTES && megabytes(place) < SLOW_MB_PER_SECOND)
            text.append(" · FINDING: slower than a 4K film needs");
        return text.toString();
    }

    private static double megabytes(Place place)
    {
        return place.readNanos <= 0 ? 0 : place.bytes / MB / (place.readNanos / 1e9);
    }

    private static String speed(Place place)
    {
        if (place.bytes < ENOUGH_BYTES || place.readNanos <= 0)
            return "too little read to say how fast";
        return String.format(Locale.UK, "%.1f MB/s over %d MB", megabytes(place), Math.round(place.bytes / MB));
    }

    private static long median(List<Long> values)
    {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }
}
