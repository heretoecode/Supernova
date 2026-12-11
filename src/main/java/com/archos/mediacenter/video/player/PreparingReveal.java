package com.archos.mediacenter.video.player;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * R45 + R51 (owner, 11 Dec; video of a Continue Watching episode): Preparing playback appeared with a stand-in title,
 * then the real logo swapped in and the badge pushed the lines down, then the backdrop popped in. Now nothing shows
 * until every part is ready (the logo, the age badge and the backdrop), or about 300 ms have passed, and then the
 * whole screen appears at once with one fade. Each part is drawn once.
 */
final class PreparingReveal
{
    /** The longest Preparing playback waits for its parts before it shows what it has. */
    static final long LONGEST_WAIT_MS = 300;

    /** Shows the screen; told why ("all_ready" or "waited") and which parts were still missing ("" for none). */
    interface Show
    {
        void show(String why, String missing, long waitedMs);
    }

    private final Set<String> waiting = new LinkedHashSet<>();
    private final Show show;
    private final long started;
    private boolean shown;
    private int shows;

    PreparingReveal(long now, Show show, String... parts)
    {
        this.started = now;
        this.show = show;
        for (String part : parts)
        {
            if (part != null)
                waiting.add(part);
        }
    }

    /** Shows at once when there is nothing to wait for. */
    void start(long now)
    {
        if (waiting.isEmpty())
            reveal("all_ready", now);
    }

    /** One part is ready (or known to be absent): shows the screen once the last part is in. */
    void ready(String part, long now)
    {
        waiting.remove(part);
        if (waiting.isEmpty())
            reveal("all_ready", now);
    }

    /** About 300 ms have passed: shows what is there; a part that arrives later is never drawn over it. */
    void timeout(long now)
    {
        reveal("waited", now);
    }

    boolean shown()
    {
        return shown;
    }

    /** How many times the screen was shown: always 0 or 1. */
    int shows()
    {
        return shows;
    }

    /** True while the part may still be drawn: before the screen shows, or a part that was ready in time. */
    boolean mayDraw(String part)
    {
        return !shown || !waiting.contains(part);
    }

    private void reveal(String why, long now)
    {
        if (shown)
            return;
        shown = true;
        shows++;
        show.show(why, String.join(",", waiting), now - started);
    }
}
