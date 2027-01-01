package com.archos.mediacenter.video.requests;

import android.content.Context;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A pretend Seerr, Sonarr or Radarr with made-up answers: what is asked without its key gets nothing. */
public final class FakeServer implements AutoCloseable
{
    public static final String KEY = "madeUpKey0123456789abcdef3f9a";
    private final MockWebServer server = new MockWebServer();
    private final Map<String, MockResponse> answers = Collections.synchronizedMap(new LinkedHashMap<>());
    /** "GET /api/v1/status", in the order they came. */
    public final List<String> asked = Collections.synchronizedList(new ArrayList<>());
    public final List<String> bodies = Collections.synchronizedList(new ArrayList<>());
    public final List<String> users = Collections.synchronizedList(new ArrayList<>());
    public volatile String key = KEY;

    public FakeServer() throws Exception
    {
        server.setDispatcher(new Dispatcher()
        {
            @Override
            public MockResponse dispatch(RecordedRequest request)
            {
                return answer(request);
            }
        });
        server.start();
    }

    private MockResponse answer(RecordedRequest request)
    {
        String what = request.getMethod() + " " + request.getPath();
        asked.add(what);
        bodies.add(request.getBody().readUtf8());
        users.add(String.valueOf(request.getHeader("X-Api-User")));
        if (!key.equals(request.getHeader("X-Api-Key")))
        {
            return new MockResponse().setResponseCode(401).setBody("{\"error\":\"Unauthorized\"}");
        }
        MockResponse found = answers.get(what);
        int query = what.indexOf('?');
        if (found == null && query > 0)
        {
            found = answers.get(what.substring(0, query));
        }
        return found == null ? new MockResponse().setResponseCode(404).setBody("{\"message\":\"Not Found\"}")
                             : found.clone();
    }

    public FakeServer says(String what, String json)
    {
        return says(what, 200, json);
    }

    public FakeServer says(String what, int status, String json)
    {
        answers.put(what, new MockResponse().setResponseCode(status).setBody(json.replace('\'', '"')));
        return this;
    }

    public FakeServer says(String what, MockResponse response)
    {
        answers.put(what, response);
        return this;
    }

    /** "localhost:41234", as it would be typed. */
    public String address()
    {
        return server.getHostName() + ":" + server.getPort();
    }

    public static FakeServer seerr() throws Exception
    {
        return new FakeServer().says("GET /api/v1/auth/me", "{'id':1,'displayName':'Alex'}")
            .says("GET /api/v1/status", "{'version':'2.4.1'}")
            .says("GET /api/v1/user", "{'pageInfo':{'results':3},'results':[{'id':1,'displayName':'Alex'},"
                + "{'id':2,'displayName':'Robin'},{'id':7,'displayName':null,'email':'sam@example.com'}]}");
    }

    public static FakeServer arr(String name) throws Exception
    {
        return new FakeServer().says("GET /api/v3/system/status", "{'appName':'" + name + "','version':'4.0.11.2680'}");
    }

    /** As if it had been set up and tested in Settings. */
    public FakeServer connect(Context context, MediaServer as)
    {
        as.setAddress(context, address());
        as.setApiKey(context, KEY);
        ServerAnswer answer = ServerClient.test(context, as);
        if (!answer.good())
        {
            throw new AssertionError(answer.problem);
        }
        asked.clear();
        bodies.clear();
        users.clear();
        return this;
    }

    @Override
    public void close() throws Exception
    {
        server.shutdown();
    }
}
