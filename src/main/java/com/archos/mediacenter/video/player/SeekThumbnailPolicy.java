package com.archos.mediacenter.video.player;

/** Thread-safe scheduling decisions; no disk, network or playback work occurs on the caller. */
public final class SeekThumbnailPolicy
{
    public static final long LOCAL_INTERVAL_MS = 10000;
    public static final long NETWORK_INTERVAL_MS = 45000;
    public static final long MAX_INTERVAL_MS = 120000;
    /**
     * R61 (owner, 11 Dec): while scrubbing, the nearest picture within about 30 s is shown; otherwise the time alone.
     */
    public static final long REACH_MS = 30000;
    /** R61: the rough set across the whole file comes first, one picture every three minutes. */
    public static final long ROUGH_STEP_MS = 180000;
    private long intervalMs;
    private boolean enabled = true;
    private boolean buffering;
    private boolean seeking;
    private boolean foreground = true;
    private boolean pip;
    private boolean playing = true;
    private long lastExtractMs;

    public SeekThumbnailPolicy(boolean network)
    {
        intervalMs = network ? NETWORK_INTERVAL_MS : LOCAL_INTERVAL_MS;
    }

    public synchronized long intervalMs()
    {
        return intervalMs;
    }

    /** R61: a slow picture is no reason to stop (it was: one picture per play); only a stutter backs off. */
    public synchronized void extracted(long elapsedMs)
    {
        lastExtractMs = elapsedMs;
    }

    /** R61: playback actually stuttered while a picture was being made: build half as often (at most every 2 min). */
    public synchronized void stuttered()
    {
        intervalMs = Math.min(MAX_INTERVAL_MS, intervalMs * 2);
    }

    /** How long the last picture took (diagnostics). */
    public synchronized long lastExtractMs()
    {
        return lastExtractMs;
    }

    public synchronized void state(boolean enabled, boolean buffering, boolean seeking, boolean foreground, boolean pip,
                                   boolean playing)
    {
        this.enabled = enabled;
        this.buffering = buffering;
        this.seeking = seeking;
        this.foreground = foreground;
        this.pip = pip;
        this.playing = playing;
    }

    public synchronized String skipReason(boolean explicit)
    {
        // P124 (owner, 11 Dec): chapter cards ask for their pictures whatever the seek preview setting; only the
        // background build of video frames follows it.
        if (!enabled && !explicit)
            return "disabled";
        if (buffering)
            return "buffering";
        if (seeking)
            return "seeking";
        if (!foreground)
            return "background";
        if (pip)
            return "pip";
        // R61: pictures keep being made while paused (the quiet time is the best time).
        return "";
    }
}
