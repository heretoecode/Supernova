package com.archos.filecorelibrary.sshj;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase.Credential;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.common.SSHException;
import net.schmizz.sshj.sftp.Response;
import net.schmizz.sshj.sftp.SFTPException;
import net.schmizz.sshj.transport.TransportException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** R420: the first thing asked after an SFTP line had dropped failed, though the server was there. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class LostConnectionTest
{
    private static final Uri FILM = Uri.parse("sshj://127.0.0.1:1/films/Lantern (2001).mkv");
    private final Credential login = new Credential("lantern", "", "sshj://127.0.0.1:1/", "", false);
    private final Map<Credential, SSHClient> connections =
        ReflectionHelpers.getStaticField(SshjUtils.class, "sshClients");
    private final AtomicInteger asked = new AtomicInteger();

    @Before public void aConnectionFromBefore()
    {
        SshjUtils.getInstance(RuntimeEnvironment.getApplication());
        NetworkCredentialsDatabase.getInstance().addCredential(login);
        connections.put(NetworkCredentialsDatabase.getInstance().getCredential(FILM.toString()), new SSHClient());
    }

    @After public void forget()
    {
        connections.clear();
        Map<String, Credential> logins =
            ReflectionHelpers.getField(NetworkCredentialsDatabase.getInstance(), "mCredentials");
        logins.remove(login.getUriString());
    }

    @Test public void aBrokenOneIsReplacedAndTheReadingDoneOnceMore() throws Exception
    {
        assertEquals("film", SshjUtils.reading(FILM, () -> {
            if (asked.incrementAndGet() == 1)
            {
                throw new TransportException("Broken transport; encountered EOF");
            }
            assertTrue("the broken one is let go first", connections.isEmpty());
            return "film";
        }));
        assertEquals(2, asked.get());
    }

    @Test public void aServerThatHasGoneQuietIsNotWaitedForTwice()
    {
        assertThrows(SSHException.class, () -> SshjUtils.reading(FILM, () -> {
            asked.incrementAndGet();
            throw new SSHException(new TimeoutException("Timeout expired"));
        }));
        assertEquals(1, asked.get());
    }

    @Test public void aNewConnectionThatFailsIsNotTriedAgain()
    {
        connections.clear();
        assertThrows(TransportException.class, () -> SshjUtils.reading(FILM, () -> {
            asked.incrementAndGet();
            throw new TransportException("Connection reset");
        }));
        assertEquals(1, asked.get());
    }

    @Test public void theServersOwnNoIsAnAnswer()
    {
        assertFalse(SshjUtils.broken(new SFTPException(Response.StatusCode.NO_SUCH_FILE, "gone")));
        assertFalse(SshjUtils.broken(new SSHException(new SocketTimeoutException())));
        assertTrue(SshjUtils.broken(new ArrayIndexOutOfBoundsException("a half-read packet")));
    }
}
