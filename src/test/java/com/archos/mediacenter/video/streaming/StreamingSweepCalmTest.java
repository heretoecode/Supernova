package com.archos.mediacenter.video.streaming;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * R4 (owner, 4 Dec 2026): the 4 Dec reports showed the streaming sweep writing three settings a title for hundreds of
 * titles. Starting from that state (a 300-title sweep), these check that settings are never written, the answers
 * are kept for days, they are written in batches, and the answers 0.158.18 left in settings are moved out of them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class StreamingSweepCalmTest
{
    private Context app;
    private SharedPreferences prefs;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        prefs = StreamingRepository.prefs(app);
        prefs.edit().clear().putBoolean(StreamingRepository.ENABLED, true)
            .putString(StreamingRepository.COUNTRY, "GB").commit();
        StreamingAnswers.clear(app);
    }

    @Test
    public void aThreeHundredTitleSweepMakesNoSettingsWrites() throws Exception
    {
        AtomicInteger writes = new AtomicInteger();
        SharedPreferences.OnSharedPreferenceChangeListener counter = (p, key) -> writes.incrementAndGet();
        prefs.registerOnSharedPreferenceChangeListener(counter);
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
            .addInterceptor(chain -> {
                String path = chain.request().url().encodedPath();
                int code = path.contains("/movie/2") ? 404 : 200;
                String body = code == 404 ? "{\"success\":false}"
                    : "{\"results\":{\"GB\":{\"flatrate\":[{\"provider_id\":8,\"provider_name\":\"Provider\"}]}}}";
                return new okhttp3.Response.Builder().request(chain.request()).protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(code).message("fixture")
                    .body(okhttp3.ResponseBody.create(okhttp3.MediaType.parse("application/json"), body)).build();
            }).build();
        try
        {
            for (int id = 1000; id < 1300; id++)
                assertNotNull(StreamingRepository.load(app, id % 2 == 0 ? "movie" : "tv", id, "GB", -1, client));
            StreamingAnswers.flush(app);
        }
        finally
        {
            prefs.unregisterOnSharedPreferenceChangeListener(counter);
        }
        assertEquals("The sweep writes no settings at all", 0, writes.get());
        for (String key : prefs.getAll().keySet())
            assertFalse(key, StreamingAnswers.oldKey(key));
        assertTrue(StreamingRepository.knownOn(app, "movie", 1000, "8"));
    }

    @Test
    public void answersAreKeptForDaysNotHours()
    {
        long now = System.currentTimeMillis();
        StreamingAnswers.putAnswer(app, "movie:7:GB:-1", Collections.singleton("8"), "{results:{GB:{}}}",
                                   now - 2 * 24 * 60 * 60 * 1000L);
        assertNotNull("Two days old is still trusted", StreamingAnswers.answer(app, "movie:7:GB:-1"));
        StreamingAnswers.putAnswer(app, "movie:7:GB:-1", Collections.singleton("8"), "{results:{GB:{}}}",
                                   now - 4 * 24 * 60 * 60 * 1000L);
        assertEquals(null, StreamingAnswers.answer(app, "movie:7:GB:-1"));
    }

    private void answered(String title)
    {
        StreamingAnswers.putAnswer(app, title + ":GB:-1", Collections.emptySet(), "{results:{GB:{}}}",
                                   System.currentTimeMillis());
    }

    /** One write for the lot, not one a title; on a machine so busy that they take seconds, one a second. */
    @Test
    public void manyAnswersAreWrittenInOneBatch()
    {
        List<List<String>> batches = Collections.synchronizedList(new ArrayList<>());
        Consumer<List<String>> listener = batches::add;
        StreamingAnswers.listen(listener);
        long started = System.nanoTime();
        try
        {
            for (int id = 1; id <= 300; id++)
                answered("tv:" + id);
            StreamingAnswers.flush(app);
        }
        finally
        {
            StreamingAnswers.unlisten(listener);
        }
        long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - started);
        assertTrue(batches.size() + " writes in " + seconds + " s", batches.size() <= 1 + seconds);
        assertEquals(300, batches.stream().mapToInt(List::size).sum());
    }

    /** R356: answers written early leave no write behind that takes the next ones too soon, or a second time. */
    @Test
    public void aWriteMadeEarlyTakesTheBookedOnesPlace() throws Exception
    {
        answered("tv:1");
        StreamingAnswers.flush(app);
        Thread.sleep(StreamingAnswers.BATCH_MS * 6 / 10);
        CountDownLatch written = new CountDownLatch(1);
        AtomicLong at = new AtomicLong();
        Consumer<List<String>> listener = titles -> {
            at.compareAndSet(0, System.nanoTime());
            written.countDown();
        };
        StreamingAnswers.listen(listener);
        long asked = System.nanoTime();
        try
        {
            answered("tv:2");
            assertTrue(written.await(60, TimeUnit.SECONDS));
        }
        finally
        {
            StreamingAnswers.unlisten(listener);
        }
        long waited = TimeUnit.NANOSECONDS.toMillis(at.get() - asked);
        assertTrue("Written after " + waited + " ms, by the write booked for the one before",
                   waited >= StreamingAnswers.BATCH_MS * 9 / 10);
    }

    @Test
    public void oldSettingsNamesAreRecognisedAndRealSettingsAreNot()
    {
        assertTrue(StreamingAnswers.oldKey("streaming_known:tv:1:GB:-1"));
        assertTrue(StreamingAnswers.oldKey("streaming_snapshot:tv:1:GB:-1"));
        assertTrue(StreamingAnswers.oldKey("streaming_missing:tv:1:GB:-1"));
        assertTrue(StreamingAnswers.oldKey("streaming_tmdb_for:1"));
        assertFalse(StreamingAnswers.oldKey("streaming_enabled"));
        assertFalse(StreamingAnswers.oldKey("streaming_providers_GB"));
    }
}
