package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.net.Uri;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R36 (owner, 10 Dec 2026): deleting a film, then a show, each first tried a WebDAV copy on a cloud service removed
 * weeks before (its message shown) and a second SFTP source (sign-in refused) before the one connection Files shows
 * deleted the file. Copies on connections the owner no longer has are never tried and leave the library; one file
 * recorded twice is deleted once. Made-up servers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R36StaleConnectionsTest
{
    private static final List<Uri> CONNECTIONS = Collections.singletonList(Uri.parse("sftp://seedbox.example.net/"));

    @Test
    public void aCopyOnARemovedConnectionIsStaleTheShownConnectionsAreNot()
    {
        assertTrue("the removed cloud service's WebDAV copy",
                   StaleConnections.stale(Uri.parse("webdavs://webdav.cloud.example/Films/Heart.mkv"), CONNECTIONS));
        assertFalse("the connection Files shows",
                    StaleConnections.stale(Uri.parse("sftp://seedbox.example.net/media/Films/Heart.mkv"),
                                           CONNECTIONS));
        assertFalse("the same server spelt sshj:// with port 22",
                    StaleConnections.stale(Uri.parse("sshj://seedbox.example.net:22/media/Films/Heart.mkv"),
                                           CONNECTIONS));
        assertTrue("an SFTP source on a server Files doesn't list",
                   StaleConnections.stale(Uri.parse("sftp://10.0.0.9:2222/media/Films/Heart.mkv"), CONNECTIONS));
        assertFalse("a file on this device is never stale",
                    StaleConnections.stale(Uri.parse("file:///storage/1A2B-3C4D/Films/Heart.mkv"), CONNECTIONS));
        assertFalse("with no connections read, nothing is stale (a read failure never empties the library)",
                    StaleConnections.stale(Uri.parse("webdavs://webdav.cloud.example/Films/Heart.mkv"),
                                           Collections.emptyList()));
    }

    @Test
    public void staleSourcesLeaveTheScannedListTheRealOneStays()
    {
        List<String> stale = StaleConnections.staleSources(Arrays.asList(
            "sftp://seedbox.example.net/media", "webdavs://webdav.cloud.example/Films", "sftp://10.0.0.9:2222/media",
            "file:///storage/1A2B-3C4D/Films"), CONNECTIONS);
        assertEquals(Arrays.asList("webdavs://webdav.cloud.example/Films", "sftp://10.0.0.9:2222/media"), stale);
    }

    @Test
    public void oneFileRecordedTwiceIsDeletedOnceThroughTheShownConnection()
    {
        Uri shown = Uri.parse("sftp://seedbox.example.net/media/Shows/MobLand/S01E01.mkv");
        Uri twin = Uri.parse("sshj://seedbox.example.net:22/media/Shows/MobLand/S01E01.mkv");
        Uri other = Uri.parse("sftp://seedbox.example.net/media/Shows/MobLand/S01E02.mkv");
        Uri local = Uri.parse("file:///storage/1A2B-3C4D/Shows/MobLand/S01E03.mkv");
        List<Uri> once = StaleConnections.oneCopyEach(Arrays.asList(twin, shown, other, local), CONNECTIONS);
        assertEquals(Arrays.asList(shown, other, local), once);
    }
}
