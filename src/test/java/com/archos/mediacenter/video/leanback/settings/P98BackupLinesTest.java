package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.Set;
import java.util.TimeZone;

import org.junit.Test;

/**
 * P98 (REVIEW_0158_19; BRIEF_0158_E §1.7): each backup in Restore reads "Fri 4 Dec · 10:36", then "0.158.19 ·
 * Everything · 124 KB"; the 10:36 backup (126,815 bytes) showed as "0.1 MB". Fails before (one line, "0.1 MB");
 * passes after.
 */
public class P98BackupLinesTest
{
    @Test
    public void twoLinesWithVersionWhatAndSize()
    {
        TimeZone was = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        try
        {
            Calendar at = Calendar.getInstance();
            at.clear();
            at.set(2026, Calendar.DECEMBER, 4, 10, 36);
            assertEquals("Fri 4 Dec · 10:36\n0.158.19 · Everything · 124 KB",
                         BackupFolder.describe(at.getTimeInMillis(), "0.158.19", "Everything", 126_815));
        }
        finally
        {
            TimeZone.setDefault(was);
        }
    }

    @Test
    public void underOneMegabyteInKilobytesFromOneWithOneDecimal()
    {
        assertEquals("124 KB", BackupFolder.size(126_815));
        assertEquals("1 KB", BackupFolder.size(200));
        assertEquals("1.4 MB", BackupFolder.size(1_468_006));
    }

    @Test
    public void whatTheBackupHolds()
    {
        assertEquals("Some things", BackupFolder.what(Set.of("HOME")));
    }
}
