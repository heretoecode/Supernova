package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Settings › Library › Look for new videos (owner, 26 Nov; SETTINGS.md): five choices, six hours by default. */
public class LookForNewVideosTest
{
    @Test
    public void eachChoiceSetsTheScheduler()
    {
        assertEquals(3 * AutomaticScanChoices.HOUR, LookForNewVideos.period("3"));
        assertEquals(6 * AutomaticScanChoices.HOUR, LookForNewVideos.period("6"));
        assertEquals(12 * AutomaticScanChoices.HOUR, LookForNewVideos.period("12"));
        assertEquals(24 * AutomaticScanChoices.HOUR, LookForNewVideos.period("24"));
        assertEquals("Only when I ask turns the scheduled scan off", 0, LookForNewVideos.period("0"));
    }

    @Test
    public void anythingElseIsSixHours()
    {
        assertEquals(6, LookForNewVideos.hours((String) null));
        assertEquals(6, LookForNewVideos.hours("7"));
        assertEquals(5, LookForNewVideos.LABELS.length);
        assertEquals(LookForNewVideos.LABELS.length, LookForNewVideos.VALUES.length);
    }
}
