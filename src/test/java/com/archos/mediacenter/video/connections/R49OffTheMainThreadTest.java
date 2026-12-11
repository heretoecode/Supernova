package com.archos.mediacenter.video.connections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import android.net.Uri;
import android.os.Looper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R49 (11 Dec report): about 1 s freezes on the main thread: discovery starting on the network page, and the folder
 * pattern built each time a folder opened in Files. Discovery starts on its own thread; the pattern is built once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R49OffTheMainThreadTest
{
    @Test
    public void discoveryStartsOffTheMainThread()
    {
        Looper discovery = NetworkDeviceDiscovery.discoveryThread().getLooper();
        assertNotSame("never the main thread", Looper.getMainLooper(), discovery);
        assertSame("one thread, made once", discovery, NetworkDeviceDiscovery.discoveryThread().getLooper());
    }

    @Test
    public void theFolderPatternIsBuiltOnce()
    {
        java.util.regex.Pattern pattern = com.archos.mediacenter.video.leanback.files.R49Patterns.seasonFolder();
        assertSame(pattern, com.archos.mediacenter.video.leanback.files.R49Patterns.seasonFolder());
        assertEquals("Blue Planet", com.archos.mediacenter.video.leanback.files.R49Patterns.showFolder(
            Uri.parse("sftp://seedbox.example.net/media/TV/Blue Planet/Season 01/e01.mkv")));
    }
}
