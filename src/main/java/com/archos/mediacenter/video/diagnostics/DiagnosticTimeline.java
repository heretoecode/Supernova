package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/**
 * #338: what was done, minute by minute in local time, near the top of the report: a screenshot is named by its time,
 * so it can be laid beside what Supernova was doing then. Pure.
 */
final class DiagnosticTimeline
{
    /** The newest minutes shown; older ones are counted. */
    static final int MINUTES = 80;
    /** So many things in one minute; the rest are counted. */
    static final int IN_A_MINUTE = 8;

    private DiagnosticTimeline()
    {
    }

    static String all(List<JSONObject> window)
    {
        Map<String, List<String>> minutes = new LinkedHashMap<>();
        for (JSONObject record : window)
        {
            String said = said(record);
            if (said.isEmpty())
                continue;
            List<String> minute = minutes.computeIfAbsent(DiagnosticReportWindow.when(record.optLong("utc_ms")),
                                                          when -> new ArrayList<>());
            if (minute.isEmpty() || !minute.get(minute.size() - 1).equals(said))
                minute.add(said);
        }
        if (minutes.isEmpty())
            return "What was done: nothing in this report\n\n";
        StringBuilder text = new StringBuilder("What was done (local time, oldest first)\n");
        int before = Math.max(0, minutes.size() - MINUTES);
        if (before > 0)
            text.append("  and ").append(before).append(" minutes before these\n");
        for (Map.Entry<String, List<String>> minute : new ArrayList<>(minutes.entrySet()).subList(before, minutes.size()))
        {
            List<String> done = minute.getValue();
            text.append("  ").append(minute.getKey()).append("  ")
                .append(String.join(" · ", done.subList(0, Math.min(IN_A_MINUTE, done.size()))));
            if (done.size() > IN_A_MINUTE)
                text.append(" · and ").append(done.size() - IN_A_MINUTE).append(" more");
            text.append('\n');
        }
        return text.append('\n').toString();
    }

    private static String said(JSONObject record)
    {
        switch (record.optString("event"))
        {
            case "owner_action":
                return record.optString("words").replace("MainActivityLeanback › ", "");
            case "owner_mark":
                return "MARKED this moment";
            case "app_session_begin":
                return "Supernova on the screen";
            case "app_session_end":
                return "Supernova left";
            case "playback_begin":
                return "a video started";
            case "playback_end":
                return "the video ended";
            case "main_thread_freeze":
                return "THE SCREEN FROZE";
            case "uncaught_exception":
                return "CRASHED";
            default:
                return "";
        }
    }
}
