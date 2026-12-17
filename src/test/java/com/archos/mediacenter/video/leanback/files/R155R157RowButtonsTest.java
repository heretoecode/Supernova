package com.archos.mediacenter.video.leanback.files;

import android.view.KeyEvent;
import com.archos.mediacenter.video.leanback.settings.OpenBackup;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** R155, R156, R157 (FILES.md): which buttons a focused row carries, and the words they lead to. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class R155R157RowButtonsTest
{
    @Test
    public void folderButtonsOfferOnlyWhatApplies()
    {
        assertEquals(Arrays.asList("Open", "Add to library", "Exclude"), FolderBrowser.rowButtons(false, false));
        assertEquals(Arrays.asList("Open", "Exclude"), FolderBrowser.rowButtons(true, false));
        assertEquals(Arrays.asList("Open", "Include"), FolderBrowser.rowButtons(false, true));
    }

    @Test
    public void leftAndRightStopAtTheEnds()
    {
        assertEquals(1, FolderBrowser.buttonMove(KeyEvent.KEYCODE_DPAD_RIGHT, 0, 3));
        assertEquals(2, FolderBrowser.buttonMove(KeyEvent.KEYCODE_DPAD_RIGHT, 2, 3));
        assertEquals(0, FolderBrowser.buttonMove(KeyEvent.KEYCODE_DPAD_LEFT, 0, 3));
        assertEquals(1, FolderBrowser.buttonMove(KeyEvent.KEYCODE_DPAD_DOWN, 1, 3));
    }

    @Test
    public void excludeSaysHowManyTitlesLeave()
    {
        assertEquals("Movies excluded · 31 titles leave the library", FolderBrowser.leavingLine("Movies", 31));
        assertEquals("Flow excluded · 1 title leaves the library", FolderBrowser.leavingLine("Flow", 1));
        assertEquals("Empty folder excluded", FolderBrowser.leavingLine("Empty folder", 0));
    }

    @Test
    public void drivePillsSayWhereTheyStand()
    {
        assertEquals("In library", FilesPage.drivePill(true, false));
        assertEquals("Not added", FilesPage.drivePill(false, false));
        assertEquals("Excluded", FilesPage.drivePill(true, true));
    }

    @Test
    public void aBackupRowSaysWhatItIs()
    {
        assertEquals(Arrays.asList("Restore", "Details"), FolderBrowser.backupButtons());
        String line = OpenBackup.line(0L, 110 * 1024L);
        assertTrue(line, line.startsWith("Supernova backup · "));
        assertTrue(line, line.endsWith(" · 110 KB"));
    }
}
