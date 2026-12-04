package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.archos.filecorelibrary.TransportOperationTrace;
import com.archos.filecorelibrary.TransportReadObserver;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * P54c (owner's diagnostics, 3 Dec 2026): SFTP opens failed at once with 0 bytes and the message "null", so the
 * report could not say why. A failed open now records each cause's class and, only when it names no server, path or
 * account, its message.
 */
public class P54OpenFailureTest
{
    @Test
    public void aFailedOpenSaysWhatWentWrong()
    {
        List<TransportOperationTrace.Event> events = new ArrayList<>();
        TransportOperationTrace.installFactory(protocol -> events::add);
        try (TransportOperationTrace operation = TransportOperationTrace.begin(TransportReadObserver.Protocol.SFTP))
        {
            operation.failed(new IOException("session is down", new IllegalStateException()));
        }
        finally
        {
            TransportOperationTrace.installFactory(null);
        }
        TransportOperationTrace.Event last = events.get(events.size() - 1);
        assertEquals(TransportOperationTrace.Boundary.FAILED, last.boundary());
        assertEquals("IOException(session is down) < IllegalStateException(no message)", last.failure());
    }

    @Test
    public void addressesNamesAndPathsAreWithheld()
    {
        String told = TransportOperationTrace.describe(
            new IOException("Auth fail for someone@example.invalid:22/films"));
        assertEquals("IOException(message withheld)", told);
        assertFalse(told.contains("example"));
        assertTrue(TransportOperationTrace.describe(new RuntimeException("No such file"))
                       .contains("No such file"));
        assertNull(TransportOperationTrace.describe(null));
    }
}
