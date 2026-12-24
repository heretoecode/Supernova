package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.ExtStorageManager;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** One name for a place, on every page and in every notice (R33; RULES §22). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class PlaceNameTest
{
    private final Application app = RuntimeEnvironment.getApplication();

    private void says(String file, String alone, String within, String opening)
    {
        PlaceName places = new PlaceName(app);
        Uri address = file == null ? null : Uri.parse(file);
        assertEquals(alone, places.of(address));
        assertEquals(within, places.within(address));
        assertEquals(opening, places.opening(address));
    }

    @Test public void aServerHasTheNameItWasGiven()
    {
        String film = "sshj://media.example:2222/files/Films/Anchor.mkv";
        says(film, "media.example", "media.example", "media.example");
        FilesPageData.rename(app, Uri.parse("sshj://media.example:2222/files/"), "attic box");
        says(film, "attic box", "attic box", "attic box");
        says("sftp://media.example:2222/files/Anchor.mkv", "attic box", "attic box", "attic box");
        says("sshj://other.example/Anchor.mkv", "other.example", "other.example", "other.example");
    }

    @Test public void putIoIsPutIo()
    {
        says("webdavs://webdav.put.io/Films/Anchor.mkv", "Put.io", "Put.io", "Put.io");
        says("https://api.put.io/v2/files/1/download", "Put.io", "Put.io", "Put.io");
        says("webdavs://notput.io/Films/Anchor.mkv", "notput.io", "notput.io", "notput.io");
    }

    @Test public void aMediaServersAddressIsNothingToRead()
    {
        says("upnp://4711/1/Anchor.mkv", "UPnP server", "the media server", "The media server");
        says(null, "Unknown", "the server", "The server");
    }

    @Test public void thisDeviceIsWrittenSmallInsideASentence()
    {
        says("file:///storage/emulated/0/Movies/Anchor.mkv", "This device", "this device", "This device");
        says("/storage/emulated/0/Movies/Anchor.mkv", "This device", "this device", "This device");
        says("content://media/external/video/media/7", "This device", "this device", "This device");
    }

    @Test public void aDriveHasItsOwnName()
    {
        ExtStorageManager storage = mock(ExtStorageManager.class);
        when(storage.getExtUsbStorages()).thenReturn(List.of("/storage/1234-ABCD", "/storage/5678-EF01"));
        when(storage.getVolumeLabel(anyString())).thenAnswer(
            asked -> asked.getArgument(0).equals("/storage/1234-ABCD") ? "Holiday films" : "");
        try (MockedStatic<ExtStorageManager> all = mockStatic(ExtStorageManager.class))
        {
            all.when(ExtStorageManager::getExtStorageManager).thenReturn(storage);
            says("file:///storage/1234-ABCD/Anchor.mkv", "Holiday films", "Holiday films", "Holiday films");
            says("/storage/1234-ABCD/Anchor.mkv", "Holiday films", "Holiday films", "Holiday films");
            says("file:///storage/5678-EF01/Anchor.mkv", "USB drive", "the USB drive", "The USB drive");
            says("file:///storage/9999-0000/Anchor.mkv", "USB drive", "the USB drive", "The USB drive");
        }
    }

    @Test public void whatIsOnADriveCanBePulledOut()
    {
        assertEquals("/storage/1234-ABCD", PlaceName.drive(Uri.parse("file:///storage/1234-ABCD/Films/Anchor.mkv")));
        assertTrue(PlaceName.onDrive(Uri.parse("/storage/1234-ABCD/Films/Anchor.mkv")));
        for (String other : new String[] {"file:///storage/emulated/0/Movies/Anchor.mkv", "/storage/self/primary/a.mkv",
                                          "sftp://nas/storage/1234-ABCD/a.mkv", "content://media/external/video/7",
                                          "file:///data/a.mkv"})
        {
            assertNull(other, PlaceName.drive(Uri.parse(other)));
        }
        assertFalse(PlaceName.onDrive(null));
    }
}
