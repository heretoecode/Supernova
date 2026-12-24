package com.archos.filecorelibrary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.After;
import org.junit.Test;

public class TransportOperationTraceTest
{
    @After public void reset()
    {
        TransportOperationTrace.install(null);
    }

    @Test public void preOpenStatusRetryAndActualMinuteDeltasShareOneIdentity() throws Exception
    {
        List<TransportOperationTrace.Event> events = new ArrayList<>();
        TransportOperationTrace.install(events::add);
        AtomicLong clock = new AtomicLong();
        InputStream input;
        try (var operation = new TransportOperationTrace(TransportReadObserver.Protocol.WEBDAVS, clock::get))
        {
            TransportOperationTrace.retry();
            TransportOperationTrace.response(206);
            clock.set(123_000_000);
            input = operation.observe(new ByteArrayInputStream(new byte[] {1, 2, 3}));
        }
        assertEquals(1, input.read());
        clock.addAndGet(60_000_000_000L);
        assertEquals(2, input.read());
        clock.addAndGet(60_000_000_000L);
        assertEquals(3, input.read());
        assertEquals(-1, input.read());
        assertEquals(-1, input.read());
        input.close();
        input.close();
        var windows = events.stream().filter(e -> e.boundary() == TransportOperationTrace.Boundary.WINDOW).toList();
        assertEquals(2, windows.size());
        assertEquals(2, windows.get(0).windowBytes());
        assertEquals(1, windows.get(1).windowBytes());
        assertEquals(123_000_000, windows.get(0).openNanos());
        assertEquals(206, windows.get(0).httpStatus());
        assertEquals(1, windows.get(0).explicitRetries());
        assertTrue(events.stream().allMatch(e -> e.id() == events.get(0).id()));
        assertEquals(1, events.stream().filter(e -> e.boundary() == TransportOperationTrace.Boundary.EOF).count());
        assertEquals(1, events.stream().filter(e -> e.boundary() == TransportOperationTrace.Boundary.CLOSED).count());
    }

    @Test public void failedOpenAndReadTimeoutAreTerminalAndObserverFailuresDoNotChangeIo() throws Exception
    {
        List<TransportOperationTrace.Event> events = new ArrayList<>();
        TransportOperationTrace.install(events::add);
        try (var operation = TransportOperationTrace.begin(TransportReadObserver.Protocol.SFTP))
        {
            operation.failed(new SocketTimeoutException("secret must never cross numeric observer"));
        }
        assertEquals(2, events.size());
        assertEquals(-1, events.get(1).openNanos());
        assertEquals(TransportOperationTrace.Boundary.TIMEOUT, events.get(1).boundary());
        InputStream failed = new InputStream()
        {
            @Override public int read() throws SocketTimeoutException
            {
                throw new SocketTimeoutException();
            }
        };
        InputStream observed;
        try (var operation = TransportOperationTrace.begin(TransportReadObserver.Protocol.SMBJ))
        {
            observed = operation.observe(failed);
        }
        assertThrows(SocketTimeoutException.class, observed::read);
        observed.close();
        assertEquals(1, events.get(events.size() - 1).calls());
        assertEquals(TransportOperationTrace.Boundary.TIMEOUT, events.get(events.size() - 1).boundary());
        TransportOperationTrace.install(e -> { throw new IllegalStateException(); });
        try (var operation = TransportOperationTrace.begin(TransportReadObserver.Protocol.FTP);
             InputStream safe = operation.observe(new ByteArrayInputStream(new byte[] {42})))
        {
            assertEquals(42, safe.read());
        }
    }

    @Test public void concurrentNestedOperationsHaveIndependentSinksAndRestoreTheParentScope() throws Exception
    {
        List<TransportOperationTrace.Event> first = new ArrayList<>(), second = new ArrayList<>();
        TransportOperationTrace.install(first::add);
        try (var parent = TransportOperationTrace.begin(TransportReadObserver.Protocol.FTPS))
        {
            TransportOperationTrace.install(second::add);
            Thread worker = new Thread(() -> {
                try (var child = TransportOperationTrace.begin(TransportReadObserver.Protocol.SSHJ))
                {
                    TransportOperationTrace.retry();
                    child.failed(null);
                }
            });
            worker.start();
            worker.join(60_000);
            assertFalse(worker.isAlive());
            TransportOperationTrace.retry();
            try (InputStream input = parent.observe(new ByteArrayInputStream(new byte[0])))
            {
                assertEquals(-1, input.read());
            }
        }
        assertTrue(first.stream().allMatch(e -> e.protocol() == TransportReadObserver.Protocol.FTPS));
        assertTrue(second.stream().allMatch(e -> e.protocol() == TransportReadObserver.Protocol.SSHJ));
        assertEquals(1, first.get(first.size() - 1).explicitRetries());
        assertEquals(1, second.get(second.size() - 1).explicitRetries());
    }
}
