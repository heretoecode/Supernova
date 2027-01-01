package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 0.160.4 item 2: each report keeps a small summary of itself (numbers only), and the next one opens with what got
 * better, what got worse and what is new against it. Counts are per ten hours of use, so a short report and a long one
 * can be compared. Pure.
 */
final class DiagnosticSinceLast
{
    /** Kinds of failure remembered, so a new one stands out. */
    static final int KINDS_KEPT = 40;
    /** A page's time needs this many visits to mean something. */
    static final int ENOUGH_VISITS = 3;
    /** A change smaller than this share of the old figure is noise. */
    static final double NOISE = 0.15;

    private DiagnosticSinceLast()
    {
    }

    /** This report in a few numbers. */
    static JSONObject digest(List<JSONObject> window, String version, long utcMs)
    {
        List<Long> cold = new ArrayList<>();
        Map<String, List<Long>> pages = new TreeMap<>();
        TreeSet<String> kinds = new TreeSet<>();
        long minutes = 0;
        long freezes = 0;
        long slips = 0;
        long crashes = 0;
        long peakKb = 0;
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            String severity = record.optString("severity");
            if (severity.equals("ERROR") || severity.equals("FATAL"))
                kinds.add(DiagnosticHealthSummary.reasonLine(record).replace(" ×:", ":"));
            if (event.equals("startup_ready") && record.optString("start").equals("cold"))
                cold.add(record.optLong("first_frame_ms"));
            else if (event.equals("page_switch"))
                pages.computeIfAbsent(record.optString("to", "unknown"), k -> new ArrayList<>())
                    .add(record.optLong("drawn_ms"));
            else if (event.equals("files_tab_switch"))
                pages.computeIfAbsent("Files › " + record.optString("to", "unknown"), k -> new ArrayList<>())
                    .add(record.optLong("drawn_ms"));
            else if (event.equals("main_thread_freeze"))
                freezes++;
            else if (event.equals("focus_anomaly_suspected"))
                slips++;
            else if (event.equals("performance_trend"))
            {
                minutes += record.optInt("foreground", 0) > 0 ? 1 : 0;
                peakKb = Math.max(peakKb, record.optLong("pss_kb"));
            }
            else if (DiagnosticCloses.isClose(event) && DiagnosticCloses.fault(record))
                crashes++;
        }
        JSONObject digest = new JSONObject();
        try
        {
            digest.put("version", version).put("utc_ms", utcMs).put("minutes", minutes);
            digest.put("freezes", freezes).put("slips", slips).put("crashes", crashes);
            if (!cold.isEmpty())
                digest.put("cold_start_ms", median(cold));
            if (peakKb > 0)
                digest.put("memory_peak_mb", peakKb / 1024);
            JSONObject times = new JSONObject();
            for (Map.Entry<String, List<Long>> page : pages.entrySet())
                if (page.getValue().size() >= ENOUGH_VISITS)
                    times.put(page.getKey(), median(page.getValue()));
            digest.put("pages", times);
            JSONArray kept = new JSONArray();
            for (String kind : kinds)
                if (kept.length() < KINDS_KEPT)
                    kept.put(kind);
            digest.put("kinds", kept);
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
        return digest;
    }

    /** R485: minutes of use in this report's time before this version was there. */
    static JSONObject withEarlier(JSONObject digest, List<JSONObject> period, int version)
    {
        long minutes = 0;
        for (JSONObject record : period)
            if (record.optString("event").equals("performance_trend") && record.optInt("foreground", 0) > 0
                && record.optInt("app_version", -1) != version)
                minutes++;
        try
        {
            return digest.put("minutes_earlier", minutes);
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    private static String earlier(JSONObject digest)
    {
        long minutes = digest.optLong("minutes_earlier");
        return minutes == 0 ? "" : " on this version, and " + spelled(minutes) + " before it";
    }

    /** What the reader sees first. {@code before} is null for the first report that keeps a summary. */
    static String compare(JSONObject before, JSONObject now)
    {
        if (before == null)
            return "Since last time: this is the first report that keeps a summary; the next one will compare\n\n";
        List<String> better = new ArrayList<>();
        List<String> worse = new ArrayList<>();
        List<String> fresh = new ArrayList<>();
        figure("Cold start", " ms", 100, before.optDouble("cold_start_ms"), now.optDouble("cold_start_ms"), better,
               worse);
        JSONObject pagesBefore = pages(before);
        JSONObject pagesNow = pages(now);
        for (Iterator<String> names = pagesNow.keys(); names.hasNext();)
        {
            String page = names.next();
            figure(page + " opens in", " ms", 40, pagesBefore.optDouble(page), pagesNow.optDouble(page), better, worse);
        }
        count("Freezes", "freezes", before, now, better, worse);
        count("Focus slips", "slips", before, now, better, worse);
        count("Crashes and forced closes", "crashes", before, now, better, worse);
        figure("Memory peak", " MB", 30, before.optDouble("memory_peak_mb"), now.optDouble("memory_peak_mb"), better,
               worse);
        List<String> known = words(before.optJSONArray("kinds"));
        for (String kind : words(now.optJSONArray("kinds")))
            if (!known.contains(kind))
                fresh.add(kind);
        StringBuilder text = new StringBuilder("Since last time (").append(before.optString("version", "unknown"))
            .append(", ").append(DiagnosticReportWindow.when(before.optLong("utc_ms"))).append("; ")
            .append(hours(before)).append(" of use then, ").append(hours(now)).append(" now")
            .append(earlier(now)).append(")\n");
        list(text, "Better", better);
        list(text, "Worse", worse);
        list(text, "New", fresh);
        if (better.isEmpty() && worse.isEmpty() && fresh.isEmpty())
            text.append("  Nothing changed enough to mention\n");
        return text.append('\n').toString();
    }

    private static JSONObject pages(JSONObject digest)
    {
        JSONObject pages = digest.optJSONObject("pages");
        return pages == null ? new JSONObject() : pages;
    }

    private static List<String> words(JSONArray list)
    {
        List<String> words = new ArrayList<>();
        for (int i = 0; list != null && i < list.length(); i++)
            words.add(list.optString(i));
        return words;
    }

    private static String hours(JSONObject digest)
    {
        return spelled(digest.optLong("minutes"));
    }

    private static String spelled(long minutes)
    {
        return minutes < 60 ? minutes + " min" : minutes / 60 + " h";
    }

    private static void list(StringBuilder text, String heading, List<String> lines)
    {
        for (String line : lines)
            text.append("  ").append(heading).append(": ").append(line).append('\n');
    }

    /** A figure where less is better; a figure either report lacks says nothing. */
    private static void figure(String name, String unit, double least, double before, double now, List<String> better,
                               List<String> worse)
    {
        if (Double.isNaN(before) || Double.isNaN(now))
            return;
        double change = now - before;
        if (Math.abs(change) < least || Math.abs(change) < before * NOISE)
            return;
        (change < 0 ? better : worse).add(name + " " + Math.round(now) + unit + " (was " + Math.round(before) + ")");
    }

    /** A count per ten hours of use, with the count itself; under an hour of use says too little. */
    private static void count(String name, String field, JSONObject before, JSONObject now, List<String> better,
                              List<String> worse)
    {
        long then = before.optLong(field);
        long here = now.optLong(field);
        if (then == 0 && here == 0)
            return;
        double rateThen = then * 600.0 / Math.max(60, before.optLong("minutes"));
        double rateNow = here * 600.0 / Math.max(60, now.optLong("minutes"));
        if (Math.abs(rateNow - rateThen) < Math.max(rateThen * NOISE, 0.5))
            return;
        String line = String.format(java.util.Locale.UK, "%s %d, %.1f per ten hours of use (was %d, %.1f)", name, here,
                                    rateNow, then, rateThen);
        (rateNow < rateThen ? better : worse).add(line);
    }

    private static long median(List<Long> values)
    {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }
}
