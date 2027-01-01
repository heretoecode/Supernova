package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * Step 4 (owner, 6 Dec 2026: "a week without reporting"): the findings a reader needs, worked out from this report's
 * window only, so a week of use reads as a short list rather than a log. Items 4 and 5 (step timings, jobs run twice
 * at once or straight after themselves), 7 (the Home hero line), 8 (spot-checks of promised fixes), 11 (looks), 12
 * (playback quality) and 13 (marked moments); R39's memory climb as a spot-check of its own. Pure, for tests.
 */
final class DiagnosticFindings
{
    /** A job that starts again within this long of its last start ran "straight after itself". */
    static final long REPEAT_MS = 2_000;
    /** R39: native memory that climbs more than this in the window is a finding. */
    static final long CLIMB_BYTES = 300L * 1024 * 1024;
    private static final long MB = 1024L * 1024;

    private DiagnosticFindings()
    {
    }

    static String all(List<JSONObject> window)
    {
        return all(window, window);
    }

    /** R485: {@code period} is the same stretch of time with what older versions wrote in it: for what was watched. */
    static String all(List<JSONObject> window, List<JSONObject> period)
    {
        return slowWork(window) + memory(window) + memoryTrend(window) + hero(window) + spotChecks(window)
            + jobs(window) + playback(period) + looks(window) + marks(window);
    }

    private static List<JSONObject> named(List<JSONObject> window, String event)
    {
        List<JSONObject> found = new ArrayList<>();
        for (JSONObject record : window)
            if (record.optString("event").equals(event))
                found.add(record);
        return found;
    }

    private static long median(List<Long> values)
    {
        if (values.isEmpty())
            return 0;
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }

    private static long most(List<Long> values)
    {
        return values.isEmpty() ? 0 : Collections.max(values);
    }

    /**
     * 0.159.1 item 4: memory over a long session. The per-minute readings (app heap, native, graphics), one line per
     * run of the app: where it started, its peak and the screen at the peak, and where it ended.
     * R201 (owner, 17 Dec: "no readings" with 199 trend lines in the report): a record's "session" is the playback
     * session, empty when nothing plays, so the readings were never grouped. A run of the app is its process id;
     * a run with no trend line yet uses its memory_sample readings (heap and native only).
     */
    static String memoryTrend(List<JSONObject> window)
    {
        Map<String, List<JSONObject>> trends = new java.util.LinkedHashMap<>();
        Map<String, List<JSONObject>> samples = new java.util.LinkedHashMap<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("performance_trend"))
                trends.computeIfAbsent(run(record), k -> new ArrayList<>()).add(record);
            else if (event.equals("memory_sample"))
                samples.computeIfAbsent(run(record), k -> new ArrayList<>()).add(reading(record));
        }
        Map<String, List<JSONObject>> sessions = new java.util.LinkedHashMap<>();
        Map<String, Long> starts = new java.util.HashMap<>();
        for (Map.Entry<String, List<JSONObject>> run : trends.entrySet())
            sessions.put(run.getKey(), run.getValue());
        for (Map.Entry<String, List<JSONObject>> run : samples.entrySet())
            sessions.putIfAbsent(run.getKey(), run.getValue());
        for (Map.Entry<String, List<JSONObject>> run : sessions.entrySet())
            starts.put(run.getKey(), run.getValue().get(0).optLong("utc_ms"));
        if (sessions.isEmpty())
            return "Memory trend: no readings in this report\n\n";
        List<String> order = new ArrayList<>(sessions.keySet());
        order.sort((a, b) -> Long.compare(starts.get(a), starts.get(b)));
        // R275: the Shield never gives a graphics figure (Android answers 0), so the column shows only where it does.
        boolean graphics = false;
        for (List<JSONObject> readings : sessions.values())
            for (JSONObject sample : readings)
                graphics |= sample.optLong("graphics_kb") > 0;
        StringBuilder out = new StringBuilder(
            graphics ? "Memory trend per session (app heap · native · graphics)\n"
                     : "Memory trend per session (app heap · native)\n");
        for (String key : order)
        {
            List<JSONObject> readings = sessions.get(key);
            JSONObject first = readings.get(0);
            JSONObject last = readings.get(readings.size() - 1);
            JSONObject peak = first;
            for (JSONObject sample : readings)
                if (totalKb(sample) > totalKb(peak))
                    peak = sample;
            out.append("- ").append(DiagnosticReportWindow.when(first.optLong("utc_ms"))).append(", ")
                .append(readings.size()).append(readings.size() == 1 ? " reading" : " readings").append(": start ")
                .append(mb(first, graphics)).append("; peak ").append(mb(peak, graphics)).append(" at ")
                .append(DiagnosticReportWindow.when(peak.optLong("utc_ms"))).append(" on ")
                .append(peak.optString("screen", "unknown")).append("; end ").append(mb(last, graphics)).append('\n');
        }
        return out.append('\n').toString();
    }

    /** R201: one run of the app, by its process and process id (every record carries both). */
    private static String run(JSONObject record)
    {
        String pid = record.optString("pid", "");
        if (pid.isEmpty())
            return record.optString("app_session", "");
        return record.optString("process", "") + "/" + pid;
    }

    /** R201: a memory_sample as a trend reading (bytes to KB; no graphics figure in a sample). */
    private static JSONObject reading(JSONObject sample)
    {
        JSONObject reading = new JSONObject();
        try
        {
            reading.put("utc_ms", sample.optLong("utc_ms"));
            reading.put("java_kb", sample.optLong("heap_used") / 1024);
            reading.put("native_kb", sample.optLong("native_heap") / 1024);
            reading.put("graphics_kb", 0);
            reading.put("screen", sample.optString("screen", "unknown"));
        }
        catch (org.json.JSONException impossible)
        {
            // Plain numbers and words always fit.
        }
        return reading;
    }

    private static long totalKb(JSONObject sample)
    {
        return sample.optLong("java_kb") + sample.optLong("native_kb") + sample.optLong("graphics_kb");
    }

    private static String mb(JSONObject sample, boolean graphics)
    {
        return sample.optLong("java_kb") / 1024 + " · " + sample.optLong("native_kb") / 1024
            + (graphics ? " · " + sample.optLong("graphics_kb") / 1024 : "") + " MB";
    }

    /** Most call sites listed under "Slow work on screen"; the rest are counted in one line. */
    static final int SLOW_WORK_LINES = 15;

    /**
     * 0.159.1 item 3: "Slow work on screen", worst first. Each call site's total time (its events' ms, each counted
     * once more for every repeat folded into it), how often, its slowest, what kind and on which screen.
     */
    static String slowWork(List<JSONObject> window)
    {
        Map<String, long[]> totals = new TreeMap<>();
        Map<String, String> screens = new TreeMap<>();
        for (JSONObject found : named(window, "slow_work"))
        {
            String key = found.optString("kind") + " · " + found.optString("site");
            long ms = Math.max(0, found.optLong("ms"));
            long times = 1 + Math.max(0, found.optLong("repeats"));
            long[] sum = totals.computeIfAbsent(key, k -> new long[3]);
            sum[0] += ms * times;
            sum[1] += times;
            if (ms >= sum[2])
            {
                sum[2] = ms;
                screens.put(key, found.optString("screen"));
            }
        }
        if (totals.isEmpty())
            return "Slow work on screen: none recorded\n\n";
        List<Map.Entry<String, long[]>> worst = new ArrayList<>(totals.entrySet());
        worst.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
        StringBuilder out = new StringBuilder("Slow work on screen (worst first)\n");
        for (int i = 0; i < worst.size() && i < SLOW_WORK_LINES; i++)
        {
            Map.Entry<String, long[]> item = worst.get(i);
            long[] sum = item.getValue();
            out.append("- ").append(item.getKey()).append(": ").append(sum[0]).append(" ms in all, ").append(sum[1])
                .append(sum[1] == 1 ? " time" : " times").append(", slowest ").append(sum[2]).append(" ms on ")
                .append(screens.get(item.getKey())).append('\n');
        }
        if (worst.size() > SLOW_WORK_LINES)
            out.append("- and ").append(worst.size() - SLOW_WORK_LINES).append(" more call sites\n");
        return out.append('\n').toString();
    }

    /** R39: native memory at the window's start, its peak and the climb, foreground samples only. */
    static String memory(List<JSONObject> window)
    {
        long first = -1;
        long peak = 0;
        long peakAt = 0;
        for (JSONObject sample : named(window, "memory_sample"))
        {
            if (!sample.optBoolean("foreground", true))
                continue;
            long used = sample.optLong("native_heap");
            if (first < 0)
                first = used;
            if (used > peak)
            {
                peak = used;
                peakAt = sample.optLong("utc_ms");
            }
        }
        if (first < 0)
            return "Memory: no samples in this report\n\n";
        String line = "Memory (native, on screen): " + first / MB + " MB at the start, peak " + peak / MB + " MB at "
            + DiagnosticReportWindow.when(peakAt);
        if (peak - first > CLIMB_BYTES)
            line += " · FINDING: climbed " + (peak - first) / MB + " MB (R39 said within 50 MB on Home)";
        return line + "\n\n";
    }

    /** R277: the hero's top at 1080p (TvLayout.heroTop). */
    private static final int HERO_TOP_1080P = 112;

    /** Item 7: the Home hero in one line, never "None": minutes seen, changes, what held it, how full the pill got. */
    static String hero(List<JSONObject> window)
    {
        List<JSONObject> minutes = named(window, "home_hero_minute");
        if (minutes.isEmpty())
            return "Home hero: Home was not open for a whole minute in this report" + heroPlace(window) + "\n\n";
        int changes = 0;
        int fill = 0;
        Map<String, Integer> held = new TreeMap<>();
        for (JSONObject minute : minutes)
        {
            changes += minute.optInt("changes", 0);
            fill = Math.max(fill, minute.optInt("pill_percent", 0));
            String by = minute.optString("held_by");
            if (!by.isEmpty())
                held.merge(by, 1, Integer::sum);
        }
        StringBuilder text = new StringBuilder("Home hero: ").append(minutes.size()).append(" minutes on Home, ")
            .append(changes).append(changes == 1 ? " change" : " changes").append(", pill filled to ").append(fill)
            .append(" % at most");
        for (Map.Entry<String, Integer> reason : held.entrySet())
            text.append(" · held by ").append(reason.getKey()).append(" for ").append(reason.getValue()).append(" min");
        return text.append(heroPlace(window)).append("\n\n").toString();
    }

    /** R277: the hero's top at 1080p after each first frame, rebind and change; any top other than 112 is flagged. */
    static String heroPlace(List<JSONObject> window)
    {
        List<JSONObject> places = named(window, "home_hero_place");
        if (places.isEmpty())
            return " · place: not recorded";
        Map<Integer, Integer> wrong = new TreeMap<>();
        Map<String, Integer> wrongWhen = new TreeMap<>();
        for (JSONObject place : places)
        {
            int top = place.optInt("top_1080p", HERO_TOP_1080P);
            if (Math.abs(top - HERO_TOP_1080P) <= 1)
                continue;
            wrong.merge(top, 1, Integer::sum);
            wrongWhen.merge(place.optString("reason", "unknown"), 1, Integer::sum);
        }
        if (wrong.isEmpty())
            return " · place: " + places.size() + " checks, all at 112 px";
        StringBuilder text = new StringBuilder(" · place: ").append(places.size()).append(" checks · FINDING: top at");
        for (Map.Entry<Integer, Integer> top : wrong.entrySet())
            text.append(' ').append(top.getKey()).append(" px (").append(top.getValue()).append(')');
        text.append(" instead of 112 (R240), at");
        for (Map.Entry<String, Integer> when : wrongWhen.entrySet())
            text.append(' ').append(when.getKey()).append(" ×").append(when.getValue());
        return text.toString();
    }

    /** Item 8: promised fixes, checked: library reads per page visit, backups and settings written while playing. */
    static String spotChecks(List<JSONObject> window)
    {
        int visits = named(window, "page_switch").size();
        int reads = named(window, "indexed_library_counts").size();
        int backups = named(window, "backup_auto_done").size();
        int playingWrites = 0;
        for (JSONObject write : named(window, "setting_written"))
            if (write.optBoolean("playing") && !scannerKey(write.optString("key")))
                playingWrites++;
        StringBuilder text = new StringBuilder("Spot-checks\n");
        text.append("  Library reads: ").append(reads).append(" for ").append(visits).append(" page visits");
        if (visits > 0 && reads > visits)
            text.append(" · FINDING: more reads than visits (R18 said one at most)");
        text.append('\n');
        // #338: what each read was for, so that too many point at their cause.
        Map<String, Integer> why = new TreeMap<>();
        for (JSONObject read : named(window, "indexed_library_counts"))
            why.merge(read.optString("trigger", "not recorded"), 1, Integer::sum);
        for (Map.Entry<String, Integer> reason : why.entrySet())
            text.append("    ").append(reason.getValue()).append("×: ").append(reason.getKey()).append('\n');
        text.append("  Settings written while playing: ").append(playingWrites);
        if (playingWrites > 0)
            text.append(" · FINDING: playback should write nothing until it ends");
        text.append('\n');
        text.append("  Automatic backups: ").append(backups);
        List<JSONObject> states = named(window, "backup_auto_state");
        if (!states.isEmpty())
        {
            // R197: whether none was due, or one was missed.
            JSONObject state = states.get(states.size() - 1);
            String every = state.optString("every");
            long last = state.optLong("last_ms");
            text.append(" · set to ").append(every).append(" · last ")
                .append(last <= 0 ? "never" : DiagnosticReportWindow.when(last));
            long overdue = state.optLong("overdue_ms");
            if (backups == 0 && overdue > 24L * 60 * 60 * 1000)
                text.append(" · FINDING: overdue by ").append(overdue / (24L * 60 * 60 * 1000)).append(" days");
        }
        text.append('\n');
        return text.append('\n').toString();
    }

    /**
     * R276: results the library's own work writes down (scan times and outcomes, a backup's status) while something
     * plays are not the player's; they made "Settings written while playing" a false alarm.
     */
    static boolean scannerKey(String key)
    {
        return key.contains("scan") || key.contains("import") || key.startsWith("supernova_backup_auto")
            || key.startsWith("supernova_backup_status");
    }

    /** Items 4 and 5: step timings of slow jobs, and jobs run twice at once or straight after themselves. */
    static String jobs(List<JSONObject> window)
    {
        StringBuilder text = new StringBuilder("Jobs\n");
        List<JSONObject> searches = named(window, "search_results");
        if (!searches.isEmpty())
        {
            List<Long> read = new ArrayList<>();
            List<Long> rank = new ArrayList<>();
            List<Long> sort = new ArrayList<>();
            for (JSONObject search : searches)
            {
                read.add(search.optLong("read_ms"));
                rank.add(search.optLong("rank_ms"));
                sort.add(search.optLong("sort_ms"));
            }
            text.append("  Search (").append(searches.size()).append("): read ").append(median(read))
                .append(" ms, rank ").append(median(rank)).append(" ms, sort ").append(median(sort))
                .append(" ms (medians); slowest read ").append(most(read)).append(" ms\n");
        }
        for (JSONObject step : named(window, "job_steps"))
            text.append("  ").append(step.optString("job")).append(": ").append(step.optString("steps")).append('\n');
        Map<String, Integer> repeats = new TreeMap<>();
        Map<String, Long> lastStart = new TreeMap<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            String job = repeatable(event);
            if (job == null)
                continue;
            // #335: two places scanned one after the other is no repeat; each start says why it began.
            if (job.equals("Scan"))
                job += " of " + scanned(record);
            long at = record.optLong("utc_ms");
            Long before = lastStart.put(job, at);
            if (before != null && at - before < REPEAT_MS)
            {
                String trigger = record.optString("trigger");
                String why = trigger.isEmpty() ? "" : " (" + trigger.replace('_', ' ') + ")";
                repeats.merge(job + why, 1, Integer::sum);
            }
        }
        for (JSONObject overlap : named(window, "job_overlap"))
            repeats.merge(overlap.optString("job") + " (running twice at once)", 1, Integer::sum);
        if (repeats.isEmpty())
            text.append("  No job ran twice at once or straight after itself\n");
        for (Map.Entry<String, Integer> repeat : repeats.entrySet())
            text.append("  FINDING: ").append(repeat.getKey()).append(" ran again straight after itself ")
                .append(repeat.getValue()).append(repeat.getValue() == 1 ? " time\n" : " times\n");
        return text.append('\n').toString();
    }

    /** Which place a scan reads, as the report may name it. */
    private static String scanned(JSONObject record)
    {
        String place = record.optString("place");
        String source = place.isEmpty() ? record.optString("source_id") : place;
        return source.isEmpty() ? record.optString("domain", "an unnamed place").replace('_', ' ') : source;
    }

    /** The jobs watched for repeats, by the event each one writes when it runs. */
    static String repeatable(String event)
    {
        switch (event)
        {
            case "indexed_library_counts":
                return "Library read";
            case "backup_auto_done":
                return "Backup";
            case "search_results":
                return "Search";
            case "scan_started":
                return "Scan";
            default:
                return null;
        }
    }

    /** Item 12: time to start per source, stalls and rebuffering, late frames, subtitles not found. */
    static String playback(List<JSONObject> window)
    {
        Map<String, List<Long>> starts = new TreeMap<>();
        String source = "unknown";
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("playback_begin") || event.equals("playback_file"))
                source = record.optString("source", "unknown");
            if (event.equals("playback_attempt") && record.optString("operation").equals("OPEN")
                && record.optString("boundary").equals("FIRST_OUTPUT"))
                starts.computeIfAbsent(source, s -> new ArrayList<>()).add(record.optLong("attempt_elapsed_ms"));
        }
        List<Long> stalls = new ArrayList<>();
        // R485: filling up again after a pause is no stall.
        for (JSONObject end : named(window, "playback_buffering_end"))
            if (!end.optBoolean("after_pause"))
                stalls.add(end.optLong("duration_ms"));
        int late = named(window, "playback_late_frame_notice").size();
        int noSubtitles = named(window, "subtitles_not_found").size();
        int subtitles = named(window, "subtitles_found").size();
        int plays = named(window, "playback_begin").size();
        if (plays == 0 && starts.isEmpty())
            return "Playback: nothing played in this report\n\n";
        StringBuilder text = new StringBuilder("Playback (").append(plays).append(plays == 1 ? " play)\n" : " plays)\n");
        for (Map.Entry<String, List<Long>> start : starts.entrySet())
            text.append("  Time to start, ").append(start.getKey()).append(": ").append(median(start.getValue()))
                .append(" ms median, ").append(most(start.getValue())).append(" ms slowest")
                .append(thin(start.getValue().size())).append('\n');
        text.append(modeChanges(window));
        long stalled = 0;
        for (long stall : stalls)
            stalled += stall;
        text.append("  Rebuffering: ").append(stalls.size()).append(" times, ").append(stalled / 1000)
            .append(" s in all");
        if (most(stalls) > 5_000)
            text.append(" · FINDING: one stall of ").append(most(stalls) / 1000).append(" s");
        text.append('\n');
        text.append("  Late or dropped frames reported: ").append(late).append('\n');
        // R53: found and not found, so "none found" is told apart from "not looked for".
        text.append("  Subtitle files next to the video: ").append(subtitles).append(" found, ").append(noSubtitles)
            .append(" not found, ").append(Math.max(0, plays - subtitles - noSubtitles)).append(" not looked for\n");
        return text.append('\n').toString();
    }

    /** #338: one play that was slow may be the connection's doing: too few are said to be too few. */
    static String thin(int plays)
    {
        return plays >= DiagnosticHealthSummary.ENOUGH_TIMES ? ""
            : " (" + plays + (plays == 1 ? " play" : " plays") + ": too few to judge)";
    }

    /** #312: the TV changing its mode for a film: black for a moment, and no fault. */
    private static String modeChanges(List<JSONObject> window)
    {
        List<Long> took = new ArrayList<>();
        for (JSONObject change : named(window, "tv_mode_change"))
            if (change.optLong("ms", -1) >= 0)
                took.add(change.optLong("ms"));
        return took.isEmpty() ? "" : "  TV mode change: " + median(took) + " ms median, " + most(took) + " ms slowest, "
            + took.size() + (took.size() == 1 ? " time\n" : " times\n");
    }

    /** Item 11: text cut short or clipped, items out of line, blank pictures, each with its screen outline. */
    static String looks(List<JSONObject> window)
    {
        List<JSONObject> issues = named(window, "look_issue");
        if (issues.isEmpty())
            return "Looks: nothing measured out of place\n\n";
        Map<String, Integer> kinds = new TreeMap<>();
        for (JSONObject issue : issues)
            kinds.merge(issue.optString("screen") + " · " + issue.optString("kind") + " · " + look(issue), 1,
                        Integer::sum);
        StringBuilder text = new StringBuilder("Looks\n");
        for (Map.Entry<String, Integer> kind : kinds.entrySet())
            text.append("  ").append(kind.getKey()).append(" (").append(kind.getValue()).append("×)\n");
        return text.append('\n').toString();
    }

    /** #338: which text or picture, what it is there for, the row it is in and where on the screen. */
    private static String look(JSONObject issue)
    {
        String words = issue.optString("words");
        String row = issue.optString("row");
        String place = issue.optString("position");
        return issue.optString("item") + (words.isEmpty() ? "" : " “" + words + "”")
            + (issue.optString("role").isEmpty() ? "" : " · " + issue.optString("role"))
            + (row.isEmpty() ? "" : " · under “" + row + "”") + (place.isEmpty() ? "" : " · at " + place);
    }

    /** Item 13: the moments the owner marked, each with the screen it was on. */
    static String marks(List<JSONObject> window)
    {
        List<JSONObject> marks = named(window, "manual_problem_marker");
        if (marks.isEmpty())
            return "Marked moments: none\n\n";
        StringBuilder text = new StringBuilder("Marked moments\n");
        for (JSONObject mark : marks)
            text.append("  ").append(DiagnosticReportWindow.when(mark.optLong("utc_ms"))).append(' ')
                .append(mark.optString("screen", mark.optString("ui_screen"))).append('\n');
        return text.append('\n').toString();
    }
}
