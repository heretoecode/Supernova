package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.diagnostics.ConnectionFigures.Did;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Arrays;

/** 0.161 (#121): what How Your Connections Did says of a week's figures (FILES.md; network-stats-v1/tv/01). */
@RunWith(RobolectricTestRunner.class)
public class ConnectionWeekTest
{
    private static final long MB = 1024 * 1024;
    private static final long SECOND = 1_000_000_000L;

    private static ConnectionWeek.Line line(double speed, long plays, long pauses, long drops, long scans)
    {
        return new ConnectionWeek.Line("integration", "Living-room NAS", "SMB", false,
                                       new Did((long) (speed * 10 * MB), 10 * SECOND, plays, pauses, drops, scans));
    }

    private static ConnectionWeek.Line drives(double speed, long plays, long drops)
    {
        return new ConnectionWeek.Line("usbdrive", "USB drives", "Backup #1 · Backup #2", true,
                                       new Did((long) (speed * 10 * MB), 10 * SECOND, plays, 0, drops, 0));
    }

    @Test
    public void theDrawnRowsReadAsDrawn()
    {
        assertEquals("SMB · Fine for 4K · 6 plays · 3 scans", line(92, 6, 0, 0, 3).second());
        assertEquals("No drops", line(92, 6, 0, 0, 3).reliability());
        assertEquals("SMB · Too slow for 4K at times: 4 pauses to fill up · 3 plays", line(9, 3, 4, 3, 0).second());
        assertEquals("Dropped 3×", line(9, 3, 4, 3, 0).reliability());
        assertEquals("Backup #1 · Backup #2 · Fine for everything · 14 plays", drives(120, 14, 0).second());
        assertEquals("No errors", drives(120, 14, 0).reliability());
    }

    @Test
    public void onePlayAndOneScanAreSingular()
    {
        assertEquals("SMB · Too slow for 4K at times: 1 pause to fill up · 1 play · 1 scan",
                     line(9, 1, 1, 0, 1).second());
        assertEquals("1 error", drives(120, 1, 1).reliability());
    }

    @Test
    public void nothingIsClaimedWithoutAFigure()
    {
        ConnectionWeek.Line unused = new ConnectionWeek.Line("cloud", "Put.io", "WebDAV", false, new Did());
        assertEquals("WebDAV · Not used this week", unused.second());
        assertEquals("Unknown", unused.reliability());
        assertEquals("Unknown", ConnectionWeek.speed(unused.did));
        assertEquals("SMB · Too little read to say · 1 scan", line(0.1, 0, 0, 0, 1).second());
        assertEquals("SMB · Played without a pause · 1 play", line(0.1, 1, 0, 0, 0).second());
        assertEquals("SMB · Too slow for 4K · 1 scan", line(4, 0, 0, 0, 1).second());
    }

    @Test
    public void redIsForPausesAndFrequentDrops()
    {
        assertFalse(line(92, 6, 0, 2, 3).worthALook());
        assertTrue(line(92, 6, 0, 3, 3).worthALook());
        assertTrue(line(92, 6, 1, 0, 3).worthALook());
        assertFalse(line(4, 6, 0, 0, 3).worthALook());
        assertTrue("a drive that can't be read is always worth a look", drives(120, 1, 1).worthALook());
    }

    @Test
    public void aSpeedUnderTheLineNeverReadsAsTheLine()
    {
        assertEquals("92 MB/s", ConnectionWeek.speed(line(92.7, 1, 0, 0, 0).did));
        assertEquals("9.9 MB/s", ConnectionWeek.speed(line(9.96, 1, 0, 0, 0).did));
        assertEquals("9 MB/s", ConnectionWeek.speed(line(9, 1, 0, 0, 0).did));
        assertEquals("10 MB/s", ConnectionWeek.speed(line(10, 1, 0, 0, 0).did));
    }

    @Test
    public void typesAreTheirConnectionsTogether()
    {
        assertEquals("SMB 60 MB/s · USB 120 MB/s",
                     ConnectionWeek.byType(Arrays.asList(line(90, 1, 0, 0, 0), line(30, 1, 0, 0, 0),
                                                         drives(120, 1, 0))));
        assertEquals("", ConnectionWeek.byType(Arrays.asList(line(0.1, 1, 0, 0, 0))));
    }
}
