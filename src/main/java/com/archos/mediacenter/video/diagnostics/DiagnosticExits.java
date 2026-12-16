package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** R52 (11 Dec report): each app exit is logged once, not again at every start. Pure, for tests. */
final class DiagnosticExits
{
    /** How many exits are remembered (Android keeps a handful). */
    static final int KEPT = 16;

    private DiagnosticExits()
    {
    }

    /** True the first time this exit (process and time) is seen after {@code since}; remembers it. */
    static boolean firstTime(Set<String> seen, int pid, long timestamp, long since)
    {
        if (timestamp <= since)
            return false;
        return seen.add(timestamp + ":" + pid);
    }

    /** Item 14: the app's processes that end within this of each other are one exit (12 Dec: three lines for one). */
    static final long SAME_EXIT_MS = 3000;

    /** True when two process exits are the same exit of the app. */
    static boolean sameExit(long first, long other)
    {
        return Math.abs(first - other) <= SAME_EXIT_MS;
    }

    /** The newest {@link #KEPT} exits, so the record never grows. */
    static Set<String> trimmed(Set<String> seen)
    {
        List<String> all = new ArrayList<>(seen);
        all.sort((a, b) -> Long.compare(time(b), time(a)));
        Set<String> kept = new HashSet<>();
        for (int i = 0; i < Math.min(KEPT, all.size()); i++)
            kept.add(all.get(i));
        return Collections.unmodifiableSet(kept);
    }

    private static long time(String entry)
    {
        try
        {
            return Long.parseLong(entry.substring(0, entry.indexOf(':')));
        }
        catch (RuntimeException unreadable)
        {
            return 0;
        }
    }
}
