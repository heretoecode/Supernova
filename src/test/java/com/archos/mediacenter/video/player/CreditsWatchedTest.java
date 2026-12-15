package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.utils.introdb.IntroSegments;
import org.junit.Test;

/** Step 3, NOVA's watched at the credits: stopping in the end credits counts as watched; before them, it doesn't. */
public class CreditsWatchedTest
{
    private static final long LENGTH = 46 * 60_000L;

    private static IntroSegments credits(long startMs)
    {
        IntroSegments segments = new IntroSegments();
        segments.add(IntroSegments.Type.INTRO, new IntroSegments.Segment(30_000L, 90_000L, 0, 0, "test"));
        segments.add(IntroSegments.Type.CREDITS, new IntroSegments.Segment(startMs, null, 0, 0, "test"));
        return segments;
    }

    @Test
    public void stoppingInTheCreditsIsWatched()
    {
        long start = 44 * 60_000L;
        assertEquals(start, CreditsWatched.creditsStart(credits(start), LENGTH));
        assertTrue(CreditsWatched.watched(start + 5_000, credits(start), LENGTH));
        assertFalse("a minute before the credits is still resumable",
                    CreditsWatched.watched(start - 60_000, credits(start), LENGTH));
    }

    @Test
    public void noSegmentsOrCreditsInTheFirstHalfChangeNothing()
    {
        // R67: without credits data the last 5 % counts as watched (2:18 of 46 minutes), so test before it.
        assertFalse(CreditsWatched.watched(40 * 60_000L, null, LENGTH));
        assertFalse(CreditsWatched.watched(40 * 60_000L, new IntroSegments(), LENGTH));
        assertEquals("credits marked in the first half are bad data", -1,
                     CreditsWatched.creditsStart(credits(10 * 60_000L), LENGTH));
    }
}
