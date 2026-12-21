package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * Back up automatically (owner, 27 Nov; decided 3 Dec): Off · Every day · Every week (default) · Every month; keeps
 * the last five automatic backups and never removes one made by hand.
 */
public class AutoBackupTest
{
    private static final long DAY = 24L * 60 * 60 * 1000;

    @Test
    public void everyWeekIsTheDefaultAndOffNeverRuns()
    {
        long now = 100 * DAY;
        assertTrue("the first one runs at once", AutoBackup.due(null, 0, now));
        assertFalse(AutoBackup.due("week", now - 6 * DAY, now));
        assertTrue(AutoBackup.due("week", now - 7 * DAY, now));
        assertTrue(AutoBackup.due("day", now - DAY, now));
        assertFalse(AutoBackup.due("month", now - 29 * DAY, now));
        assertFalse(AutoBackup.due("off", 0, now));
    }

    @Test
    public void aFailedBackupIsTriedAgainAndSaysHowLate()
    {
        long now = 100 * DAY;
        long hour = DAY / 24;
        assertTrue(AutoBackup.dueNow("week", now - 8 * DAY, 0, now));
        assertFalse("not at every start", AutoBackup.dueNow("week", now - 8 * DAY, now - hour, now));
        assertTrue("tried again the same day", AutoBackup.dueNow("week", now - 8 * DAY, now - 6 * hour, now));
        assertFalse(AutoBackup.dueNow("week", now - DAY, 0, now));
        assertEquals(DAY, AutoBackup.overdueMs("week", now - 8 * DAY, now));
        assertEquals(0, AutoBackup.overdueMs("off", now - 8 * DAY, now));
    }

    @Test
    public void keepsTheLastFiveAutomaticBackupsAndNeverOnesMadeByHand()
    {
        List<File> newestFirst = new ArrayList<>();
        for (int i = 0; i < 8; i++)
        {
            newestFirst.add(new File(AutoBackup.fileName((20 - i) * DAY)));
            newestFirst.add(new File("Supernova backup made by hand " + i + ".zip"));
        }
        List<File> removed = AutoBackup.surplus(newestFirst);
        assertEquals(3, removed.size());
        for (File gone : removed)
            assertTrue(gone.getName().startsWith(AutoBackup.PREFIX));
        assertEquals(newestFirst.get(10), removed.get(0));
    }
}
