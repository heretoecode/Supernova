package com.archos.mediacenter.video.leanback.files;

import android.text.TextUtils;

import com.archos.mediacenter.video.scanning.ScanProgress;

import java.util.List;

/** Scan library's words for each step, moved from FilesPage (whose size may only shrink, RATCHETS.json). */
final class FilesScanWords
{
    private FilesScanWords()
    {
    }

    /**
     * Scan library narrates every step, never a bare "Scanning" (FILES.md, `tv/23`): Connecting to Seedbox… →
     * Looking in Seedbox · 42% → Found 3 new videos → Done · 3 new · 1 missing; a failure says so in place
     * ("Couldn't connect to Living-room NAS"). Pure, for tests.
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
        switch (p.failure)
        {
        case NONE:
            List<String> parts = new java.util.ArrayList<>();
            parts.add("Done");
            parts.add(p.added + " new");
            if (p.removed > 0)
            {
                parts.add(p.removed + " missing");
            }
            if (p.updated > 0)
            {
                parts.add(p.updated + " updated");
            }
            return TextUtils.join(" · ", parts);
        case CANCELLED:
            return "Stopped";
        case SIGN_IN:
            return "Log in again to " + source;
        case TIMEOUT:
            return source + " took too long to answer";
        case PERMISSION:
            return source + " didn't allow Supernova in";
        case STORAGE:
            return "Couldn't read " + source;
        default:
            return "Couldn't connect to " + source;
        }
    }

    /** A source name short enough for the narration (the rest of the line stays). */
    static String shortName(String name)
    {
        int room = FilesPage.NARRATION_MAX - 22;
        return name.length() <= room ? name : name.substring(0, room - 1) + "…";
    }
}
