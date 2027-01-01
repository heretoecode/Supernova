package com.archos.mediacenter.video.player;

import android.os.SystemClock;

import com.archos.mediacenter.utils.introdb.IntroSegments;

/** The offer to skip a part of the film: an opening, a recap or the credits. */
public final class SegmentPrompt
{
    public final IntroSegments.Type type;
    public final long start, target, expires;
    /** The button counts down and then skips by itself (#367, F6). */
    public final boolean counts;

    SegmentPrompt(IntroSegments.Type type, long target)
    {
        this(type, 0, target);
    }

    SegmentPrompt(IntroSegments.Type type, long start, long target)
    {
        this(type, start, target, false);
    }

    SegmentPrompt(IntroSegments.Type type, long start, long target, boolean counts)
    {
        this.counts = counts;
        this.type = type;
        this.start = start;
        this.target = target;
        expires = SystemClock.elapsedRealtime() + 5000;
    }
}
