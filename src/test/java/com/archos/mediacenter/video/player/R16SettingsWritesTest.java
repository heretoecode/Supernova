package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * R16 (DIAGNOSTICS_0158_19; BRIEF_0158_E §1.8): 7 minutes of one episode wrote the viewed ranges to settings 472
 * times. The player samples every second and checkpoints every 10 s, as on the Shield; settings are written at one
 * moment every 30 s, and at once on pause. Fails before (a write per sample: 300 in 5 minutes); passes after.
 */
public class R16SettingsWritesTest
{
    @Test
    public void fiveMinutesOfPlaybackMakeAtMostTwelveSettingsWrites()
    {
        CoverageWrites writes = new CoverageWrites();
        int moments = 0;
        for (long second = 0; second <= 300; second++)
        {
            long now = 1_000_000L + second * 1000;
            writes.changed(now);
            if (second % 10 == 0 && writes.due(now))
            {
                if (writes.flush())
                    writes.written(now);
                writes.checkpointed(now);
                moments++;
            }
        }
        assertTrue("settings written " + moments + " times in 5 minutes", moments <= 12);
        assertTrue("but still written as it plays", moments >= 9);
    }

    @Test
    public void aPauseWritesAtOnce()
    {
        CoverageWrites writes = new CoverageWrites();
        writes.changed(1000);
        assertTrue("paused 3 s in: what was watched is written", writes.flush());
        writes.written(4000);
        assertEquals(false, writes.flush());
    }
}
