package com.archos.filecorelibrary.ftp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import android.app.Application;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** R415: a server that goes quiet in the middle of a film was waited for without end. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class QuietFtpServerTest
{
    private final Duration usual = Session.dataTimeout;

    @After public void asUsual()
    {
        Session.dataTimeout = usual;
    }

    @Test public void itIsGivenUp() throws Exception
    {
        assertEquals(30, usual.getSeconds());
        Session.dataTimeout = Duration.ofMillis(500);
        InetAddress here = InetAddress.getByName("127.0.0.1");
        try (ServerSocket door = new ServerSocket(0, 5, here); ServerSocket data = new ServerSocket(0, 5, here))
        {
            Thread server = new Thread(() -> talk(door, data), "quiet-ftp");
            server.setDaemon(true);
            server.start();
            FTPClient client = Session.getInstance().getNewFTPClient(
                Uri.parse("ftp://127.0.0.1:" + door.getLocalPort() + "/film.mkv"), FTP.BINARY_FILE_TYPE);
            try (InputStream film = client.retrieveFileStream("/film.mkv"))
            {
                assertEquals('f', film.read());
                assertThrows(SocketTimeoutException.class, film::read);
            }
        }
    }

    /** R422: only a server that is still there can say that it hasn't got a file. */
    @Test public void aLineThatDropsIsNotAMissingFile() throws Exception
    {
        InetAddress here = InetAddress.getByName("127.0.0.1");
        try (ServerSocket door = new ServerSocket(0, 5, here))
        {
            Thread server = new Thread(() -> hangUp(door), "dropping-ftp");
            server.setDaemon(true);
            server.start();
            Uri film = Uri.parse("ftp://127.0.0.1:" + door.getLocalPort() + "/film.mkv");
            assertThrows(IOException.class, () -> FTPFile2.fromUri(film));
        }
    }

    /** Signs anybody in, and hangs up when asked about a file. */
    private static void hangUp(ServerSocket door)
    {
        try (Socket line = door.accept())
        {
            BufferedReader words = new BufferedReader(new InputStreamReader(line.getInputStream()));
            say(line, "220 Ready");
            String said;
            while ((said = words.readLine()) != null && !said.startsWith("SIZE") && !said.startsWith("MLST"))
            {
                say(line, said.startsWith("PASS") ? "230 In" : said.startsWith("USER") ? "331 Go on" : "200 Yes");
            }
        }
        catch (IOException gone)
        {
            // The client left
        }
    }

    /** Signs anybody in, sends one letter of the film, and says no more for ten seconds. */
    private static void talk(ServerSocket door, ServerSocket data)
    {
        try (Socket line = door.accept())
        {
            BufferedReader words = new BufferedReader(new InputStreamReader(line.getInputStream()));
            say(line, "220 Ready");
            String said;
            while ((said = words.readLine()) != null)
            {
                if (said.startsWith("RETR"))
                {
                    say(line, "150 Coming");
                    try (Socket film = data.accept())
                    {
                        film.getOutputStream().write('f');
                        film.getOutputStream().flush();
                        Thread.sleep(10_000);
                    }
                }
                else if (said.startsWith("PASV"))
                {
                    int port = data.getLocalPort();
                    say(line, "227 Here (127,0,0,1," + port / 256 + "," + port % 256 + ")");
                }
                else
                {
                    say(line, said.startsWith("USER") ? "331 Password" : said.startsWith("PASS") ? "230 In" : "200 Fine");
                }
            }
        }
        catch (IOException | InterruptedException over)
        {
            // The test is over
        }
    }

    private static void say(Socket line, String words) throws IOException
    {
        OutputStream out = line.getOutputStream();
        out.write((words + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}
