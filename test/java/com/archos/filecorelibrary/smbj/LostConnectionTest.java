package com.archos.filecorelibrary.smbj;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.hierynomus.smbj.common.SMBRuntimeException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** R420: once a Windows share's line had dropped, nothing of it opened again until the app was started afresh. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class LostConnectionTest
{
    private static final Uri FILM = Uri.parse("smbj://127.0.0.1:1/films/Lantern (2001).mkv");
    private SmbjUtils share;

    @Before public void share()
    {
        share = SmbjUtils.getInstance(RuntimeEnvironment.getApplication());
    }

    /** What the library says of a share whose line dropped while a film was playing from it. */
    private static SMBRuntimeException closed()
    {
        return new SMBRuntimeException("DiskShare has already been closed");
    }

    @Test public void itIsAskedOnceMoreOverANewConnection() throws Exception
    {
        AtomicInteger read = new AtomicInteger();
        assertEquals("film", share.withReadRetry(FILM, () -> answer(read)));
        assertEquals(2, read.get());
        AtomicInteger written = new AtomicInteger();
        assertEquals("nothing had gone out yet", "film", share.withRetry(FILM, () -> answer(written)));
        assertEquals(2, written.get());
    }

    private static String answer(AtomicInteger asked)
    {
        if (asked.incrementAndGet() == 1)
        {
            throw closed();
        }
        return "film";
    }

    @Test public void onlyOnceMore()
    {
        AtomicInteger asked = new AtomicInteger();
        assertThrows(SMBRuntimeException.class, () -> share.withRetry(FILM, () -> {
            asked.incrementAndGet();
            throw closed();
        }));
        assertEquals(2, asked.get());
    }

    @Test public void anythingElseIsNotTakenForIt()
    {
        assertTrue(SmbjUtils.closedBefore(new RuntimeException(closed())));
        assertFalse(SmbjUtils.closedBefore(new SMBRuntimeException("STATUS_ACCESS_DENIED")));
        assertFalse(SmbjUtils.closedBefore(new IllegalStateException("has already been closed")));
    }
}
