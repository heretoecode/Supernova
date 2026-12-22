package com.archos.mediacenter.video.audit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import com.archos.filecorelibrary.localstorage.LocalStorageFileEditor;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;
import com.archos.mediacenter.video.utils.HasherAccess;
import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** 0.160.1 audit, area 2: network shares. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 34)
public class A2NetworkTest
{
    /** A film on a web address whose server takes the call but never answers still starts, within a few seconds. */
    @Test(timeout = 60000)
    public void aSilentWebServerDoesNotHoldThePlayerUp() throws Exception
    {
        try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress()))
        {
            AtomicInteger ready = new AtomicInteger();
            SubtitleManager.Listener listener = (SubtitleManager.Listener)java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {SubtitleManager.Listener.class}, (proxy, method, args) -> {
                    if (method.getName().equals("onSuccess"))
                        ready.incrementAndGet();
                    return null;
                });
            Uri film = Uri.parse("http://127.0.0.1:" + silent.getLocalPort() + "/films/Quiet Harbour.mkv");
            new SubtitleManager(RuntimeEnvironment.getApplication(), listener)
                .preFetchHTTPSubtitlesAndPrepareUpnpSubs(film, film);
            long end = System.currentTimeMillis() + 12000;
            while (ready.get() == 0 && System.currentTimeMillis() < end)
            {
                Thread.sleep(50);
                Shadows.shadowOf(Looper.getMainLooper()).idle();
            }
            assertEquals(1, ready.get());
        }
    }

    /** A share that drops while the subtitle search reads the film leaves no connection open. */
    @Test
    public void aShareDroppingMidReadLeavesNothingOpen()
    {
        AtomicInteger open = new AtomicInteger();
        AtomicInteger opened = new AtomicInteger();
        LocalStorageFileEditor dropping = new LocalStorageFileEditor(Uri.parse("/films/Quiet Harbour.mkv"), null)
        {
            @Override
            public InputStream getInputStream()
            {
                return counted(200000);
            }

            @Override
            public InputStream getInputStream(long from)
            {
                return counted(10);
            }

            private InputStream counted(int bytes)
            {
                open.incrementAndGet();
                opened.incrementAndGet();
                return new FilterInputStream(new ByteArrayInputStream(new byte[bytes]))
                {
                    private boolean closed;

                    @Override
                    public void close() throws IOException
                    {
                        if (!closed)
                            open.decrementAndGet();
                        closed = true;
                        super.close();
                    }
                };
            }
        };
        assertThrows(IOException.class, () -> HasherAccess.hash(dropping, 400000));
        assertTrue(opened.get() > 0);
        assertEquals(0, open.get());
    }
}
