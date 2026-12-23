package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 0.161 (#121): the week's figures per connection, from the events the report is made of. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class ConnectionFiguresTest
{
    private static final long NOON = 1_766_404_800_000L;
    private static final long DAY = 86_400_000L;
    private static final long MB = 1024 * 1024;
    private static final long SECOND = 1_000_000_000L;

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    private ConnectionFigures figures()
    {
        ConnectionFigures figures = new ConnectionFigures(folder.getRoot());
        figures.read(NOON);
        return figures;
    }

    private static void stream(ConnectionFigures figures, String place, String boundary, long megabytes, long seconds,
                               int retries, long utc)
    {
        figures.heard("transport_read",
                      new Object[] {"place", place, "boundary", boundary, "bytes", megabytes * MB, "read_ns",
                                    seconds * SECOND, "explicit_retries", retries},
                      utc, 0);
    }

    @Test
    public void aStreamCountsOnceWhenItEnds()
    {
        ConnectionFigures figures = figures();
        for (String boundary : new String[] {"REQUESTED", "OPENED", "FIRST_BYTES", "WINDOW", "EOF"})
            stream(figures, "SMB 1", boundary, 400, 4, 0, NOON);
        assertNull(figures.week(NOON).get("SMB 1"));
        stream(figures, "SMB 1", "CLOSED", 920, 10, 0, NOON);
        assertEquals(92, figures.week(NOON).get("SMB 1").speed(), 0.01);
        assertEquals(0, figures.week(NOON).get("SMB 1").drops());
    }

    @Test
    public void reconnectsAndFailedReadsAreDrops()
    {
        ConnectionFigures figures = figures();
        stream(figures, "WebDAV 1", "CLOSED", 90, 10, 2, NOON);
        stream(figures, "WebDAV 1", "TIMEOUT", 0, 0, 0, NOON);
        stream(figures, "WebDAV 1", "STOPPED", 90, 10, 0, NOON);
        assertEquals(3, figures.week(NOON).get("WebDAV 1").drops());
        assertEquals(9, figures.week(NOON).get("WebDAV 1").speed(), 0.01);
    }

    @Test
    public void onlyAPauseInTheMiddleOfAFilmCounts()
    {
        ConnectionFigures figures = figures();
        figures.heard("playback_begin", new Object[] {"source", "webdavs", "place", "WebDAV 1"}, NOON, 1_000);
        figures.heard("playback_buffering_start", new Object[0], NOON, 3_000);
        figures.heard("playback_buffering_start", new Object[0], NOON, 60_000);
        figures.heard("playback_attempt", new Object[] {"operation", "SEEK", "boundary", "REQUESTED"}, NOON, 90_000);
        figures.heard("playback_buffering_start", new Object[0], NOON, 90_500);
        figures.heard("seek_complete", new Object[0], NOON, 96_000);
        figures.heard("playback_buffering_start", new Object[0], NOON, 101_000);
        figures.heard("playback_end", new Object[] {"reason", "finished"}, NOON, 200_000);
        figures.heard("playback_buffering_start", new Object[0], NOON, 300_000);
        assertEquals(1, figures.week(NOON).get("WebDAV 1").plays());
        assertEquals("the start, the jump and after the end are no fault of the connection's", 1,
                     figures.week(NOON).get("WebDAV 1").pauses());
    }

    @Test
    public void aConnectionsFoldersAreOneScan()
    {
        ConnectionFigures figures = figures();
        for (String batch : new String[] {"a", "a", "a", "b"})
            figures.heard("scan_complete", new Object[] {"place", "SFTP 1", "batch_id", batch}, NOON, 0);
        figures.heard("scan_complete", new Object[] {"batch_id", "c", "domain", "local_import"}, NOON, 0);
        assertEquals(2, figures.week(NOON).get("SFTP 1").scans());
        assertEquals("a scan of the device's own folders belongs to no connection", 1, figures.week(NOON).size());
    }

    @Test
    public void drivesHaveTheirMinutesAndTheirFaults()
    {
        ConnectionFigures figures = figures();
        figures.heard("drive_minute", new Object[] {"place", "Drive 1", "files", 20L, "bytes", 240 * MB, "read_ns",
                                                    2 * SECOND}, NOON, 0);
        figures.heard("drive_read_fault", new Object[] {"place", "Drive 1", "failure", "IOException"}, NOON, 0);
        assertEquals(120, figures.week(NOON).get("Drive 1").speed(), 0.01);
        assertEquals(1, figures.week(NOON).get("Drive 1").drops());
    }

    @Test
    public void aWeekIsTodayAndTheSixDaysBefore()
    {
        ConnectionFigures figures = figures();
        stream(figures, "SMB 1", "CLOSED", 100, 1, 0, NOON - 7 * DAY);
        stream(figures, "SMB 1", "CLOSED", 50, 1, 0, NOON - 6 * DAY);
        stream(figures, "SMB 1", "CLOSED", 30, 1, 0, NOON);
        stream(figures, "SMB 1", "CLOSED", 900, 1, 0, NOON + 3 * DAY);
        assertEquals("the clock was once ahead: that day isn't here yet", 40, figures.week(NOON).get("SMB 1").speed(),
                     0.01);
        assertTrue("nothing for a month: nothing to show", figures.week(NOON + 30 * DAY).isEmpty());
    }

    @Test
    public void tooLittleReadGivesNoSpeed()
    {
        ConnectionFigures figures = figures();
        stream(figures, "SMB 1", "CLOSED", 3, 1, 0, NOON);
        assertEquals(-1, figures.week(NOON).get("SMB 1").speed(), 0);
    }

    @Test
    public void theFiguresOutliveARestartAndOldDaysGo() throws Exception
    {
        ConnectionFigures figures = figures();
        stream(figures, "SMB 1", "CLOSED", 100, 1, 1, NOON - 8 * DAY);
        stream(figures, "SMB 1", "CLOSED", 92, 1, 0, NOON);
        figures.save(NOON);
        File kept = new File(folder.getRoot(), "connection-figures-v1.json");
        String text = new String(Files.readAllBytes(kept.toPath()), StandardCharsets.UTF_8);
        assertFalse("old days go: " + text, text.contains(String.valueOf(ConnectionFigures.day(NOON - 8 * DAY))));

        ConnectionFigures next = new ConnectionFigures(folder.getRoot());
        stream(next, "SMB 1", "CLOSED", 92, 1, 0, NOON + DAY);
        next.save(NOON + DAY);
        assertTrue("nothing is written over before it has been read", text.equals(
            new String(Files.readAllBytes(kept.toPath()), StandardCharsets.UTF_8)));
        next.read(NOON + DAY);
        assertEquals("yesterday's and today's together", 184 * MB, next.week(NOON + DAY).get("SMB 1").bytes);
        assertEquals(0, next.week(NOON + DAY).get("SMB 1").drops());
    }

    /** R336: a Shield that lost its power starts with the clock years behind, until it hears the time. */
    @Test
    public void aClockThatStartsYearsBehindKeepsTheWeek()
    {
        ConnectionFigures before = figures();
        stream(before, "SMB 1", "CLOSED", 92, 1, 0, NOON - DAY);
        before.save(NOON);
        long behind = NOON - 900 * DAY;
        ConnectionFigures after = new ConnectionFigures(folder.getRoot());
        after.read(behind);
        stream(after, "SMB 1", "CLOSED", 500, 1, 0, behind);
        after.save(behind);
        assertEquals("the time has been heard", 92, after.week(NOON).get("SMB 1").speed(), 0.01);
        assertEquals("and after the next start", 92, figures().week(NOON).get("SMB 1").speed(), 0.01);
        ConnectionFigures many = new ConnectionFigures(folder.getRoot());
        many.read(behind);
        for (int day = 1; day < 40; day++)
            stream(many, "SMB 1", "CLOSED", 10, 1, 0, behind + day * DAY);
        many.save(behind);
        ConnectionFigures kept = new ConnectionFigures(folder.getRoot());
        kept.read(behind);
        assertEquals("only so many days that haven't come", ConnectionFigures.KEPT_DAYS, kept.daysForTest());
    }

    @Test
    public void aBrokenFileStartsTheWeekAgain() throws Exception
    {
        File kept = new File(folder.getRoot(), "connection-figures-v1.json");
        Files.write(kept.toPath(), "{\"2044".getBytes(StandardCharsets.UTF_8));
        ConnectionFigures figures = figures();
        stream(figures, "SMB 1", "CLOSED", 92, 1, 0, NOON);
        figures.save(NOON);
        assertEquals(92 * MB, figures().week(NOON).get("SMB 1").bytes);
    }

    @Test
    public void theReportHasTheSameFigures()
    {
        ConnectionFigures figures = figures();
        assertTrue(ConnectionFigures.report(figures.week(NOON)).contains("nothing measured in the last 7 days"));
        figures.heard("playback_begin", new Object[] {"place", "WebDAV 1"}, NOON, 0);
        figures.heard("playback_buffering_start", new Object[0], NOON, 60_000);
        stream(figures, "WebDAV 1", "CLOSED", 90, 10, 3, NOON);
        String text = ConnectionFigures.report(figures.week(NOON));
        assertTrue(text, text.contains("WebDAV 1: 9.0 MB/s, 1 play, 1 pause to fill up, 3 drops, 0 scans · FINDING"));
    }
}
