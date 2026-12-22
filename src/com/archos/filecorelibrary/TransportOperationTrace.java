package com.archos.filecorelibrary;

import android.net.Uri;
import android.system.ErrnoException;
import android.system.OsConstants;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Function;

/**
 * Optional numeric operation evidence, started before connect. No address is accepted; a failure is kept only as
 * class names and redacted messages.
 */
public final class TransportOperationTrace implements AutoCloseable
{
    public enum Boundary { REQUESTED, OPENED, RESPONSE, RETRY, FIRST_BYTES, WINDOW, EOF, CLOSED, FAILED, TIMEOUT, STOPPED }
    public record Event(long id, TransportReadObserver.Protocol protocol, Boundary boundary, long elapsedNanos,
                        long openNanos, long bytes, long calls, long readNanos, int httpStatus, int explicitRetries,
                        long windowNanos, long windowBytes, String failure, String place)
    {
        public Event(long id, TransportReadObserver.Protocol protocol, Boundary boundary, long elapsedNanos,
                     long openNanos, long bytes, long calls, long readNanos, int httpStatus, int explicitRetries,
                     long windowNanos, long windowBytes)
        {
            this(id, protocol, boundary, elapsedNanos, openNanos, bytes, calls, readNanos, httpStatus,
                 explicitRetries, windowNanos, windowBytes, null, "");
        }
    }
    private static final AtomicLong IDS = new AtomicLong();
    private static final ThreadLocal<TransportOperationTrace> CURRENT = new ThreadLocal<>();
    private static volatile Function<TransportReadObserver.Protocol, Consumer<Event>> installed;
    private static volatile Function<Uri, String> places;
    private static volatile Function<Uri, Consumer<Event>> drives;
    private final Consumer<Event> sink;
    private final TransportReadObserver.Protocol protocol;
    private final String place;
    private final LongSupplier clock;
    private final TransportOperationTrace previous;
    private final long id = IDS.incrementAndGet();
    private final long started;
    private long opened = -1, bytes, calls, readNanos, windowAt, windowBytes;
    private int status = -1, retries;
    private String failure;
    private boolean handed, terminal, first, eof;

    /** Observer changes affect future operations. A null observer avoids all stream wrapping. */
    public static void install(Consumer<Event> observer)
    {
        installed = observer == null ? null : protocol -> observer;
    }

    public static void installFactory(Function<TransportReadObserver.Protocol, Consumer<Event>> observer)
    {
        installed = observer;
    }

    /** 0.160.4: what a server is called in the report: a number of the app's choosing, never its address. */
    public static void installPlaces(Function<Uri, String> namer)
    {
        places = namer;
    }

    /** 0.160.4: who hears about reads from drives plugged into the box; it answers null for any other file. */
    public static void installDrives(Function<Uri, Consumer<Event>> observer)
    {
        drives = observer;
    }

    public static TransportOperationTrace begin(TransportReadObserver.Protocol protocol)
    {
        return new TransportOperationTrace(protocol, System::nanoTime);
    }

    public static TransportOperationTrace begin(TransportReadObserver.Protocol protocol, Uri uri)
    {
        String place = answer(places, uri);
        return new TransportOperationTrace(protocol, System::nanoTime, answer(installed, protocol),
                                           place == null ? "" : place);
    }

    /** A read of a file on the box itself; heard only when the file is on a drive plugged into it. */
    public static TransportOperationTrace drive(Uri uri)
    {
        return new TransportOperationTrace(TransportReadObserver.Protocol.LOCAL, System::nanoTime, answer(drives, uri),
                                           "");
    }

    TransportOperationTrace(TransportReadObserver.Protocol protocol, LongSupplier clock)
    {
        this(protocol, clock, answer(installed, protocol), "");
    }

    /** Diagnostics cannot prevent an open. */
    private static <A, B> B answer(Function<A, B> asked, A about)
    {
        try
        {
            return asked == null ? null : asked.apply(about);
        }
        catch (RuntimeException unavailable)
        {
            return null;
        }
    }

    private TransportOperationTrace(TransportReadObserver.Protocol protocol, LongSupplier clock, Consumer<Event> sink,
                                    String place)
    {
        this.protocol = protocol;
        this.clock = clock;
        this.sink = sink;
        this.place = place;
        started = clock.getAsLong();
        previous = CURRENT.get();
        CURRENT.set(this);
        emit(Boundary.REQUESTED);
    }

    /** Exact HTTP response code, including unsuccessful responses; explicit retries exclude library internals. */
    public static boolean inOperation()
    {
        return CURRENT.get() != null;
    }

    public static void response(int status)
    {
        TransportOperationTrace operation = CURRENT.get();
        if (operation != null)
        {
            operation.status = status;
            operation.emit(Boundary.RESPONSE);
        }
    }

    public static void retry()
    {
        TransportOperationTrace operation = CURRENT.get();
        if (operation != null)
        {
            operation.retries++;
            operation.emit(Boundary.RETRY);
        }
    }

    public void failed(Throwable failure)
    {
        if (terminal)
            return;
        terminal = true;
        this.failure = describe(failure);
        emit(failure instanceof SocketTimeoutException ? Boundary.TIMEOUT :
             failure instanceof InterruptedIOException ? Boundary.STOPPED : Boundary.FAILED);
    }

    /** The file isn't there: an answer, not a fault. */
    public void missing()
    {
        terminal = true;
    }

    public InputStream observe(InputStream input)
    {
        if (input == null)
        {
            failed(null);
            return null;
        }
        handed = true;
        opened = Math.max(0, clock.getAsLong() - started);
        windowAt = clock.getAsLong();
        emit(Boundary.OPENED);
        if (sink == null)
            return input;
        return new FilterInputStream(input)
        {
            private void result(long before, int count)
            {
                calls++;
                readNanos += Math.max(0, clock.getAsLong() - before);
                if (count > 0)
                {
                    bytes += count;
                    if (!first)
                    {
                        first = true;
                        emit(Boundary.FIRST_BYTES);
                    }
                }
                long now = clock.getAsLong();
                if (now - windowAt >= 60_000_000_000L)
                {
                    emit(Boundary.WINDOW);
                    windowAt = now;
                    windowBytes = bytes;
                }
                if (count < 0 && !eof)
                {
                    eof = true;
                    emit(Boundary.EOF);
                }
            }

            @Override public int read() throws IOException
            {
                long before = clock.getAsLong();
                try
                {
                    int value = in.read();
                    result(before, value < 0 ? -1 : 1);
                    return value;
                }
                catch (IOException failure)
                {
                    calls++;
                    readNanos += Math.max(0, clock.getAsLong() - before);
                    failed(failure);
                    throw failure;
                }
            }

            @Override public int read(byte[] buffer, int offset, int length) throws IOException
            {
                long before = clock.getAsLong();
                try
                {
                    int count = in.read(buffer, offset, length);
                    result(before, count);
                    return count;
                }
                catch (IOException failure)
                {
                    calls++;
                    readNanos += Math.max(0, clock.getAsLong() - before);
                    failed(failure);
                    throw failure;
                }
            }

            @Override public void reset() throws IOException
            {
                in.reset();
                eof = false;
            }

            @Override public void close() throws IOException
            {
                try
                {
                    in.close();
                    if (!terminal)
                    {
                        terminal = true;
                        emit(Boundary.CLOSED);
                    }
                }
                catch (IOException failure)
                {
                    failed(failure);
                    throw failure;
                }
            }
        };
    }

    private void emit(Boundary boundary)
    {
        if (sink == null)
            return;
        long now = clock.getAsLong();
        try
        {
            sink.accept(new Event(id, protocol, boundary, Math.max(0, now - started), opened, bytes, calls,
                                  readNanos, status, retries, opened < 0 ? -1 : Math.max(0, now - windowAt),
                                  bytes - windowBytes, failure, place));
        }
        catch (RuntimeException unavailable)
        {
            // Optional diagnostics must never change transport results.
        }
    }

    /**
     * 0.158.17 (P54c): what went wrong, without addresses or names. Each cause's class, and its message only when it
     * is short and holds nothing that could name a server, a path or an account (no "@", "/", "\\", ":" or digits).
     * Null when nothing was thrown (e.g. an open that returned no stream).
     */
    public static String describe(Throwable failure)
    {
        if (failure == null)
            return null;
        StringBuilder text = new StringBuilder();
        int depth = 0;
        for (Throwable at = failure; at != null && depth < 4; at = at.getCause() == at ? null : at.getCause())
        {
            if (depth > 0)
                text.append(" < ");
            text.append(at.getClass().getSimpleName());
            String message = at.getMessage();
            if (at instanceof ErrnoException)
                text.append("(").append(OsConstants.errnoName(((ErrnoException) at).errno)).append(")");
            else if (message == null)
                text.append("(no message)");
            else if (safe(message))
                text.append("(").append(message.trim()).append(")");
            else
                text.append("(message withheld)");
            depth++;
        }
        return text.toString();
    }

    private static boolean safe(String message)
    {
        if (message.length() > 80)
            return false;
        for (int i = 0; i < message.length(); i++)
        {
            char c = message.charAt(i);
            if (Character.isDigit(c) || c == '@' || c == '/' || c == '\\' || c == ':' || c == '=')
                return false;
        }
        return true;
    }

    @Override public void close()
    {
        if (CURRENT.get() == this)
            CURRENT.set(previous);
        if (!handed && !terminal)
            failed(null);
    }
}
