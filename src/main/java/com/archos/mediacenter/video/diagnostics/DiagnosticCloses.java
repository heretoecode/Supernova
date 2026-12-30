package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/**
 * 0.160.4 item 1: why the app was closed, each time since the last report, from Android's own records. Those are
 * written by Android, so a death the app never saw (killed in the background, out of memory) is here too. Pure.
 */
final class DiagnosticCloses
{
    private DiagnosticCloses()
    {
    }

    static boolean isClose(String event)
    {
        return event.equals("previous_session_unclean_exit") || event.startsWith("android_process_exit");
    }

    static String all(List<JSONObject> window)
    {
        List<JSONObject> closes = new ArrayList<>();
        for (JSONObject record : window)
            if (isClose(record.optString("event")))
                closes.add(record);
        if (closes.isEmpty())
            return "Why the app was closed: Android has no close on record since the last report\n\n";
        closes.sort((a, b) -> Long.compare(b.optLong("exit_utc_ms"), a.optLong("exit_utc_ms")));
        StringBuilder text = new StringBuilder("Why the app was closed (Android's own records, newest first): ")
            .append(closes.size()).append('\n');
        // #336: up to nine identical lines in one minute hid the closes that matter.
        Map<String, Integer> same = new LinkedHashMap<>();
        Map<String, Integer> memory = new HashMap<>();
        for (JSONObject close : closes)
        {
            String line = line(close);
            same.merge(line, Math.max(1, close.optInt("processes", 1)), Integer::sum);
            memory.merge(line, held(close), Math::max);
        }
        for (Map.Entry<String, Integer> line : same.entrySet())
        {
            int most = memory.get(line.getKey());
            text.append("  ").append(String.format(line.getKey(), line.getValue() == 1 ? "" : line.getValue() + " × ",
                                                   most > 0 ? ", holding " + most + " MB" : "")).append('\n');
        }
        return text.append('\n').toString();
    }

    private static int held(JSONObject close)
    {
        long kb = close.optLong("pss_kb", 0);
        return (int) ((kb > 0 ? kb : close.optLong("rss_kb", 0)) / 1024);
    }

    /** One close; how often (%1$s) and the memory held (%2$s) are filled in once the same ones are counted. */
    private static String line(JSONObject close)
    {
        StringBuilder text = new StringBuilder(DiagnosticReportWindow.when(close.optLong("exit_utc_ms")))
            .append("  %1$s").append(DiagnosticHealthSummary.reasonClosed(close).replace("%", "%%")).append("%2$s");
        String page = close.optString("last_page");
        String process = close.optString("process_name");
        if (process.contains(":"))
            text.append(" · Supernova’s helper processes, not the app itself");
        else
            text.append(page.isEmpty() ? " · page not known" : " · on " + page.replace("%", "%%"));
        long peak = close.optLong("last_memory_kb") / 1024;
        if (peak > 0)
            text.append(" · ").append(peak).append(" MB when last weighed");
        if (fault(close))
            text.append(" · FINDING");
        return text.toString();
    }

    /** A crash, no answer or running out of memory: Supernova's to mend. The rest is Android's housekeeping. */
    static boolean fault(JSONObject close)
    {
        int reason = close.optInt("reason");
        boolean onScreen = close.optInt("importance", 100) <= 200;
        return reason == 4 || reason == 5 || reason == 6 || reason == 7 || reason == 9 || reason == 3 && onScreen;
    }
}
