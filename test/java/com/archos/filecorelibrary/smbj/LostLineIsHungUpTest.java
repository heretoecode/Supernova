package com.archos.filecorelibrary.smbj;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.hierynomus.smbj.SMBClient;
import com.hierynomus.smbj.SmbConfig;
import com.hierynomus.smbj.auth.AuthenticationContext;
import com.hierynomus.smbj.connection.Connection;
import com.hierynomus.smbj.event.SMBEventBus;
import com.hierynomus.smbj.server.ServerList;
import com.hierynomus.smbj.session.Session;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * heretoecode/Supernova#394: the line to a Windows share went bad for a while. Before a new connection was made, the
 * old one was said goodbye to, and each goodbye waited a minute for its answer: as long as the player waits for a film.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class LostLineIsHungUpTest
{
    private static final Uri FILM = Uri.parse("smbj://127.0.0.1:1/films/Lantern (2001).mkv");
    private static final NetworkCredentialsDatabase.Credential LOGIN =
        new NetworkCredentialsDatabase.Credential("film", "harbour", "smbj://127.0.0.1:1/films/", "", true);

    private SmbjUtils share;

    @Before public void share()
    {
        share = SmbjUtils.getInstance(RuntimeEnvironment.getApplication());
        NetworkCredentialsDatabase.getInstance().addCredential(LOGIN);
    }

    @SuppressWarnings("unchecked")
    private static <T> void keep(String where, T what) throws Exception
    {
        Field kept = SmbjUtils.class.getDeclaredField(where);
        kept.setAccessible(true);
        ((Map<NetworkCredentialsDatabase.Credential, T>)kept.get(null)).put(LOGIN, what);
    }

    private static final class Line extends Connection
    {
        final AtomicInteger hungUp = new AtomicInteger();

        Line()
        {
            super(SmbConfig.createDefaultConfig(), new SMBClient(), new SMBEventBus(), new ServerList());
        }

        @Override public void close(boolean atOnce)
        {
            assertTrue("without asking the server", atOnce);
            hungUp.incrementAndGet();
        }
    }

    private static final class Login extends Session
    {
        final AtomicBoolean saidGoodbye = new AtomicBoolean();

        Login()
        {
            super(null, SmbConfig.createDefaultConfig(), AuthenticationContext.anonymous(), null, null, null, null);
        }

        @Override public void close()
        {
            saidGoodbye.set(true);
        }
    }

    @Test public void nobodyWaitsForAGoodbye() throws Exception
    {
        Line line = new Line();
        Login login = new Login();
        keep("smbjConnections", line);
        keep("smbjSessions", login);
        share.resetConnection(FILM);
        assertEquals(1, line.hungUp.get());
        assertFalse("a goodbye waits for an answer that never comes", login.saidGoodbye.get());
        share.resetConnection(FILM);
        assertEquals("and it is forgotten", 1, line.hungUp.get());
    }

    @Test(timeout = 20_000) public void aServerThatHangsUpIsHungUpOnToo() throws Exception
    {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
             Socket line = new LineSocketFactory().createSocket(server.getInetAddress(), server.getLocalPort()))
        {
            Socket there = server.accept();
            there.getOutputStream().write(new byte[] {7, (byte)200});
            assertEquals(7, line.getInputStream().read());
            assertEquals(200, line.getInputStream().read());
            assertFalse(line.isClosed());
            there.close();
            assertEquals(-1, line.getInputStream().read(new byte[8]));
            assertTrue("or the library takes it for a good one", line.isClosed());
        }
    }

    @Test public void aServerThatSaysNothingIsGivenUpBeforeThePlayerDoes()
    {
        assertTrue(share.getReadTimeout() <= 30_000);
    }
}
