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
        assertEquals(Arrays.asList("Open", "Add to library", "More"),
                     FolderBrowser.rowButtons(true, false, false, true));
        assertEquals(Arrays.asList("Open", "Exclude", "More"), FolderBrowser.rowButtons(true, true, false, true));
        assertEquals(Arrays.asList("Open", "Include", "More"), FolderBrowser.rowButtons(true, false, true, true));
        assertEquals(Arrays.asList("Play", "Details", "More"), FolderBrowser.rowButtons(false, true, false, true));
        assertEquals("nothing else to offer: no More", Arrays.asList("Play", "Exclude"),
                     FolderBrowser.rowButtons(false, false, false, false));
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
    public void excludeSaysHowManyVideosLeaveAndThatTheFilesStay()
    {
        assertEquals("Its 31 videos leave your library pages. The files stay on the drive.",
                     FolderBrowser.leavingLine(31, true, false));
        assertEquals("Its 1 video leaves your library pages. The files stay on the server.",
                     FolderBrowser.leavingLine(1, true, true));
        assertEquals("It leaves your library pages. The file stays on the drive.",
                     FolderBrowser.leavingLine(1, false, false));
        assertEquals("nothing leaves an empty folder", "The files stay on the drive.",
                     FolderBrowser.leavingLine(0, true, false));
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
