package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;

import android.net.Uri;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P2 (owner, 27 Nov): reconnecting the same server re-links the library, never adds copies. Every spelling of one
 * place (sshj/sftp, smbj/smb, the default port typed or not, a trailing slash) is the same place, and a new
 * connection to it keeps the library's own spelling.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P2ConnectionIdentityTest
{
    @Test
    public void oneServerWrittenFourWaysIsOnePlace()
    {
        String key = ConnectionIdentity.key(Uri.parse("sftp://seedbox.example/media"));
        assertEquals(key, ConnectionIdentity.key(Uri.parse("sshj://seedbox.example/media")));
        assertEquals(key, ConnectionIdentity.key(Uri.parse("sshj://Seedbox.Example:22/media/")));
        assertEquals(key, ConnectionIdentity.key(Uri.parse("sftp://seedbox.example:22/media//")));
        assertEquals(ConnectionIdentity.key(Uri.parse("smb://nas.example/share")),
                     ConnectionIdentity.key(Uri.parse("smbj://nas.example:445/share/")));
        // 0.162.2: FTPS here is the kind that starts as FTP, on FTP's own port.
        assertEquals(ConnectionIdentity.key(Uri.parse("ftps://box.example/media")),
                     ConnectionIdentity.key(Uri.parse("ftps://box.example:21/media")));
    }

    @Test
    public void differentPlacesStayDifferent()
    {
        String key = ConnectionIdentity.key(Uri.parse("sftp://seedbox.example/media"));
        assertNotEquals(key, ConnectionIdentity.key(Uri.parse("sftp://seedbox.example:2222/media")));
        assertNotEquals(key, ConnectionIdentity.key(Uri.parse("sftp://seedbox.example/media/films")));
        assertNotEquals(key, ConnectionIdentity.key(Uri.parse("ftp://seedbox.example/media")));
        assertNotEquals(ConnectionIdentity.key(Uri.parse("ftps://box.example/media")),
                        ConnectionIdentity.key(Uri.parse("ftps://box.example:990/media")));
        assertNotEquals(ConnectionIdentity.key(Uri.parse("webdav://dav.example/files")),
                        ConnectionIdentity.key(Uri.parse("webdavs://dav.example/files")));
    }

    @Test
    public void aReconnectionKeepsTheLibrarysSpelling()
    {
        Uri inLibrary = Uri.parse("sftp://seedbox.example/media");
        Uri typedAgain = Uri.parse("sshj://seedbox.example:22/media");
        assertSame(inLibrary, ConnectionIdentity.preferExisting(
            Arrays.asList(Uri.parse("smbj://nas.example/share"), inLibrary), typedAgain));
        Uri fresh = Uri.parse("sshj://other.example/media");
        assertSame("a new server is added as typed", fresh,
                   ConnectionIdentity.preferExisting(Arrays.asList(inLibrary), fresh));
    }
}
