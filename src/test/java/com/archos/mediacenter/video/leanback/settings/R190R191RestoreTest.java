package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * R190 (owner, 14 Dec): an automatic backup shows the clock with its arrow, one you made the save icon (they all had
 * the same clock). R191: the list is headed "Restore which backup?" (RULES §5).
 */
public class R190R191RestoreTest
{
    @Test
    public void automaticAndOwnBackupsHaveDifferentIcons()
    {
        assertEquals("history", BackupRows.restoreIcon(AutoBackup.PREFIX + "2026-12-14 0300.zip"));
        assertEquals("save", BackupRows.restoreIcon("Before the move.zip"));
    }

    @Test
    public void theRestoreListIsHeadedRestoreWhichBackup()
    {
        assertTrue(BackupRows.RESTORE_HEADING.endsWith("Restore which backup?"));
    }
}
