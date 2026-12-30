package com.archos.mediacenter.video.diagnostics;

import java.util.function.BiConsumer;

/** Frame callback deltas are UI scheduling evidence, not decoded-video dropped-frame counters. */
public final class DiagnosticFrameMetrics
{
    private final String screen;
    private final BiConsumer<String, Object[]> sink;
    private long previous, frames, slow, longest, started;
    /** #338: of them, while something moved: the remote was in use. */
    private long movingFrames, movingSlow;
    private double hz = ScreenRate.USUAL_HZ;
    private String page = "";

    public DiagnosticFrameMetrics(String screen, long openedNanos, BiConsumer<String, Object[]> sink)
    {
        this.screen = screen;
        this.started = openedNanos;
        this.sink = sink;
    }

    public void frame(long nanos)
    {
        frame(nanos, ScreenRate.USUAL_HZ, false);
    }

    /** {@code rate} is how fast the TV draws now (#312), {@code moving} whether the remote was just used. */
    void frame(long nanos, double rate, boolean moving)
    {
        if (Math.abs(rate - hz) >= 0.01)
        {
            if (frames > 0)
                flush(nanos, "rate_changed");
            hz = rate;
            // The black screen of the change itself is nobody's slow picture.
            previous = 0;
        }
        if (previous > 0 && nanos > previous)
        {
            long delta = nanos - previous;
            boolean late = delta > ScreenRate.lateNanos(hz);
            frames++;
            slow += late ? 1 : 0;
            movingFrames += moving ? 1 : 0;
            movingSlow += moving && late ? 1 : 0;
            longest = Math.max(longest, delta);
        }
        previous = nanos;
        if (nanos - started >= 60_000_000_000L)
            flush(nanos, "minute");
    }

    /** P121 (2): the frames so far are summarised for the page before; later frames count for {@code next}. */
    public void page(long nanos, String next)
    {
        if (frames > 0)
            flush(nanos, "page_changed");
        page = next == null ? "" : next;
    }

    public void flush(long nanos, String reason)
    {
        sink.accept("ui_frame_summary", new Object[] {"screen", screen, "page", page, "frames", frames,
                                                      "slow_frames", slow,
                                                      "moving_frames", movingFrames, "moving_slow", movingSlow,
                                                      "refresh_hz", hz, "threshold_ms",
                                                      ScreenRate.lateNanos(hz) / 1_000_000, "longest_ms", longest / 1_000_000.0,
                                                      "window_ms", Math.max(0, nanos - started) / 1_000_000, "reason",
                                                      reason, "measurement", "choreographer_callback_delta"});
        started = nanos;
        frames = slow = longest = previous = movingFrames = movingSlow = 0;
    }
}
