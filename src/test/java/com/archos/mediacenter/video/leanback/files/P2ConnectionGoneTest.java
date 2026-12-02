package com.archos.mediacenter.video.leanback.files;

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
 * P2 second half / P4 (owner, 27 Nov): copies whose connection is gone are flagged in Missing files; copies under a
 * connection the library still has, however it's spelt, never are; nothing is flagged when the connections can't be
 * read.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P2ConnectionGoneTest
{
    private final List<Uri> library = Arrays.asList(Uri.parse("sftp://seedbox.example/media"),
                                                    Uri.parse("smb://nas.example/share"),
                                                    Uri.parse("file:///storage/emulated/0/Movies"));

    @Test
    public void aCopyFromARemovedConnectionIsFlagged()
    {
        assertTrue(ConnectionGone.gone(
            Uri.parse("sftp://old-seedbox.example/media/The Death of Robin Hood (2025)/Robin Hood.mkv"), library));
        assertTrue("a folder the library no longer holds",
                   ConnectionGone.gone(Uri.parse("sftp://seedbox.example/old/MobLand/S02E09.mkv"), library));
    }

    @Test
    public void copiesUnderAKeptConnectionAreNever()
    {
        assertFalse(ConnectionGone.gone(Uri.parse("sshj://seedbox.example:22/media/MobLand/S02E10.mkv"), library));
        assertFalse(ConnectionGone.gone(Uri.parse("smbj://nas.example/share/Films/A Film.mkv"), library));
        assertTrue("a look-alike folder name is not inside the place",
                   ConnectionGone.gone(Uri.parse("sftp://seedbox.example/media2/x.mkv"), library));
    }

    @Test
    public void localFilesAndUnreadableConnectionsAreNeverFlagged()
    {
        assertFalse(ConnectionGone.gone(Uri.parse("file:///storage/USB/Films/x.mkv"), library));
        assertFalse(ConnectionGone.gone(Uri.parse("sftp://old.example/media/x.mkv"), Collections.emptyList()));
        assertFalse(ConnectionGone.gone(null, library));
    }
}
