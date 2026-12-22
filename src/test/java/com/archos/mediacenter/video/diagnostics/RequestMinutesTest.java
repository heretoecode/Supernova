package com.archos.mediacenter.video.diagnostics;

import android.app.Application;
import android.os.SystemClock;

import com.archos.mediacenter.video.streaming.StreamingRepositoryAccess;
import com.archos.medialib.ServiceCalls.Outcome;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.io.IOException;
import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * G2 (owner, 4 Dec 2026): the 4 Dec reports lost their earlier minutes because the streaming sweep wrote seven or
 * eight events for each of hundreds of requests. From that state (300 requests in a row), the minutes before stay in
 * the routine log, and the requests show as one line a minute.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class RequestMinutesTest
{
    private Application app;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        RequestMinutes.reset();
    }

    @After
    public void tearDown()
    {
        Diagnostics.setEnabled(app, false);
    }

    @Test
    public void threeHundredRequestsLeaveTheEarlierMinutesOfTheRoutineLogInPlace() throws Exception
    {
        Diagnostics.event("screen_open", "screen", "earlier_minute_marker");
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
            .addInterceptor(chain -> new okhttp3.Response.Builder().request(chain.request())
                .protocol(okhttp3.Protocol.HTTP_1_1).code(chain.request().url().pathSegments().get(2).endsWith("7") ? 404 : 200)
                .message("fixture")
                .body(okhttp3.ResponseBody.create(okhttp3.MediaType.parse("application/json"), "{\"id\":1}"))
                .build())
            .build();
        for (int request = 0; request < 300; request++)
        {
            try
            {
                StreamingRepositoryAccess.get("https://api.themoviedb.org/3/tv/" + request + "/watch/providers", client);
            }
            catch (IOException notOnTmdb)
            {
                // The ids ending in 7 answer 404.
            }
        }
        RequestMinutes.flush();
        String evidence = flight();
        assertTrue("The minutes before the sweep are still in the log", evidence.contains("earlier_minute_marker"));
        int perRequest = 0;
        int requests = 0;
        int notFound = 0;
        for (String line : evidence.split("\n"))
        {
            if (line.isEmpty())
                continue;
            JSONObject event = new JSONObject(line);
            String name = event.optString("event");
            if (name.startsWith("metadata_network") || name.startsWith("metadata_http"))
                perRequest++;
            if ("metadata_requests_summary".equals(name))
            {
                requests += event.getInt("requests");
                notFound += event.getInt("not_found");
            }
        }
        assertEquals("No event per request", 0, perRequest);
        assertEquals(300, requests);
        assertEquals(30, notFound);
    }

    @Test
    public void aMinuteIsWrittenWhenTheNextOneStarts()
    {
        assertNull(RequestMinutes.add(1_000, "tmdb", 200, 120, Outcome.ANSWERED));
        assertNull(RequestMinutes.add(2_000, "tmdb", 500, 900, Outcome.ANSWERED));
        assertNull(RequestMinutes.add(3_000, "youtube", 404, 50, Outcome.ANSWERED));
        RequestMinutes.Minute first = RequestMinutes.add(61_000, "tmdb", 200, 10, Outcome.ANSWERED);
        assertNotNull(first);
        assertEquals(3, first.requests);
        assertEquals(1, first.failures);
        assertEquals(1, first.notFound);
        assertEquals(900, first.slowestMs);
        assertEquals("tmdb", first.slowestService);
        Object[] fields = first.fields();
        assertEquals("tmdb=2 youtube=1", fields[3]);
        assertNull(RequestMinutes.takeIfEnded(62_000, false));
        assertNotNull(RequestMinutes.takeIfEnded(121_000, false));
    }

    private static String flight() throws Exception
    {
        Object recorder = ReflectionHelpers.getStaticField(Diagnostics.class, "FLIGHT");
        Method snapshot = recorder.getClass().getDeclaredMethod("snapshot", long.class);
        snapshot.setAccessible(true);
        return (String) snapshot.invoke(recorder, SystemClock.elapsedRealtime());
    }
}
