package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * Step 4 (owner, 6 Dec 2026: "a week without reporting"): the findings Claude needs, worked out from this report's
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
        return memory(window) + hero(window) + spotChecks(window) + jobs(window) + playback(window) + looks(window)
            + marks(window);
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

    /** Item 7: the Home hero in one line, never "None": minutes seen, changes, what held it, how full the pill got. */
    static String hero(List<JSONObject> window)
    {
        List<JSONObject> minutes = named(window, "home_hero_minute");
        if (minutes.isEmpty())
            return "Home hero: Home was not open for a whole minute in this report\n\n";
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
        return text.append("\n\n").toString();
    }

    /** Item 8: promised fixes, checked: library reads per page visit, backups and settings written while playing. */
    static String spotChecks(List<JSONObject> window)
    {
        int visits = named(window, "page_switch").size();
        int reads = named(window, "indexed_library_counts").size();
        int backups = named(window, "backup_auto_done").size();
        int playingWrites = 0;
        for (JSONObject write : named(window, "setting_written"))
            if (write.optBoolean("playing"))
                playingWrites++;
        StringBuilder text = new StringBuilder("Spot-checks\n");
        text.append("  Library reads: ").append(reads).append(" for ").append(visits).append(" page visits");
        if (visits > 0 && reads > visits)
            text.append(" · FINDING: more reads than visits (R18 said one at most)");
        text.append('\n');
        text.append("  Settings written while playing: ").append(playingWrites);
        if (playingWrites > 0)
            text.append(" · FINDING: playback should write nothing until it ends");
        text.append('\n');
        text.append("  Automatic backups: ").append(backups).append('\n');
        return text.append('\n').toString();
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
            long at = record.optLong("utc_ms");
            Long before = lastStart.put(job, at);
            if (before != null && at - before < REPEAT_MS)
                repeats.merge(job, 1, Integer::sum);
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
            if (event.equals("playback_begin"))
                source = record.optString("source", "unknown");
            if (event.equals("playback_attempt") && record.optString("operation").equals("OPEN")
                && record.optString("boundary").equals("FIRST_OUTPUT"))
                starts.computeIfAbsent(source, s -> new ArrayList<>()).add(record.optLong("attempt_elapsed_ms"));
        }
        List<Long> stalls = new ArrayList<>();
        for (JSONObject end : named(window, "playback_buffering_end"))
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
                .append(" ms median, ").append(most(start.getValue())).append(" ms slowest\n");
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

    /** Item 11: text cut short or clipped, items out of line, blank pictures, each with its screen outline. */
    static String looks(List<JSONObject> window)
    {
        List<JSONObject> issues = named(window, "look_issue");
        if (issues.isEmpty())
            return "Looks: nothing measured out of place\n\n";
        Map<String, Integer> kinds = new TreeMap<>();
        for (JSONObject issue : issues)
            kinds.merge(issue.optString("screen") + " · " + issue.optString("kind") + " · "
                        + issue.optString("item"), 1, Integer::sum);
        StringBuilder text = new StringBuilder("Looks\n");
        for (Map.Entry<String, Integer> kind : kinds.entrySet())
            text.append("  ").append(kind.getKey()).append(" (").append(kind.getValue()).append("×)\n");
        return text.append('\n').toString();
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
