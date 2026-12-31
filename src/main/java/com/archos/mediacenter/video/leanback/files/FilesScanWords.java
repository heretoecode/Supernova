package com.archos.mediacenter.video.leanback.files;


import com.archos.mediacenter.video.scanning.ScanProgress;

import java.util.Collection;


/** Scan library's words for each step, moved from FilesPage (whose size may only shrink, RATCHETS.json). */
final class FilesScanWords
{
    /** About 45 characters at most; long source names end "…". */
    private static final int NARRATION_MAX = 45;

    private FilesScanWords()
    {
    }

    /**
     * Library Care's Scan one source narrates every step (FILES.md, `tv/23`): Connecting to Seedbox… → Looking in
     * Seedbox · 42% → Found 3 new videos; then nothing, unless it failed ("Couldn't look on Living-room NAS").
     */
    static String narrate(ScanProgress p)
    {
        String source = shortName(p.sourceLabel == null || p.sourceLabel.isEmpty() ? "your library" : p.sourceLabel);
        if (p.running && p.stopping)
        {
            return "Stopping…";
        }
        if (p.running)
        {
            if (p.total <= 0 && p.checked <= 0)
            {
                return "Connecting to " + source + "…";
            }
            if (p.total > 0 && p.checked >= p.total && p.added > 0)
            {
                return "Found " + p.added + (p.added == 1 ? " new video" : " new videos");
            }
            if (p.total > 0)
            {
                long percent = Math.max(0, Math.min(100, p.checked * 100 / p.total));
                return "Looking in " + source + " · " + percent + "%";
            }
            return "Looking in " + source;
        }
        if (p.failure == ScanProgress.Failure.SIGN_IN)
        {
            return "Log in again to " + source;
        }
        return failed(p) ? "Couldn't look on " + source : "";
    }

    /** Stopping a scan, or asking for one that already runs, is no failure. */
    private static boolean failed(ScanProgress p)
    {
        return !p.running && p.failure != ScanProgress.Failure.NONE && p.failure != ScanProgress.Failure.CANCELLED
            && p.failure != ScanProgress.Failure.BUSY;
    }

    /**
     * Beside Files' tabs (RULES › Scan status; #324): "Looking for new videos…" while the top bar's ring turns,
     * "Couldn't look on Seedbox" when a scan has failed, until the next one; else the button's own "Scan library".
     */
    static String status(boolean looking, ScanProgress p, int waiting)
    {
        if (looking)
        {
            return p != null && p.stopping ? "Stopping…"
                : "Looking for new videos…" + (waiting == 0 ? "" : " · " + waiting + " more waiting");
        }
        String failure = p == null || p.running ? "" : narrate(p);
        return failure.isEmpty() ? "Scan library" : failure;
    }

    /** Under Scan one source: what it does; while scanning, the step and how many wait for their turn. */
    static String oneSource(boolean scanning, ScanProgress now, Collection<String> waiting)
    {
        if (scanning)
        {
            String step = now != null && now.running ? narrate(now) : "Looking for new videos…";
            return waiting.isEmpty() ? step : step + " · " + waiting.size() + " waiting";
        }
        return waiting.isEmpty() ? "One drive, server or folder only"
            : String.join(", ", waiting) + (waiting.size() == 1 ? " is waiting for its turn"
                                                                 : " are waiting for their turn");
    }

    /** A source name short enough for the narration (the rest of the line stays). */
    static String shortName(String name)
    {
        int room = NARRATION_MAX - 22;
        return name.length() <= room ? name : name.substring(0, room - 1) + "…";
    }
}
