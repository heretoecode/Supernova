package com.archos.mediacenter.video.diagnostics;

import java.util.Map;
import java.util.TreeMap;

/**
 * Step 4 item 6 (owner, 6 Dec 2026: less noise): the scanner's idle state, cards binding their artwork and backup
 * steps that went well are folded into one line a minute ("quiet_minute": artwork_bind 214 · scanner idle 12), so
 * the detailed log keeps room for what matters. Anything that failed is never folded. Pure but for the clock it is given.
 */
final class DiagnosticQuiet
{
    static final long MINUTE_MS = 60_000L;
    private final Map<String, Integer> counts = new TreeMap<>();
    private long minuteStart = -1;

    /** True when this event is folded into the minute's line instead of being written. */
    boolean fold(String event, Object[] fields, long now)
    {
        if (minuteStart < 0)
            minuteStart = now;
        String name = quiet(event, fields);
        if (name == null)
            return false;
        counts.merge(name, 1, Integer::sum);
        return true;
    }

    /** The minute's line once a minute has passed and something was folded, else null. */
    String due(long now)
    {
        if (minuteStart < 0 || now - minuteStart < MINUTE_MS)
            return null;
        minuteStart = now;
        if (counts.isEmpty())
            return null;
        StringBuilder line = new StringBuilder();
        for (Map.Entry<String, Integer> count : counts.entrySet())
        {
            if (line.length() > 0)
                line.append(" · ");
            line.append(count.getKey()).append(' ').append(count.getValue());
        }
        counts.clear();
        return line.toString();
    }

    /** The name an event is counted under when it is noise, else null. */
    static String quiet(String event, Object[] fields)
    {
        if (event.contains("fail") || event.contains("error"))
            return null;
        if (event.equals("scanner_state"))
        {
            boolean idle = Boolean.FALSE.equals(field(fields, "network_active"))
                && Boolean.FALSE.equals(field(fields, "local_import"))
                && Integer.valueOf(0).equals(field(fields, "metadata_remaining"));
            return idle ? "scanner idle" : null;
        }
        // artwork_ready stays: its timings are R24's measure of how fast posters arrive.
        if (event.equals("artwork_bind"))
            return event;
        if (event.equals("backup_setting_skipped"))
            return event;
        return null;
    }

    static Object field(Object[] fields, String name)
    {
        for (int i = 0; i + 1 < fields.length; i += 2)
            if (name.equals(fields[i]))
                return fields[i + 1];
        return null;
    }
}
