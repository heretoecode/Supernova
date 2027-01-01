package com.archos.mediacenter.video.player;

/**
 * Settings › Playback › Resume › Start a little earlier (owner, 27 Nov 2026; SETTINGS.md round 1): a resumed video
 * starts a few seconds before where you stopped, so you pick the thread back up. Off · 5 s · 10 s · 30 s · 60 s (#367), default 5.
 * A chosen chapter or bookmark starts exactly where it is.
 */
public final class StartEarlier
{
    public static final String KEY = "supernova_start_earlier";
    public static final String DEFAULT = "5";
    // R30 (owner, 10 Dec): words in full, "5 seconds", not "5 s".
    public static final String[] LABELS = {"Off", "5 seconds", "10 seconds", "30 seconds", "60 seconds"};
    public static final String[] VALUES = {"0", "5", "10", "30", "60"};

    private StartEarlier()
    {
    }

    /** The resume position moved back by the chosen seconds, never before the start. Pure, for tests. */
    public static int from(int positionMs, String stored)
    {
        int seconds = Integer.parseInt(DEFAULT);
        for (String value : VALUES)
        {
            if (value.equals(stored))
            {
                seconds = Integer.parseInt(value);
            }
        }
        if (positionMs <= 0)
        {
            return positionMs;
        }
        return Math.max(0, positionMs - seconds * 1000);
    }
}
