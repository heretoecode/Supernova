package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.archos.mediacenter.video.transfers.FollowedSeries;
import com.archos.mediacenter.video.transfers.Transfer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/** What Files › Transfers says of a copy at every step (TRANSFERS.md, `transfers-v6/tv/02`–`05`). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class TransferWordsTest
{
    private static final long MB = 1_000_000L;

    private static long at(int day, int hour, int minute)
    {
        Calendar when = Calendar.getInstance();
        when.clear();
        when.set(2026, Calendar.DECEMBER, day, hour, minute);
        return when.getTimeInMillis();
    }

    private static final long NOW = at(22, 18, 40);

    private static TransferWords.Now now(int atOnce)
    {
        return new TransferWords.Now(NOW, atOnce, 10, false);
    }

    private static Transfer copy(long size)
    {
        Transfer copy = new Transfer("1", "smb://nas/films/salt.mkv", "The Salt Road", "Seedbox", false, "", "salt.mkv",
                                     -1, "", false, 1);
        copy.size = size;
        return copy;
    }

    @Test public void sizesReadAsOnTheFilesOwnRows()
    {
        assertEquals("2.1 GB", TransferWords.size(2_100 * MB));
        assertEquals("62 GB", TransferWords.size(62_000 * MB));
        assertEquals("100 GB", TransferWords.size(99_990 * MB));
        assertEquals("850 MB", TransferWords.size(850 * MB));
        assertEquals("1 TB", TransferWords.size(999_990 * MB));
        assertEquals("0 bytes", TransferWords.size(-5));
        assertEquals("1.4 of 2.1 GB", TransferWords.amount(1_410 * MB, 2_100 * MB));
        assertEquals("850 MB of 2.1 GB", TransferWords.amount(850 * MB, 2_100 * MB));
        assertEquals("never more than there is", "2.1 of 2.1 GB", TransferWords.amount(2_200 * MB, 2_100 * MB));
    }

    @Test public void aWaitingCopySaysWhatItWaitsFor()
    {
        Transfer copy = copy(4_200 * MB);
        copy.hold = Transfer.Hold.TURN;
        assertEquals("From Seedbox · 4.2 GB · one copy at a time", TransferWords.second(copy, now(1)));
        assertEquals("From Seedbox · 4.2 GB · 2 copies at a time", TransferWords.second(copy, now(2)));
        copy.hold = Transfer.Hold.SCAN;
        assertEquals("From Seedbox · 4.2 GB · after the scan", TransferWords.second(copy, now(1)));
        copy.hold = Transfer.Hold.WATCHING;
        copy.done = 400 * MB;
        assertEquals("From Seedbox · 400 MB of 4.2 GB · after you've watched", TransferWords.second(copy, now(1)));
        copy.nextTry = NOW + 30_000;
        copy.why = Transfer.Why.UNREACHABLE;
        assertEquals("From Seedbox · 400 MB of 4.2 GB · no answer yet, tries again by itself",
                     TransferWords.second(copy, now(1)));
        copy.why = Transfer.Why.CHANGING;
        assertEquals("From Seedbox · 400 MB of 4.2 GB · still being written, tries again by itself",
                     TransferWords.second(copy, now(1)));
        copy.why = Transfer.Why.CHECK_FAILED;
        assertEquals("From Seedbox · 400 MB of 4.2 GB · didn't match, copied again by itself",
                     TransferWords.second(copy, now(1)));
        copy.why = Transfer.Why.DRIVE_AWAY;
        assertEquals("From Seedbox · 400 MB of 4.2 GB · goes on when its drive is back",
                     TransferWords.second(copy, now(1)));
        assertEquals("a size nobody has told us yet isn't made up", "From Seedbox · about to start",
                     TransferWords.second(copy(0), now(1)));
    }

    @Test public void aStoppedCopySaysWhy()
    {
        Transfer copy = copy(4_200 * MB);
        copy.state = Transfer.State.STOPPED;
        String[] whys = {"The drive it goes to is full", "It's no longer on Seedbox",
                         "The folder it goes to can't be written to", "The drive it goes to can't hold a file over 4 GB",
                         "The copy didn't match the original, twice", "Seedbox doesn't answer"};
        Transfer.Why[] each = {Transfer.Why.FULL, Transfer.Why.GONE, Transfer.Why.CANNOT_WRITE, Transfer.Why.TOO_BIG,
                               Transfer.Why.CHECK_FAILED, Transfer.Why.UNREACHABLE};
        for (int index = 0; index < each.length; index++)
        {
            copy.why = each[index];
            assertEquals(whys[index], TransferWords.second(copy, now(1)));
        }
        assertEquals("Stopped", TransferWords.pill(copy));
        assertEquals("The Salt Road · 4.2 GB", TransferWords.name(copy));
    }

    @Test public void moreThanTheDriveHoldsAsksForRoomNotForAnOk()
    {
        Transfer copy = copy(62_000 * MB);
        copy.state = Transfer.State.NEEDS_OK;
        copy.leaves = -5_000 * MB;
        assertEquals("Paused: needs 5 GB more room", TransferWords.second(copy, now(1)));
        assertEquals("Paused: needs 5 GB more room", TransferWords.shortSecond(copy, now(1)));
    }

    @Test public void aFinishedCopySaysWhenAndWhatBecameOfTheOriginal()
    {
        Transfer copy = copy(14_800 * MB);
        copy.state = Transfer.State.FINISHED;
        copy.finished = at(22, 18, 2);
        assertEquals("Today · 18:02 · 14.8 GB from Seedbox", TransferWords.second(copy, now(1)));
        copy.finished = at(21, 23, 41);
        copy.sourceRemoved = true;
        assertEquals("Yesterday · 23:41 · 14.8 GB from Seedbox · network copy removed",
                     TransferWords.second(copy, now(1)));
        copy.sourceRemoved = false;
        copy.sourceLeft = true;
        assertEquals("Yesterday · 23:41 · 14.8 GB from Seedbox · network copy couldn't be removed",
                     TransferWords.second(copy, now(1)));
        copy.sourceLeft = false;
        copy.sourceWaits = true;
        assertEquals("Yesterday · 23:41 · 14.8 GB from Seedbox · network copy kept, not in your library yet",
                     TransferWords.second(copy, now(1)));
        assertNull("back to In library on its own row", TransferWords.filePill(copy));
    }

    @Test public void aFollowedSeriesSaysWhatCameLast()
    {
        FollowedSeries series = new FollowedSeries(7, "Marshals", "");
        assertEquals("Every new episode, from any connection", TransferWords.following(series, NOW));
        series.last = "S1 E6";
        series.lastAt = at(22, 9, 0);
        assertEquals("Every new episode, from any connection · last: S1 E6 today",
                     TransferWords.following(series, NOW));
        series.lastAt = at(2, 9, 0);
        assertEquals("Every new episode, from any connection · last: S1 E6 2 Dec", TransferWords.following(series, NOW));
    }

    @Test public void theSettingsValuesReadPlainly()
    {
        assertEquals("10% · 100 GB", TransferWords.keepFree(10, 1_000_000 * MB));
        assertEquals("10%", TransferWords.keepFree(10, 0));
        assertEquals("Slow down", TransferWords.whileWatching("slow"));
        assertEquals("Pause", TransferWords.whileWatching("pause"));
        assertEquals("Carry on", TransferWords.whileWatching("carry_on"));
        assertEquals("02:00–07:00", TransferWords.fullSpeed(2));
        assertEquals("over midnight", "22:00–03:00", TransferWords.fullSpeed(22));
        assertEquals("Off", TransferWords.fullSpeed(-1));
    }
}
