package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;
import java.util.ArrayList;
import java.util.List;

/** #338: what Supernova was busy with at a moment: the jobs under way, its workers, and the screen's own reads. */
final class Busy
{
    static final String NOTHING = "nothing known";
    private static volatile String read = "";
    private static volatile long readAt;

    private Busy()
    {
    }

    /** The screen's own thread waited for the disk, the database or the network here. */
    static void waitedFor(String kind, String site)
    {
        read = kind.replace('_', ' ') + " at " + site;
        readAt = SystemClock.uptimeMillis();
    }

    /** All that was going on between {@code from} (uptime) and now. */
    static String since(long from)
    {
        List<String> all = new ArrayList<>(DiagnosticJobs.running());
        if (readAt >= from && !read.isEmpty())
            all.add("the screen's own " + read);
        String workers = DiagnosticTimings.workers();
        if (!workers.equals("none"))
            all.add(workers);
        return all.isEmpty() ? NOTHING : String.join(", ", all);
    }
}
