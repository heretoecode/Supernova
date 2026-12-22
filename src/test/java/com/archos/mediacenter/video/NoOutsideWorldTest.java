package com.archos.mediacenter.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import android.app.Application;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class NoOutsideWorldTest
{
    @Test public void aTestCannotReachTheInternet()
    {
        long before = System.nanoTime();
        for (String address : new String[] {"https://api.themoviedb.org/3/movie/550", "http://example.com/"})
        {
            try (Response answer = new OkHttpClient().newCall(new Request.Builder().url(address).build()).execute())
            {
                fail(address + " answered " + answer.code());
            }
            catch (IOException expected)
            {
                // The closed door
            }
            try
            {
                HttpURLConnection plain = (HttpURLConnection) new URL(address).openConnection();
                fail(address + " answered " + plain.getResponseCode());
            }
            catch (IOException expected)
            {
                // The closed door
            }
        }
        assertEquals("the door is closed at once", 0, (System.nanoTime() - before) / 20_000_000_000L);
    }

    @Test public void aTestsOwnServerIsStillReached() throws Exception
    {
        try (MockWebServer server = new MockWebServer())
        {
            server.enqueue(new MockResponse().setBody("here"));
            Request request = new Request.Builder().url(server.url("/")).build();
            try (Response answer = new OkHttpClient().newCall(request).execute())
            {
                assertEquals("here", answer.body().string());
            }
        }
    }
}
