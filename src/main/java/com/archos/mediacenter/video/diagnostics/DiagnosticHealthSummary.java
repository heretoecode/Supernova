package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.json.JSONObject;

/**
 * The health summary at the top of each report (BRIEF_0158_B › Diagnostics upgrade): memory per page, start-up time,
 * the slowest page switch, slow frames, freezes, focus slips and NOVA pieces that ran, each against a limit, the lines
 * over their limit first.
 */
final class DiagnosticHealthSummary
{
    static final long PAGE_MEMORY_LIMIT_MB = 450;
    static final long COLD_START_LIMIT_MS = 4000;
    static final long WARM_START_LIMIT_MS = 1500;
    static final long PAGE_SWITCH_LIMIT_MS = 400;
    /** P48: Play to the first picture. */
    static final long FIRST_PICTURE_LIMIT_MS = 3000;
    static final double SLOW_FRAME_LIMIT_PERCENT = 2.0;
    static final long FOCUS_SLIP_LIMIT = 20;

    private DiagnosticHealthSummary()
    {
    }

    private static final class Page
    {
        long peakKb;
        long totalKb;
        long samples;
    }

    static String build(List<JSONObject> records)
    {
        Map<String, Page> pages = new TreeMap<>();
        Map<String, long[]> frames = new TreeMap<>();
        long coldMax = -1;
        long warmMax = -1;
        long switchMax = -1;
        String switchWorst = "";
        long freezes = 0;
        long freezeWorst = 0;
        long focusSlips = 0;
        TreeSet<String> legacy = new TreeSet<>();
        Map<String, Integer> reasons = new java.util.HashMap<>();
        Map<String, long[]> firstPictures = new TreeMap<>();
        Map<String, long[]> filesTabs = new TreeMap<>();
        Map<String, String> filesTabWhile = new TreeMap<>();
        JSONObject lastExit = null;
        for (JSONObject r : records)
        {
            String event = r.optString("event");
            String severity = r.optString("severity");
            if ("ERROR".equals(severity) || "FATAL".equals(severity))
                reasons.merge(reasonLine(r), 1, Integer::sum);
            switch (event)
            {
                case "performance_trend":
                {
                    String page = r.optString("page", "unknown");
                    long kb = r.optLong("pss_kb", 0);
                    if (kb <= 0)
                        break;
                    Page p = pages.computeIfAbsent(page.isEmpty() ? "unknown" : page, k -> new Page());
                    p.peakKb = Math.max(p.peakKb, kb);
                    p.totalKb += kb;
                    p.samples++;
                    break;
                }
                case "startup_ready":
                    if ("cold".equals(r.optString("start")))
                        coldMax = Math.max(coldMax, r.optLong("first_frame_ms"));
                    else
                        warmMax = Math.max(warmMax, r.optLong("first_frame_ms"));
                    break;
                case "first_frame":
                {
                    long[] seen = firstPictures.computeIfAbsent(r.optString("source", "unknown"), k -> new long[3]);
                    seen[0]++;
                    seen[1] += r.optLong("ms");
                    seen[2] = Math.max(seen[2], r.optLong("ms"));
                    break;
                }
                case "page_switch":
                    if (r.optLong("drawn_ms") > switchMax)
                    {
                        switchMax = r.optLong("drawn_ms");
                        switchWorst = r.optString("from") + " → " + r.optString("to");
                    }
                    break;
                case "ui_frame_summary":
                {
                    long[] f = frames.computeIfAbsent(r.optString("screen", "unknown"), k -> new long[2]);
                    f[0] += r.optLong("frames");
                    f[1] += r.optLong("slow_frames");
                    break;
                }
                case "main_thread_freeze":
                    freezes++;
                    freezeWorst = Math.max(freezeWorst, r.optLong("waited_ms"));
                    break;
                case "focus_anomaly_suspected":
                    focusSlips++;
                    break;
                case "files_tab_switch":
                {
                    String to = r.optString("to", "unknown");
                    long[] slowest = filesTabs.computeIfAbsent(to, k -> new long[] {-1});
                    if (r.optLong("drawn_ms") > slowest[0])
                    {
                        slowest[0] = r.optLong("drawn_ms");
                        filesTabWhile.put(to, r.optString("from") + " → " + to + ", background: "
                                              + r.optString("background", "none"));
                    }
                    break;
                }
                case "previous_session_unclean_exit":
                case "android_process_exit":
                case "android_process_exit_low_memory":
                case "android_process_exit_user_stop":
                    if (lastExit == null || r.optLong("exit_utc_ms") > lastExit.optLong("exit_utc_ms"))
                        lastExit = r;
                    break;
                case "legacy_component_started":
                    legacy.add(r.optString("component") + " (" + r.optString("page") + ")");
                    break;
                default:
                    break;
            }
        }
        List<String> over = new ArrayList<>();
        List<String> within = new ArrayList<>();
        for (Map.Entry<String, Page> page : pages.entrySet())
        {
            Page p = page.getValue();
            long peak = p.peakKb / 1024;
            line(peak > PAGE_MEMORY_LIMIT_MB, over, within, String.format(Locale.ROOT,
                "Memory on %s: peak %d MB, average %d MB (limit %d MB)", page.getKey(), peak,
                p.totalKb / Math.max(1, p.samples) / 1024, PAGE_MEMORY_LIMIT_MB));
        }
        if (coldMax >= 0)
            line(coldMax > COLD_START_LIMIT_MS, over, within, String.format(Locale.ROOT,
                "Cold start to Home: slowest %d ms (limit %d ms)", coldMax, COLD_START_LIMIT_MS));
        if (warmMax >= 0)
            line(warmMax > WARM_START_LIMIT_MS, over, within, String.format(Locale.ROOT,
                "Warm start to Home: slowest %d ms (limit %d ms)", warmMax, WARM_START_LIMIT_MS));
        if (switchMax >= 0)
            line(switchMax > PAGE_SWITCH_LIMIT_MS, over, within, String.format(Locale.ROOT,
                "Slowest page switch: %s, %d ms (limit %d ms)", switchWorst, switchMax, PAGE_SWITCH_LIMIT_MS));
        for (Map.Entry<String, long[]> play : firstPictures.entrySet())
        {
            long[] seen = play.getValue();
            line(seen[2] > FIRST_PICTURE_LIMIT_MS, over, within, String.format(Locale.ROOT,
                "Play to first picture, %s: slowest %d ms, average %d ms over %d starts (limit %d ms)", play.getKey(),
                seen[2], seen[1] / seen[0], seen[0], FIRST_PICTURE_LIMIT_MS));
        }
        // G6: each Files tab's slowest switch, key press to drawn, with what was running then.
        for (Map.Entry<String, long[]> tab : filesTabs.entrySet())
            line(tab.getValue()[0] > DiagnosticTimings.FILES_TAB_LIMIT_MS, over, within, String.format(Locale.ROOT,
                "Files tab %s: slowest %d ms (%s; limit %d ms)", tab.getKey(), tab.getValue()[0],
                filesTabWhile.get(tab.getKey()), DiagnosticTimings.FILES_TAB_LIMIT_MS));
        for (Map.Entry<String, long[]> f : frames.entrySet())
        {
            if (f.getValue()[0] <= 0)
                continue;
            double percent = 100.0 * f.getValue()[1] / f.getValue()[0];
            line(percent > SLOW_FRAME_LIMIT_PERCENT, over, within, String.format(Locale.ROOT,
                "Slow frames on %s: %.1f %% (limit %.1f %%)", f.getKey(), percent, SLOW_FRAME_LIMIT_PERCENT));
        }
        line(freezes > 0, over, within, String.format(Locale.ROOT,
            "Freezes of a second or more: %d, longest seen %d ms (limit 0)", freezes, freezeWorst));
        line(focusSlips > FOCUS_SLIP_LIMIT, over, within, String.format(Locale.ROOT,
            "Focus slips: %d (limit %d)", focusSlips, FOCUS_SLIP_LIMIT));
        line(!legacy.isEmpty(), over, within, "NOVA pieces that ran: " +
            (legacy.isEmpty() ? "none" : legacy.size() + ": " + android.text.TextUtils.join(", ", legacy)) + " (limit none)");
        StringBuilder text = new StringBuilder("Health summary (over the limit first)\n");
        if (lastExit != null)
            text.append(lastRunEnded(lastExit)).append('\n');
        List<Map.Entry<String, Integer>> top = new ArrayList<>(reasons.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue() != 0 ? b.getValue() - a.getValue()
                                                             : a.getKey().compareTo(b.getKey()));
        if (!top.isEmpty())
        {
            text.append("Top reasons for failures\n");
            for (int i = 0; i < Math.min(TOP_REASONS, top.size()); i++)
                text.append("  ").append(top.get(i).getKey().replace(" ×", " ×" + top.get(i).getValue()))
                    .append('\n');
        }
        for (String l : over)
            text.append("OVER  ").append(l).append('\n');
        for (String l : within)
            text.append("ok    ").append(l).append('\n');
        return text.append('\n').toString();
    }

    static final int TOP_REASONS = 8;

    /**
     * G1 (owner, 4 Dec 2026; BRIEF_0158_D §3): the top line says in plain words how the last run ended, for every
     * reason Android gives, background kills included, with the memory held then: "Last run ended: Ended by Android
     * while in the background, holding 590 MB". Pure.
     */
    static String lastRunEnded(JSONObject exit)
    {
        return "Last run ended: " + whyClosed(exit);
    }

    /** One close in plain words, with the memory held then. */
    static String whyClosed(JSONObject exit)
    {
        int reason = exit.optInt("reason", 0);
        boolean background = exit.optInt("importance", 100) > 200;
        String words;
        switch (reason)
        {
            case 1:
                words = "Supernova closed itself";
                break;
            case 2:
                words = background ? "Ended by Android while in the background" : "Ended by Android";
                break;
            case 3:
                words = "Ended by Android to free memory" + (background ? " while in the background" : "");
                break;
            case 4:
                words = "Crashed (a fault in Supernova)";
                break;
            case 5:
                words = "Crashed (a fault in the video engine)";
                break;
            case 6:
                words = "Stopped answering, so Android closed it";
                break;
            case 7:
                words = "Failed while starting";
                break;
            case 8:
                words = "Ended because a permission changed";
                break;
            case 9:
                words = "Ended by Android for using too much";
                break;
            case 10:
                words = "Closed by you";
                break;
            case 11:
                words = "Stopped by you (Force stop)";
                break;
            case 12:
                words = "Ended because a part it needs stopped";
                break;
            case 14:
                words = "Ended by Android while frozen in the background";
                break;
            case 15:
            case 16:
                words = "Ended for an update";
                break;
            default:
                words = (background ? "Ended by Android while in the background" : "Ended by Android")
                    + " (reason " + reason + ")";
                break;
        }
        long kb = exit.optLong("pss_kb", 0);
        if (kb <= 0)
            kb = exit.optLong("rss_kb", 0);
        return words + (kb > 0 ? ", holding " + kb / 1024 + " MB" : "");
    }

    /**
     * Item 9: "Delete failed ×: server refused (403)". The event in words, then its reason and the server's status
     * when there is one; the count is filled in by the caller.
     */
    static String reasonLine(JSONObject r)
    {
        String event = r.optString("event").replace('_', ' ');
        String words = event.isEmpty() ? "Failure" : Character.toUpperCase(event.charAt(0)) + event.substring(1);
        String reason = r.optString("reason", "not_known").replace('_', ' ');
        long status = r.optLong("http_status", -1);
        if (status <= 0)
            status = r.optLong("status", -1);
        return words + " ×: " + reason + (status > 0 ? " (" + status + ")" : "");
    }

    private static void line(boolean isOver, List<String> over, List<String> within, String text)
    {
        (isOver ? over : within).add(text);
    }
}
