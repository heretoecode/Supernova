package com.archos.mediacenter.video.browser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.net.Uri;
import com.archos.mediacenter.video.browser.DeleteFailure.Reason;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.jcraft.jsch.SftpException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ConnectException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** D6 (0.158.8): a failed delete keeps the server's real reason and the warning says it in plain words. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class DeleteFailureMessageTest
{
    /** What the WebDAV library throws when the web server answers with this number. */
    private static Exception status(int code) throws Exception
    {
        return (Exception) Class.forName("com.thegrizzlylabs.sardineandroid.impl.SardineException")
            .getConstructor(String.class, int.class, String.class)
            .newInstance("Unexpected response", code, "Fixture");
    }

    private static String words(DeleteFailure failure, String file, boolean several)
    {
        return failure.words(new PlaceName(RuntimeEnvironment.getApplication()), Uri.parse(file), several);
    }

    private static String words(Exception failure, String file)
    {
        return words(DeleteFailure.of(failure), file, false);
    }

    @Test public void aRefusedWebdavDeleteNamesTheServer() throws Exception
    {
        assertEquals("Put.io didn't allow this file to be deleted.",
                     words(status(403), "webdavs://webdav.put.io/Shows/Example/S01E01.mkv"));
    }

    @Test public void aServerThatDoesNotAllowDeleteSaysSo() throws Exception
    {
        assertEquals("media.example doesn't allow deleting files over this connection.",
                     words(status(405), "webdav://media.example/Films/Long Film Name (2024).mkv"));
        assertEquals("media.example couldn't delete this file (error 500).",
                     words(status(500), "webdav://media.example/Films/Long Film Name (2024).mkv"));
    }

    /** 0.161.1: it was "Couldn't reach …" over SFTP, though the server had answered. */
    @Test public void aServerThatSaysNoWasReached()
    {
        Exception refused = new SftpException(3, "Permission denied");
        assertEquals("server_refused", DeleteFailure.of(refused).name());
        assertEquals("nas.example didn't allow this file to be deleted.",
                     words(refused, "sftp://nas.example/Films/a.mkv"));
    }

    @Test public void aLostConnectionAsksToTryAgain()
    {
        assertEquals("Couldn't reach nas.example to delete this file. Check the connection and try again.",
                     words(new IOException("reset"), "sftp://nas.example/Films/a.mkv"));
    }

    @Test public void anUnknownFailureKeepsTheOldWords()
    {
        assertEquals("Couldn't delete the file.", words(new IllegalStateException("odd"), "smb://other.example/x.mkv"));
    }

    /** M2 (owner, 26 Nov 2026): "no such file" means already gone; a lost connection never does. */
    @Test public void alreadyGoneOnlyWhenTheServerSaysNoSuchFile()
    {
        assertTrue(DeleteFailure.alreadyGone(null));
        assertTrue(DeleteFailure.alreadyGone(new FileNotFoundException("/tv/MobLand/S02E09.mkv")));
        assertTrue(DeleteFailure.alreadyGone(new SftpException(2, "No such file")));
        assertTrue(DeleteFailure.alreadyGone(new IOException("STATUS_OBJECT_NAME_NOT_FOUND")));
        assertFalse(DeleteFailure.alreadyGone(new ConnectException("Connection refused")));
        assertFalse(DeleteFailure.alreadyGone(new SftpException(3, "Permission denied")));
        assertEquals("This file was already gone from seedbox.example, so it's been removed from your library.",
                     words(new DeleteFailure(Reason.GONE), "sftp://seedbox.example/tv/a.mkv", false));
        assertEquals("These files were already gone from seedbox.example, so they've been removed from your library.",
                     words(new DeleteFailure(Reason.GONE), "sftp://seedbox.example/tv/a.mkv", true));
    }

    /**
     * P4 (owner, 27 Nov): Delete on a copy whose connection was removed said "Couldn't delete the file". It takes the
     * copy out of the library and says why.
     */
    @Test public void aConnectionThatWasRemovedIsNamed()
    {
        DeleteFailure removed = new DeleteFailure(Reason.CONNECTION_REMOVED);
        assertTrue(removed.leftTheLibrary());
        assertEquals("The connection to fixture-server was removed, so this copy can't be reached. It's been removed"
                         + " from your library.",
                     words(removed, "sftp://fixture-server/tv/Show/S02E09.mkv", false));
    }
}
