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
        return why(positionMs, segments, null, durationMs) != null;
    }

    /** R67: with no credits data, the last 5 % counts as watched, at most the last 3 minutes. */
    static final double LAST_SHARE = 0.05;
    static final long LAST_MAX_MS = 3L * 60 * 1000;

    /**
     * R67 + R68 (owner, 11 Dec: "Watched means watched"): why a stop at {@code positionMs} counts as watched, or null
     * when it doesn't. A stop inside the end credits (IntroDB, TheIntroDB, ChaptersDB or the file's credits chapter)
     * counts, however it got there (a chapter jump included); without credits data, a stop in the last 5 % (at most
     * the last 3 minutes).
     */
    static String why(long positionMs, IntroSegments segments, java.util.List<PlaybackChapters.Chapter> chapters,
                      long durationMs)
    {
        if (positionMs <= 0 || durationMs <= 0)
            return null;
        long credits = creditsStart(segments, durationMs);
        long chapter = creditsChapterStart(chapters, durationMs);
        if (chapter > 0 && (credits < 0 || chapter < credits))
            credits = chapter;
        if (credits > 0)
            return positionMs >= credits ? "in_credits" : null;
        long window = Math.min(LAST_MAX_MS, (long) (durationMs * LAST_SHARE));
        return positionMs >= durationMs - window ? "near_end" : null;
    }

    /** Where the file's credits chapter starts ("Credits", "End credits", "Outro"…), or -1. */
    static long creditsChapterStart(java.util.List<PlaybackChapters.Chapter> chapters, long durationMs)
    {
        if (chapters == null || durationMs <= 0)
            return -1;
        for (PlaybackChapters.Chapter chapter : chapters)
        {
            String title = chapter.title.toLowerCase(java.util.Locale.ROOT);
            boolean credits = title.contains("credit") || title.contains("outro") || title.equals("end")
                              || title.contains("ending") || title.contains("générique");
            if (credits && chapter.startMs >= durationMs * EARLIEST_SHARE && chapter.startMs < durationMs)
                return chapter.startMs;
        }
        return -1;
    }
}
