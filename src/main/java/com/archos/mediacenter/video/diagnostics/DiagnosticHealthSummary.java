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
    /** Screens that draw nothing of their own, only open another: no movement there to be smooth or not (#284). */
    private static final java.util.Set<String> DRAWS_NOTHING = java.util.Set.of("HomeScreenOpen");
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

    /** What the records say: the lines over their limit (with their plain words), those within, and why things failed. */
    private static final class Lines
    {
        final List<String> over = new ArrayList<>();
        final List<String> within = new ArrayList<>();
        final List<DiagnosticTopThree.Worth> worth = new ArrayList<>();
        final Map<String, Integer> reasons = new java.util.HashMap<>();
        JSONObject lastExit;

        /** #338: as {@link #add}, but a figure from only a few of them is never judged. */
        void add(boolean enough, double times, String plain, String text)
        {
            add(enough ? times : 0, plain, enough ? text : text + ": too few to judge");
        }

        /** A line against its limit; {@code times} is how many times over, {@code plain} what it means. */
        void add(double times, String plain, String text)
        {
            if (times <= 1)
            {
                within.add(text);
                return;
            }
            over.add(text);
            worth.add(new DiagnosticTopThree.Worth(DiagnosticTopThree.over(times), plain, text));
        }
    }

    /** 0.160.6: the lines over their limit, for "Most worth fixing" (freezes have their own there, with the cause). */
    static List<DiagnosticTopThree.Worth> over(List<JSONObject> records)
    {
        return read(records).worth;
    }

    static String build(List<JSONObject> records)
    {
        return text(read(records));
    }

    private static Lines read(List<JSONObject> records)
    {
        Lines lines = new Lines();
        Map<String, Page> pages = new TreeMap<>();
        Map<String, long[]> frames = new TreeMap<>();
        long coldMax = -1;
        long warmMax = -1;
        long switchMax = -1;
        int switches = 0;
        String switchWorst = "";
        long freezes = 0;
        long freezeWorst = 0;
        long focusSlips = 0;
        TreeSet<String> legacy = new TreeSet<>();
        Map<String, long[]> firstPictures = new TreeMap<>();
        Map<String, long[]> filesTabs = new TreeMap<>();
        Map<String, String> filesTabWhile = new TreeMap<>();
        Map<String, RemoteDelay.Page> remote = new TreeMap<>();
        for (JSONObject r : records)
        {
            String event = r.optString("event");
            String severity = r.optString("severity");
            if ("ERROR".equals(severity) || "FATAL".equals(severity))
                lines.reasons.merge(reasonLine(r), 1, Integer::sum);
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
                    long[] seen = firstPictures.computeIfAbsent(r.optString("source", "unknown"), k -> new long[4]);
                    // #312: the TV's own change of mode is not the video's to answer for.
                    long mode = Math.max(0, r.optLong("mode_change_ms"));
                    long ms = Math.max(0, r.optLong("ms") - mode);
                    seen[0]++;
                    seen[1] += ms;
                    seen[2] = Math.max(seen[2], ms);
                    seen[3] += mode;
                    break;
                }
                case "page_switch":
                    switches++;
                    if (r.optLong("drawn_ms") > switchMax)
                    {
                        switchMax = r.optLong("drawn_ms");
                        switchWorst = r.optString("from") + " → " + r.optString("to");
                    }
                    break;
                case "ui_frame_summary":
                {
                    long[] f = frames.computeIfAbsent(smoothOn(r), k -> new long[4]);
                    f[0] += r.optLong("frames");
                    f[1] += r.optLong("slow_frames");
                    f[2] += r.optLong("moving_frames");
                    f[3] += r.optLong("moving_slow");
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
                    if (lines.lastExit == null
                        || r.optLong("exit_utc_ms") > lines.lastExit.optLong("exit_utc_ms"))
                        lines.lastExit = r;
                    break;
                case "remote_to_screen":
                    remote.computeIfAbsent(r.optString("page", "unknown"), k -> new RemoteDelay.Page()).add(r);
                    break;
                case "legacy_component_started":
                    legacy.add(r.optString("component") + " (" + r.optString("page") + ")");
                    break;
                default:
                    break;
            }
        }
        for (Map.Entry<String, Page> page : pages.entrySet())
        {
            Page p = page.getValue();
            long peak = p.peakKb / 1024;
            lines.add((double) peak / PAGE_MEMORY_LIMIT_MB, "Memory climbs too high on " + page.getKey(),
                      String.format(Locale.ROOT, "Memory on %s: peak %d MB, average %d MB (limit %d MB)", page.getKey(),
                                    peak, p.totalKb / Math.max(1, p.samples) / 1024, PAGE_MEMORY_LIMIT_MB));
        }
        if (coldMax >= 0)
            lines.add((double) coldMax / COLD_START_LIMIT_MS, "Supernova is slow to start",
                      String.format(Locale.ROOT, "Cold start to Home: slowest %d ms (limit %d ms)", coldMax,
                                    COLD_START_LIMIT_MS));
        if (warmMax >= 0)
            lines.add((double) warmMax / WARM_START_LIMIT_MS, "Supernova is slow to come back",
                      String.format(Locale.ROOT, "Warm start to Home: slowest %d ms (limit %d ms)", warmMax,
                                    WARM_START_LIMIT_MS));
        if (switchMax >= 0)
            lines.add(switches >= ENOUGH_TIMES, (double) switchMax / PAGE_SWITCH_LIMIT_MS, "Changing page is slow",
                      String.format(Locale.ROOT, "Slowest page switch: %s, %d ms (limit %d ms), of %s", switchWorst,
                                    switchMax, PAGE_SWITCH_LIMIT_MS, counted(switches, "switch", "switches")));
        for (Map.Entry<String, long[]> play : firstPictures.entrySet())
        {
            long[] seen = play.getValue();
            lines.add(seen[0] >= ENOUGH_TIMES, (double) seen[2] / FIRST_PICTURE_LIMIT_MS, "A video is slow to start",
                      String.format(Locale.ROOT, "Play to first picture, %s: slowest %d ms, average %d ms over %s "
                                    + "(limit %d ms)%s", play.getKey(), seen[2], seen[1] / seen[0],
                                    counted((int) seen[0], "start", "starts"), FIRST_PICTURE_LIMIT_MS,
                                    seen[3] > 0 ? ", and the TV's mode change " + seen[3] / seen[0]
                                        + " ms on average on top" : ""));
        }
        // G6: each Files tab's slowest switch, key press to drawn, with what was running then.
        for (Map.Entry<String, long[]> tab : filesTabs.entrySet())
            lines.add((double) tab.getValue()[0] / DiagnosticTimings.FILES_TAB_LIMIT_MS, "A tab in Files is slow to open",
                      String.format(Locale.ROOT, "Files tab %s: slowest %d ms (%s; limit %d ms)", tab.getKey(),
                                    tab.getValue()[0], filesTabWhile.get(tab.getKey()),
                                    DiagnosticTimings.FILES_TAB_LIMIT_MS));
        for (Map.Entry<String, RemoteDelay.Page> page : remote.entrySet())
            lines.add(page.getValue().timesOver(), "The screen lags behind the remote on " + page.getKey(),
                      page.getValue().line(page.getKey()));
        for (Map.Entry<String, long[]> f : frames.entrySet())
        {
            if (f.getValue()[0] <= 0 || DRAWS_NOTHING.contains(f.getKey()))
                continue;
            double percent = 100.0 * f.getValue()[1] / f.getValue()[0];
            lines.add(f.getValue()[0] >= ENOUGH_FRAMES, percent / SLOW_FRAME_LIMIT_PERCENT,
                      "Movement is not smooth on " + f.getKey(),
                      String.format(Locale.ROOT, "Slow frames on %s: %.1f %% (limit %.1f %%)%s", f.getKey(), percent,
                                    SLOW_FRAME_LIMIT_PERCENT, moving(f.getValue())));
        }
        String frozen = String.format(Locale.ROOT, "Freezes of a second or more: %d, longest seen %d ms (limit 0)",
                                      freezes, freezeWorst);
        (freezes > 0 ? lines.over : lines.within).add(frozen);
        lines.add((double) focusSlips / FOCUS_SLIP_LIMIT, "The highlight jumps by itself",
                  String.format(Locale.ROOT, "Focus slips: %d (limit %d)", focusSlips, FOCUS_SLIP_LIMIT));
        lines.add(1 + legacy.size(), "An old screen opened", "Old screens that opened: "
            + (legacy.isEmpty() ? "none" : legacy.size() + ": " + android.text.TextUtils.join(", ", legacy))
            + " (limit none)");
        return lines;
    }

    /** #338: fewer than this say too little: one slow play may be the connection's, not Supernova's. */
    static final int ENOUGH_TIMES = 3;
    /** Ten seconds at 60 pictures a second. */
    static final int ENOUGH_FRAMES = 600;

    private static String counted(int count, String one, String many)
    {
        return count + " " + (count == 1 ? one : many);
    }

    /** Home, Movies and the rest share one screen: each is judged by itself. */
    private static String smoothOn(JSONObject frames)
    {
        String screen = frames.optString("screen", "unknown");
        String page = frames.optString("page");
        return page.isEmpty() || !screen.equals("MainActivityLeanback") ? screen : page;
    }

    /** #338: slow while something moved is seen as a stutter; slow while standing still is seldom noticed. */
    private static String moving(long[] f)
    {
        long still = f[0] - f[2];
        if (f[2] <= 0 || still <= 0)
            return "";
        return String.format(Locale.ROOT, ", moving %.1f %%, standing still %.1f %%", 100.0 * f[3] / f[2],
                             100.0 * (f[1] - f[3]) / still);
    }

    private static String text(Lines lines)
    {
        StringBuilder text = new StringBuilder("Health summary (over the limit first)\n");
        if (lines.lastExit != null)
            text.append(lastRunEnded(lines.lastExit)).append('\n');
        List<Map.Entry<String, Integer>> top = new ArrayList<>(lines.reasons.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue() != 0 ? b.getValue() - a.getValue()
                                                             : a.getKey().compareTo(b.getKey()));
        if (!top.isEmpty())
        {
            text.append("Top reasons for failures\n");
            for (int i = 0; i < Math.min(TOP_REASONS, top.size()); i++)
                text.append("  ").append(top.get(i).getKey().replace(" ×", " ×" + top.get(i).getValue()))
                    .append('\n');
        }
        for (String l : lines.over)
            text.append("OVER  ").append(l).append('\n');
        for (String l : lines.within)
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
        long kb = exit.optLong("pss_kb", 0);
        if (kb <= 0)
            kb = exit.optLong("rss_kb", 0);
        return reasonClosed(exit) + (kb > 0 ? ", holding " + kb / 1024 + " MB" : "");
    }

    static String reasonClosed(JSONObject exit)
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
            case 13:
                // #336: Android's "other": it tidies up, a helper is no longer needed, or the TV restarts.
                words = "Closed by Android as it tidied up (its reason 13, “other”: no fault of Supernova’s)";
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
        return words;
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
}
