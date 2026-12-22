package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import com.archos.medialib.ServiceCalls;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 0.160.6 item 1: each request to an online service is counted where its web client is, against a server here. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class ServiceAnswersTest
{
    private MockWebServer server;
    private OkHttpClient client;
    private final List<String> told = new ArrayList<>();

    @Before
    public void open() throws Exception
    {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher()
        {
            @Override
            public MockResponse dispatch(RecordedRequest request)
            {
                String path = String.valueOf(request.getPath());
                return new MockResponse().setResponseCode(path.contains("busy") ? 429
                                                              : path.contains("missing") ? 404 : 200);
            }
        });
        server.start(InetAddress.getByName("127.0.0.1"), 0);
        // Every address is this computer's, so the wall that keeps tests off the internet isn't needed here.
        client = new OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .addInterceptor(ServiceCalls.watch())
            .dns(host -> {
                if (host.contains("omdb"))
                    throw new UnknownHostException(host);
                return Collections.singletonList(InetAddress.getByName("127.0.0.1"));
            })
            .build();
        RequestMinutes.reset();
        ServiceCalls.listen((service, status, millis, outcome) -> told.add(service + " " + status + " " + outcome));
    }

    @After
    public void close() throws Exception
    {
        ServiceCalls.listen(null);
        server.shutdown();
        RequestMinutes.reset();
    }

    private void ask(String host, String path) throws IOException
    {
        String url = "http://" + host + ":" + server.getPort() + path;
        try (Response answer = client.newCall(new Request.Builder().url(url).build()).execute())
        {
            assertTrue(answer.code() > 0);
        }
    }

    @Test
    public void everyAnswerSaysWhoseItWasAndNothingElse() throws Exception
    {
        ask("api.themoviedb.org", "/3/movie/42");
        ask("api.themoviedb.org", "/3/movie/42/watch/providers");
        ask("api.trakt.tv", "/busy");
        ask("api.theintrodb.org", "/v4/missing");
        try
        {
            ask("www.omdbapi.com", "/");
            fail("there is no such server");
        }
        catch (UnknownHostException offline)
        {
            // What a TV with no internet says.
        }
        assertEquals(List.of("tmdb 200 ANSWERED", "justwatch 200 ANSWERED", "trakt 429 ANSWERED", "introdb 404 ANSWERED",
                             "omdb 0 OFFLINE"), told);
    }

    @Test
    public void aRefusalAFailureAndNoInternetAreCountedApart()
    {
        assertFalse(RequestMinutes.add(1_000, "trakt", 429, 100, ServiceCalls.Outcome.ANSWERED) != null);
        RequestMinutes.add(1_100, "trakt", 200, 300, ServiceCalls.Outcome.ANSWERED);
        RequestMinutes.add(1_200, "trakt", 500, 200, ServiceCalls.Outcome.ANSWERED);
        RequestMinutes.add(1_300, "trakt", 0, 0, ServiceCalls.Outcome.OFFLINE);
        RequestMinutes.add(1_400, "trakt", 0, 9_000, ServiceCalls.Outcome.CANCELLED);
        RequestMinutes.Minute minute = RequestMinutes.takeIfEnded(0, true);
        RequestMinutes.Service trakt = minute.services.get("trakt");
        assertEquals(4, trakt.requests);
        assertEquals(1, trakt.tooBusy);
        assertEquals(1, trakt.failures);
        assertEquals(1, trakt.offline);
        assertEquals(600, trakt.totalMs);
        assertEquals("a page that was left is nobody's slowness", 300, trakt.slowestMs);
        assertEquals("service", trakt.fields("trakt")[0]);
    }

    @Test
    public void theServicesAreKnownByTheirAddresses()
    {
        assertEquals("justwatch", ServiceCalls.service(HttpUrl.get("https://click.justwatch.com/a")));
        assertEquals("justwatch", ServiceCalls.service(HttpUrl.get("https://www.themoviedb.org/movie/42/watch")));
        assertEquals("tmdb", ServiceCalls.service(HttpUrl.get("https://api.themoviedb.org/3/tv/9-the-watch")));
        assertEquals("introdb", ServiceCalls.service(HttpUrl.get("https://api.introdb.app/segments")));
        assertEquals("omdb", ServiceCalls.service(HttpUrl.get("https://www.omdbapi.com/")));
        assertEquals("other", ServiceCalls.service(HttpUrl.get("https://example.com/")));
    }
}
