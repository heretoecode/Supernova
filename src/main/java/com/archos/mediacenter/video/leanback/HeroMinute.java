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
        if (changes == 0)
            line += " · held by: " + (held.isEmpty() ? "nothing seen" : held);
        start = now;
        changes = 0;
        held = "";
        return line;
    }
}
