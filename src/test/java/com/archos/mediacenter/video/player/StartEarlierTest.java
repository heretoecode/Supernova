package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Settings › Playback › Resume › Start a little earlier (owner, 27 Nov): Off · 5 · 10 · 30 s, default 5. */
public class StartEarlierTest
{
    @Test
    public void aResumedVideoStartsTheChosenSecondsBack()
    {
        assertEquals(595_000, StartEarlier.from(600_000, StartEarlier.DEFAULT));
        assertEquals(590_000, StartEarlier.from(600_000, "10"));
        assertEquals(570_000, StartEarlier.from(600_000, "30"));
        assertEquals("Off starts exactly where you stopped", 600_000, StartEarlier.from(600_000, "0"));
    }

    @Test
    public void neverBeforeTheStart()
    {
        assertEquals(0, StartEarlier.from(3_000, "5"));
        assertEquals(0, StartEarlier.from(0, "30"));
        assertEquals("an unknown value is the default", 595_000, StartEarlier.from(600_000, "7"));
    }
}
