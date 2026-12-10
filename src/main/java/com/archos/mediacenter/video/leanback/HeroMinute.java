package com.archos.mediacenter.video.leanback;

/**
 * P97 (owner, 4 Dec 2026): a diagnostics line each minute on Home, so the next report says whether the hero changed by
 * itself and, if not, what held it (a recent key press, the page scrolled, one hero only, animations off, Home not in
 * front). Pure, for tests.
 */
final class HeroMinute
{
    static final long MINUTE_MS = 60_000L;
    private long start = -1;
    private int changes;
    private String held = "";
    private float fill;
    /** Step 4 item 7: the last minute's figures, for the report's Home hero line. */
    int lastChanges;
    String lastHeld = "";
    int lastFillPercent;

    /** Step 4 item 7: how full the pill got this minute (0 to 1). */
    void fill(float now)
    {
        fill = Math.max(fill, now);
    }

    /** What stops the next change now, or "" when nothing does. */
    static String heldBy(boolean onHome, boolean windowFocused, boolean atTop, boolean idle, boolean animations,
                         int heroes)
    {
        if (!onHome || !windowFocused)
            return "Home not in front";
        if (heroes < 2)
            return "one hero only";
        if (!atTop)
            return "scrolled";
        if (!animations)
            return "animations off";
        if (!idle)
            return "recent key press";
        return "";
    }

    /** Records one tick; once a minute returns the line ("3 changes" or "0 changes · held by: scrolled"). */
    String note(long now, boolean changed, String reason)
    {
        if (start < 0)
            start = now;
        if (changed)
            changes++;
        if (reason != null && !reason.isEmpty())
            held = reason;
        if (now - start < MINUTE_MS)
            return null;
        String line = changes == 1 ? "1 change" : changes + " changes";
        lastChanges = changes;
        lastHeld = changes == 0 ? (held.isEmpty() ? "nothing seen" : held) : "";
        lastFillPercent = Math.round(Math.min(1f, fill) * 100);
        if (changes == 0)
            line += " · held by: " + lastHeld;
        line += " · pill filled to " + lastFillPercent + " %";
        start = now;
        changes = 0;
        held = "";
        fill = 0;
        return line;
    }
}
