package com.archos.mediacenter.video.player;

import com.archos.mediacenter.utils.introdb.IntroSegments;

/**
 * Step 3, NOVA's "watched at the credits" (29 Nov, NOVA 6.6.9; brief 0158_F): stopping once the end credits have
 * started counts as watched, as it does on streaming services, instead of leaving an episode "nearly finished" with a
 * resume point in its credits. Done in our player without NOVA's database change (their columns and triggers need
 * the rest of their 6.6 series); resume progress is untouched until the credits begin.
 */
final class CreditsWatched
{
    /** Credits that start before this share of the video are a mistake in the segment data, not the end credits. */
    static final double EARLIEST_SHARE = 0.5;

    private CreditsWatched()
    {
    }

    /** Where the end credits start in ms, or -1 when the segments don't say (or they aren't near the end). */
    static long creditsStart(IntroSegments segments, long durationMs)
    {
        if (segments == null || durationMs <= 0)
            return -1;
        long earliest = -1;
        for (IntroSegments.Type type : new IntroSegments.Type[] {IntroSegments.Type.OUTRO,
                                                                  IntroSegments.Type.CREDITS})
        {
            for (IntroSegments.Segment segment : segments.get(type))
            {
                if (segment.startMs == null)
                    continue;
                long start = segment.startMs;
                if (start < durationMs * EARLIEST_SHARE || start >= durationMs)
                    continue;
                if (earliest < 0 || start < earliest)
                    earliest = start;
            }
        }
        return earliest;
    }

    /** True when playback stopped at {@code positionMs} inside the end credits. */
    static boolean watched(long positionMs, IntroSegments segments, long durationMs)
    {
        long credits = creditsStart(segments, durationMs);
        return credits > 0 && positionMs >= credits;
    }
}
