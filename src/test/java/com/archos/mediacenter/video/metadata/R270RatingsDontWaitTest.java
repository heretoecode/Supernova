package com.archos.mediacenter.video.metadata;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * R270: reading a kept OMDb rating waited for any OMDb request under way, for whatever title, because both held the
 * same lock. Reading never waits for the network now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R270RatingsDontWaitTest
{
    @Test
    public void aKeptRatingIsReadWhileAnotherTitleIsAskedFor() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        new OmdbRatingsCache(app, "movie", 101).load(100, () -> new JSONObject().put("Rated", "PG"));
        CountDownLatch asking = new CountDownLatch(1);
        CountDownLatch answer = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try
        {
            Future<JSONObject> request = workers.submit(() -> new OmdbRatingsCache(app, "movie", 102).load(100, () -> {
                asking.countDown();
                answer.await(60, TimeUnit.SECONDS);
                return new JSONObject().put("Rated", "R");
            }));
            assertTrue(asking.await(60, TimeUnit.SECONDS));
            Future<JSONObject> read = workers.submit(() -> new OmdbRatingsCache(app, "movie", 101).cached());
            assertEquals("PG", read.get(60, TimeUnit.SECONDS).getString("Rated"));
            Future<JSONObject> same = workers.submit(() -> new OmdbRatingsCache(app, "movie", 102).cached());
            assertNull("nothing kept yet for the title being asked for", same.get(60, TimeUnit.SECONDS));
            answer.countDown();
            assertEquals("R", request.get(60, TimeUnit.SECONDS).getString("Rated"));
            assertEquals("R", new OmdbRatingsCache(app, "movie", 102).cached().getString("Rated"));
        }
        finally
        {
            answer.countDown();
            workers.shutdownNow();
        }
    }
}
