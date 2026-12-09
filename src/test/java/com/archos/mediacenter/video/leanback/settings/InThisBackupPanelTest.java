package com.archos.mediacenter.video.leanback.settings;

import com.archos.mediacenter.video.utils.backup.BackupCategory;
import java.util.Calendar;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

/** `settings-v3/tv/14b`: the words of In This Backup, worked out without a backup file. */
public class InThisBackupPanelTest {
    private static long at(int day, int hour, int minute) {
        Calendar when = Calendar.getInstance(Locale.UK);
        when.set(2026, Calendar.DECEMBER, day, hour, minute, 0);
        return when.getTimeInMillis();
    }

    @Test
    public void headingSaysTodayYesterdayOrTheDay() {
        long now = at(9, 18, 40);
        assertEquals("Today 08:10", InThisBackupPanel.heading(at(9, 8, 10), now));
        assertEquals("Yesterday 21:10", InThisBackupPanel.heading(at(8, 21, 10), now));
        assertEquals("Tue 24 Nov 21:10", InThisBackupPanel.heading(at(9, 21, 10) - 15L * 86400000L, now));
    }

    @Test
    public void madeOnPutsTheVersionLast() {
        assertEquals("Everything · 4.2 MB · made on Supernova 0.158.9",
                     InThisBackupPanel.made("0.158.9 · Everything · 4.2 MB"));
        assertEquals("124 KB", InThisBackupPanel.made("124 KB"));
    }

    @Test
    public void partsSayWhatIsInAndWhatIsNot() {
        List<String[]> all = InThisBackupPanel.parts(EnumSet.allOf(BackupCategory.class));
        assertEquals(6, all.size());
        assertEquals("All tabs", all.get(0)[1]);
        assertEquals("Yes, without passwords", all.get(4)[1]);
        assertEquals("Not in this backup", all.get(5)[1]);
        List<String[]> some = InThisBackupPanel.parts(EnumSet.of(BackupCategory.AUDIO, BackupCategory.HISTORY));
        assertEquals("Some tabs", some.get(0)[1]);
        assertEquals("Not in this backup", some.get(1)[1]);
        assertEquals("In this backup", some.get(2)[1]);
    }
}
