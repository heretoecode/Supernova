package com.archos.mediacenter.video.diagnostics;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * Step 4 items 1, 2, 9 and 10 (owner, 6 Dec 2026): the report's top half covers this report only (since the last
 * report was saved, this version only: no fixed faults from older versions), says the version and the hours covered
 * and how far back the kept history reaches; crashes come first in plain words with the last ten actions; then the
 * frustration signals. History (everything kept) follows below. Pure, for tests.
 */
final class DiagnosticReportWindow
{
    private DiagnosticReportWindow()
    {
    }

    /** Where this report's window starts: the last report saved, else the oldest record kept. */
    static long start(long lastReportUtc, long firstKeptUtc)
    {
        return lastReportUtc > 0 && lastReportUtc > firstKeptUtc ? lastReportUtc : firstKeptUtc;
    }

    /** The records in this report's window written by this version (records with no version are older ones). */
    static List<JSONObject> window(List<JSONObject> all, long startUtc, int versionCode)
    {
        List<JSONObject> window = new ArrayList<>();
        for (JSONObject record : all)
            if (record.optLong("utc_ms") >= startUtc && record.optInt("app_version", -1) == versionCode)
                window.add(record);
        return window;
    }

    /**
     * R485 (#414): every record in this report's window, whichever version wrote it. What was watched is the owner's,
     * not a version's: a film seen the evening before an update was left out.
     */
    static List<JSONObject> period(List<JSONObject> all, long startUtc)
    {
        List<JSONObject> period = new ArrayList<>();
        for (JSONObject record : all)
            if (record.optLong("utc_ms") >= startUtc)
                period.add(record);
        return period;
    }

    /** The versions' names by their numbers, as each start of the app wrote them down. */
    static Map<Integer, String> versions(List<JSONObject> all)
    {
        Map<Integer, String> names = new TreeMap<>();
        for (JSONObject record : all)
            if (record.optString("event").equals("startup") && !record.optString("version").isEmpty())
                names.put(record.optInt("app_version", -1), record.optString("version"));
        return names;
    }

    static String when(long utcMs)
    {
        return new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(utcMs));
    }

    /** "Supernova 0.158.24 · this report covers 6 Dec 10:12 – 10 Dec 03:35 (89 h)" and how far back history goes. */
    static String header(String version, long startUtc, long endUtc, long firstKeptUtc, long keepWeeks)
    {
        long hours = Math.max(0, endUtc - startUtc) / 3_600_000L;
        StringBuilder text = new StringBuilder("Supernova ").append(version).append(" · this report covers ");
        if (endUtc <= 0)
            text.append("nothing yet");
        else
            text.append(when(startUtc)).append(" – ").append(when(endUtc)).append(" (").append(hours).append(" h)");
        text.append(" (local time)\n");
        if (firstKeptUtc > 0 && endUtc > 0)
            text.append("Kept history reaches back to ").append(when(firstKeptUtc)).append(" (the detailed log keeps ")
                .append(keepWeeks).append(keepWeeks == 1 ? " week" : " weeks").append(")\n");
        return text.append('\n').toString();
    }

    /** Crashes and app-not-responding closes, newest first, each with the last ten things done before it. */
    static String crashes(List<JSONObject> window)
    {
        List<JSONObject> found = new ArrayList<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("uncaught_exception") || event.equals("previous_session_unclean_exit"))
                found.add(record);
        }
        if (found.isEmpty())
            return "Crashes: none in this report\n\n";
        StringBuilder text = new StringBuilder("Crashes (newest first): ").append(found.size()).append('\n');
        for (int i = found.size() - 1; i >= 0; i--)
        {
            JSONObject crash = found.get(i);
            text.append("  ").append(when(crash.optLong("utc_ms"))).append("  ").append(plain(crash)).append('\n');
            String actions = crash.optString("last_actions");
            text.append("    before it: ").append(actions.isEmpty() ? "not recorded" : actions).append('\n');
        }
        return text.append('\n').toString();
    }

    /** A crash in plain words: what failed, and where in Supernova's code. */
    static String plain(JSONObject crash)
    {
        if (crash.optString("event").equals("previous_session_unclean_exit"))
        {
            int reason = crash.optInt("reason");
            String kind = reason == 6 ? "Stopped answering, so Android closed it"
                : reason == 5 ? "Crashed in the video engine" : "Crashed";
            long mb = crash.optLong("pss_kb") / 1024;
            return kind + (mb > 0 ? ", holding " + mb + " MB" : "");
        }
        String reason = crash.optString("reason", crash.optString("failure_class"));
        String frame = crash.optString("top_frame");
        return "Crashed: " + reason + (frame.isEmpty() ? "" : " (at " + frame + ")");
    }

    /** The frustration signals by kind, with the screens and items where they happened. */
    static String frustration(List<JSONObject> window)
    {
        Map<String, List<String>> kinds = new TreeMap<>();
        for (JSONObject record : window)
            if (record.optString("event").equals("frustration_signal"))
                kinds.computeIfAbsent(words(record.optString("kind")), k -> new ArrayList<>())
                    .add(when(record.optLong("utc_ms")) + " " + record.optString("screen")
                         + (record.optString("item").isEmpty() ? "" : " · " + record.optString("item")));
        if (kinds.isEmpty())
            return "Frustration signals: none\n\n";
        StringBuilder text = new StringBuilder("Frustration signals\n");
        for (Map.Entry<String, List<String>> kind : kinds.entrySet())
        {
            List<String> where = kind.getValue();
            text.append("  ").append(kind.getKey()).append(": ").append(where.size()).append('\n');
            for (int i = Math.max(0, where.size() - 5); i < where.size(); i++)
                text.append("    ").append(where.get(i)).append('\n');
        }
        return text.append('\n').toString();
    }

    static String words(String kind)
    {
        switch (kind)
        {
            case "key_nowhere":
                return "A key pressed again and again with nowhere to go";
            case "back_repeated":
                return "Back pressed several times quickly";
            case "page_left_quickly":
                return "A page left within a second of opening";
            case "setting_changed_back":
                return "A setting changed back within a minute";
            case "play_again":
                return "Play pressed again after a failure";
            default:
                return kind;
        }
    }
}
