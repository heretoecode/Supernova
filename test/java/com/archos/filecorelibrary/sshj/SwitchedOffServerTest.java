package com.archos.filecorelibrary.sshj;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import android.app.Application;
import android.net.Uri;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** R415: a server that is switched off was waited for over two minutes, as long as the system itself goes on trying. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class SwitchedOffServerTest
{
    private final int usual = SshjUtils.connectTimeoutMs;

    @After public void asUsual()
    {
        SshjUtils.connectTimeoutMs = usual;
    }

    @Test public void itIsGivenUp() throws Exception
    {
        assertEquals(15_000, usual);
        SshjUtils.connectTimeoutMs = 500;
        List<Socket> queue = new ArrayList<>();
        try (ServerSocket door = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")))
        {
            // Nobody opens this door, and once its queue is full a call goes unanswered, as from a machine that is off
            fill(door, queue);
            Uri off = Uri.parse("sshj://127.0.0.1:" + door.getLocalPort() + "/films");
            assertThrows(SocketTimeoutException.class,
                         () -> SshjUtils.getInstance(RuntimeEnvironment.getApplication()).getSshClient(off));
        }
        finally
        {
            for (Socket one : queue)
            {
                one.close();
            }
        }
    }

    private static void fill(ServerSocket door, List<Socket> queue)
    {
        try
        {
            while (queue.size() < 50)
            {
                Socket one = new Socket();
                queue.add(one);
                one.connect(new InetSocketAddress("127.0.0.1", door.getLocalPort()), 300);
            }
        }
        catch (IOException full)
        {
            // Full
        }
    }
}
