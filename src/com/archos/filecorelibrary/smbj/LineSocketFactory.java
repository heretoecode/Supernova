package com.archos.filecorelibrary.smbj;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.net.SocketFactory;

/**
 * Sockets that close themselves once the other end is gone. SMBJ's one listening thread says goodbye to a server it
 * has just lost, and waits for the answer that only it could hear; until then the connection passed for a good one,
 * and everything asked of it waited the whole time too (heretoecode/Supernova#394). On a closed socket the goodbye
 * fails at once, and the next question goes out over a new connection.
 */
final class LineSocketFactory extends SocketFactory
{
    /** As SMBJ's own. */
    private static final int CONNECT_MS = 5000;

    @Override public Socket createSocket()
    {
        return new Line();
    }

    @Override public Socket createSocket(String host, int port) throws IOException
    {
        return connected(new InetSocketAddress(host, port), null);
    }

    @Override public Socket createSocket(String host, int port, InetAddress from, int fromPort) throws IOException
    {
        return connected(new InetSocketAddress(host, port), new InetSocketAddress(from, fromPort));
    }

    @Override public Socket createSocket(InetAddress host, int port) throws IOException
    {
        return connected(new InetSocketAddress(host, port), null);
    }

    @Override public Socket createSocket(InetAddress host, int port, InetAddress from, int fromPort) throws IOException
    {
        return connected(new InetSocketAddress(host, port), new InetSocketAddress(from, fromPort));
    }

    private static Socket connected(InetSocketAddress to, InetSocketAddress from) throws IOException
    {
        Socket line = new Line();
        try
        {
            if (from != null)
                line.bind(from);
            line.connect(to, CONNECT_MS);
            return line;
        }
        catch (IOException | RuntimeException failure)
        {
            line.close();
            throw failure;
        }
    }

    private static final class Line extends Socket
    {
        private InputStream heard;

        @Override public synchronized InputStream getInputStream() throws IOException
        {
            if (heard == null)
                heard = new Heard(super.getInputStream(), this);
            return heard;
        }
    }

    private static final class Heard extends FilterInputStream
    {
        private final Socket line;

        Heard(InputStream in, Socket line)
        {
            super(in);
            this.line = line;
        }

        @Override public int read() throws IOException
        {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 255;
        }

        @Override public int read(byte[] into, int from, int length) throws IOException
        {
            int read;
            try
            {
                read = super.read(into, from, length);
            }
            catch (java.net.SocketTimeoutException quiet)
            {
                throw quiet;
            }
            catch (IOException lost)
            {
                line.close();
                throw lost;
            }
            if (read < 0)
                line.close();
            return read;
        }
    }
}
