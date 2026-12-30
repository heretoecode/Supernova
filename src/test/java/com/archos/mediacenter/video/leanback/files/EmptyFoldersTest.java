package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.filecorelibrary.sshj.SshjUtils;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Which folders may go once they are empty: never one the library was given, nor one that such a folder lies in. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class EmptyFoldersTest
{
    private static EmptyFolders library(String... places)
    {
        return new EmptyFolders(List.of(places).stream().map(Uri::parse).toList());
    }

    private static Uri at(String address)
    {
        return Uri.parse(address);
    }

    @Test public void onlyInsideTheLibrary()
    {
        EmptyFolders library = library("sftp://nas/Films/", "/storage/emulated/0/Movies");
        assertTrue(library.mayGo(at("sftp://nas/Films/Anchor/")));
        assertTrue("the same server, spelt another way", library.mayGo(at("sshj://NAS:22/Films/Anchor/")));
        assertTrue(library.mayGo(at("file:///storage/emulated/0/Movies/Anchor")));
        assertFalse("the library's own", library.mayGo(at("sftp://nas/Films/")));
        assertFalse(library.mayGo(at("file:///storage/emulated/0/Movies/")));
        assertFalse("around it", library.mayGo(at("sftp://nas/")));
        assertFalse(library.mayGo(at("file:///storage/emulated/0")));
        assertFalse("beside it", library.mayGo(at("sftp://nas/Films 2/Anchor/")));
        assertFalse("another server", library.mayGo(at("sftp://attic/Films/Anchor/")));
    }

    /** "TV" and "TV/Kids" both chosen: the inner one stays though it lies inside the library. */
    @Test public void aChosenFolderInsideAnotherStays()
    {
        EmptyFolders library = library("smb://nas/tv", "smb://nas/tv/Kids/Cartoons");
        assertFalse(library.mayGo(at("smb://nas/tv/Kids/Cartoons/")));
        assertFalse("whatever its letters", library.mayGo(at("smb://nas/tv/kids/cartoons/")));
        assertFalse("the folder that holds it", library.mayGo(at("smb://nas/tv/Kids/")));
        assertTrue(library.mayGo(at("smb://nas/tv/Kids/Cartoons/Season 1/")));
    }

    /** The switch is only offered where it can do something. */
    @Test public void someConnectionsCannotTakeAFolderAway()
    {
        SshjUtils.getInstance(RuntimeEnvironment.getApplication());
        com.archos.environment.ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        // The older SMB method, for one who switched the newer one off (#313: it is on until then).
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit()
            .putBoolean("pref_smbj", false).commit();
        EmptyFolders library = library("sshj://nas/tv", "sftp://attic/tv", "smbj://nas/tv", "smb://nas/tv",
                                       "ftp://nas/tv", "webdav://nas/tv", "/storage/emulated/0/Movies");
        for (String can : new String[] {"sshj://nas", "sftp://attic", "smbj://nas"})
        {
            assertTrue(can, library.mayGoWith(at(can + "/tv/Greenwood/Greenwood S01E01.mkv")));
            assertFalse("lies in the library's own folder", library.mayGoWith(at(can + "/tv/Greenwood S01E01.mkv")));
        }
        assertTrue(library.mayGoWith(at("file:///storage/emulated/0/Movies/Anchor/Anchor.mkv")));
        for (String cannot : new String[] {"smb://nas", "ftp://nas", "webdav://nas"})
        {
            assertFalse(cannot, library.mayGoWith(at(cannot + "/tv/Greenwood/Greenwood S01E01.mkv")));
        }
        assertFalse("not in the library", library.mayGoWith(at("sshj://nas/other/Greenwood/Greenwood S01E01.mkv")));
    }
}
