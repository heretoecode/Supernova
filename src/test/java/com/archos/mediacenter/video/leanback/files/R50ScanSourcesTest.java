package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R50 (11 Dec report): the background scanner went through two SFTP sources; the second, the old record of the same
 * seedbox spelt another way, failed its sign-in on every scan. The clean-up now takes such a record out of the
 * scanner's list, and a folder removed from Connections is never scanned. Made-up servers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R50ScanSourcesTest
{
    @Test
    public void theSameFolderSpeltTwiceLeavesTheScannersListOnce()
    {
        List<String> scanner = Arrays.asList("sftp://seedbox.example.net/media",
                                             "sshj://seedbox.example.net:22/media/",
                                             "sftp://seedbox.example.net/downloads",
                                             "sftp://seedbox.example.net/media",
                                             "file:///storage/emulated/0/Movies");
        assertEquals(Collections.singletonList("sshj://seedbox.example.net:22/media/"),
                     StaleConnections.duplicateScanRoots(scanner));
        assertTrue(StaleConnections.duplicateScanRoots(Collections.singletonList("sftp://a.example/x")).isEmpty());
    }

    @Test
    public void theOldRecordIsNeverScannedAgain()
    {
        Context context = RuntimeEnvironment.getApplication();
        ShortcutDbAdapter.VIDEO.addShortcut(context, new ShortcutDbAdapter.Shortcut("Seedbox",
                                                                                     "sftp://seedbox.example.net/media"));
        ShortcutDbAdapter.VIDEO.addShortcut(context, new ShortcutDbAdapter.Shortcut("Seedbox",
                                                                                     "sshj://seedbox.example.net:22/media/"));
        for (ShortcutDbAdapter.Shortcut shortcut : shortcuts(context))
            ShortcutDbAdapter.VIDEO.setRescanShortcut(context, true, shortcut.getName());
        assertEquals(2, ShortcutDbAdapter.VIDEO.getRescanUris(context).size());
        assertEquals(1, StaleConnections.sweepScanner(context));
        List<Uri> scanned = ShortcutDbAdapter.VIDEO.getRescanUris(context);
        assertEquals("the old record is out of the scanner's list; the one Files shows stays",
                     Collections.singletonList(Uri.parse("sftp://seedbox.example.net/media")), scanned);
        assertEquals("nothing more to take out", 0, StaleConnections.sweepScanner(context));
    }

    private static List<ShortcutDbAdapter.Shortcut> shortcuts(Context context)
    {
        try (android.database.Cursor cursor = ShortcutDbAdapter.VIDEO.queryAllShortcuts(context))
        {
            return ShortcutDbAdapter.VIDEO.cursorToShortcutList(cursor);
        }
    }
}
