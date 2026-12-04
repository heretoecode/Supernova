package com.archos.mediacenter.video.leanback;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** R4 (owner, 4 Dec 2026): background work waits while the remote is in use; the page on screen never waits. */
public class RemoteIdleTest
{
    @Test
    public void backgroundWorkWaitsUntilTheRemoteHasBeenStillForFiveSeconds()
    {
        assertEquals(5000, RemoteIdle.waitFor(10_000, 10_000));
        assertEquals(2000, RemoteIdle.waitFor(13_000, 10_000));
        assertEquals(0, RemoteIdle.waitFor(15_000, 10_000));
        assertEquals(0, RemoteIdle.waitFor(60_000, 10_000));
    }

    @Test
    public void onlyBackgroundJobsWaitNeverThePageOnScreen()
    {
        assertFalse(RemoteIdle.background(PreviewEnrichmentQueue.FOREGROUND));
        assertFalse(RemoteIdle.background(PreviewEnrichmentQueue.FOCUSED));
        assertFalse(RemoteIdle.background(PreviewEnrichmentQueue.CURRENT_PAGE));
        assertTrue(RemoteIdle.background(PreviewEnrichmentQueue.NEXT));
        assertTrue(RemoteIdle.background(PreviewEnrichmentQueue.BACKGROUND));
    }
}
