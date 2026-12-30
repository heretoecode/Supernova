package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * #337 and #338: the highlight that moved by itself, each time with where from, where to and the last key; and what
 * Supernova was busy with as the screen answered a press late. Pure.
 */
final class DiagnosticSlips
{
    static final int SHOWN = 20;

    private DiagnosticSlips()
    {
    }

    static String all(List<JSONObject> window)
    {
        return slips(window) + presses(window);
    }

    static String slips(List<JSONObject> window)
    {
        List<JSONObject> slips = new ArrayList<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("focus_anomaly_suspected") || event.equals("focus_lost"))
                slips.add(record);
        }
        if (slips.isEmpty())
            return "Focus slips: none\n\n";
        StringBuilder text = new StringBuilder("Focus slips (the highlight moved by itself, newest first): ")
            .append(slips.size()).append('\n');
        for (int i = slips.size() - 1; i >= Math.max(0, slips.size() - SHOWN); i--)
            text.append("  ").append(line(slips.get(i))).append('\n');
        return text.append('\n').toString();
    }

    private static String line(JSONObject slip)
    {
        String page = slip.optString("page", slip.optString("screen", "unknown"));
        String left = named(slip.optString("left"), slip.optString("lost"));
        String landed = named(slip.optString("landed"), slip.optString("taken_by", slip.optString("target")));
        long since = slip.optLong("after_key_ms", -1);
        String key = slip.optString("last_key");
        String asked = since < 0 ? "no key before it"
            : (key.isEmpty() ? "the last key" : key) + " " + since(since) + " before";
        return DiagnosticReportWindow.when(slip.optLong("utc_ms")) + " · " + (page.isEmpty() ? "unknown" : page) + " · "
            + what(slip) + ": left " + left + ", landed on " + landed + " · " + asked;
    }

    private static String since(long ms)
    {
        return ms < 10_000 ? ms + " ms" : ms / 1000 + " s";
    }

    private static String named(String words, String id)
    {
        if (!words.isEmpty())
            return "“" + words + "”";
        return id.isEmpty() || id.equals("none") ? "nothing" : id;
    }

    private static String what(JSONObject slip)
    {
        switch (slip.optString("kind"))
        {
            case "restoration_fallback":
                return "a panel closed and its row had gone";
            case "missing_focus":
                return "nothing was highlighted";
            case "offscreen_focus":
                return "the highlight was off the screen";
            case "repeated_unhandled_navigation":
                return "presses went nowhere";
            case "focused_control_clipped":
                return "the highlighted item was cut off";
            case "navigation_overlap":
                return "the highlighted item was under the top bar";
            default:
                return "its item left the screen";
        }
    }

    /** What was busy while a press waited too long, the most common first. */
    static String presses(List<JSONObject> window)
    {
        Map<String, long[]> causes = new TreeMap<>();
        Map<String, TreeMap<String, Integer>> pages = new TreeMap<>();
        for (JSONObject press : window)
        {
            if (!press.optString("event").equals("slow_press"))
                continue;
            String busy = press.optString("busy", Busy.NOTHING);
            long[] seen = causes.computeIfAbsent(busy, k -> new long[2]);
            seen[0]++;
            seen[1] = Math.max(seen[1], press.optLong("ms"));
            pages.computeIfAbsent(busy, k -> new TreeMap<>()).merge(press.optString("page", "unknown"), 1, Integer::sum);
        }
        if (causes.isEmpty())
            return "";
        List<Map.Entry<String, long[]>> most = new ArrayList<>(causes.entrySet());
        most.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
        StringBuilder text = new StringBuilder("Slow presses, by what Supernova was busy with\n");
        for (Map.Entry<String, long[]> cause : most.subList(0, Math.min(SHOWN, most.size())))
        {
            text.append("  ").append(cause.getKey()).append(": ").append(cause.getValue()[0]).append("×, slowest ")
                .append(cause.getValue()[1]).append(" ms (").append(join(pages.get(cause.getKey()))).append(")\n");
        }
        return text.append('\n').toString();
    }

    private static String join(Map<String, Integer> pages)
    {
        List<String> all = new ArrayList<>();
        for (Map.Entry<String, Integer> page : pages.entrySet())
            all.add(page.getKey() + " " + page.getValue());
        return String.join(", ", all);
    }
}
