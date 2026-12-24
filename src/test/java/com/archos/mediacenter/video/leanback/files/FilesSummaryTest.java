package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;


import org.junit.Test;

public class FilesSummaryTest
{
    private static final long MINUTE = 60_000L;

    @Test
    public void agoWording()
    {
        assertEquals("Not scanned yet", FilesSummary.ago(0, 5 * MINUTE));
        assertEquals("Just now", FilesSummary.ago(MINUTE, MINUTE + 1000));
        assertEquals("1 hour ago", FilesSummary.ago(MINUTE, 62 * MINUTE));
        assertEquals("2 days ago", FilesSummary.ago(MINUTE, MINUTE + 48 * 60 * MINUTE));
    }
}
