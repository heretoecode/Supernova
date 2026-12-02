package com.archos.mediacenter.video.leanback;

import android.app.Application;
import java.io.IOException;
import java.net.UnknownHostException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * D22 (0.158.12 report: 32 TMDB UnknownHostException recorded as failures): while offline the metadata queue waits
 * quietly and retries when the network returns; it records no error per title.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D22OfflineTest {
    @Test
    public void noNetworkIsOfflineNotATitleFailure() {
        assertTrue(PreviewEnrichmentQueue.offline(new UnknownHostException("api.themoviedb.org")));
        assertTrue("wrapped too", PreviewEnrichmentQueue.offline(
            new IOException("metadata", new UnknownHostException("api.themoviedb.org"))));
        assertFalse(PreviewEnrichmentQueue.offline(new IOException("Season refresh retained stale cache")));
        assertFalse(PreviewEnrichmentQueue.offline(new java.net.SocketTimeoutException("slow")));
    }

    @Test
    public void backsOffForMinutesNotSeconds() {
        assertTrue(PreviewEnrichmentQueue.OFFLINE_BACKOFF_MS >= 5 * 60 * 1000);
    }
}
