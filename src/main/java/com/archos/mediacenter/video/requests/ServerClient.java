package com.archos.mediacenter.video.requests;

import android.content.Context;

import com.archos.mediacenter.video.diagnostics.RequestMinutes;
import com.archos.medialib.ServiceCalls.Outcome;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLException;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Asks Seerr, Sonarr and Radarr (#363), each with its own key and never another's. Nothing is kept on the disk, a
 * redirect is not followed (the key would go with it), and the diagnostics hear only which server it was, how long it
 * took and how it ended. Off the main thread.
 */
public final class ServerClient
{
    /** A whole library of Sonarr's runs to a few megabytes. */
    private static final int LONGEST = 24 * 1024 * 1024;
    private static final MediaType JSON = MediaType.get("application/json");
    private static final OkHttpClient HTTP = new OkHttpClient.Builder().followRedirects(false)
        .followSslRedirects(false).connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS).callTimeout(40, TimeUnit.SECONDS).build();

    private ServerClient()
    {
    }

    public static ServerAnswer get(Context context, MediaServer server, String path)
    {
        return ask(context, server, "GET", path, null);
    }

    /** {@code path} is under the server's own api address: "request", "series/12?deleteFiles=false". */
    public static ServerAnswer ask(Context context, MediaServer server, String method, String path, String body)
    {
        return ask(server, server.address(context), server.apiKey(context), server.requestAs(context), method, path,
                   body);
    }

    /**
     * Tries the address and the key as they are typed: finds which of the address's forms answers, keeps it, and says
     * what is there ("Connected · Seerr 2.4 · 3 users") or what is wrong.
     */
    public static ServerAnswer test(Context context, MediaServer server)
    {
        String key = server.apiKey(context);
        List<String> places = server.places(server.address(context));
        if (places.isEmpty())
        {
            return failed(context, server, "That isn't a web address");
        }
        ServerAnswer worst = null;
        for (int i = 0; i < places.size(); i++)
        {
            String place = places.get(i);
            ServerAnswer answer = ask(server, place, key, 0, "GET", proof(server), null);
            if (answer.moved != null && !places.contains(answer.moved))
            {
                places.add(i + 1, answer.moved);
            }
            if (answer.good())
            {
                String wrong = wrongServer(server, answer);
                if (wrong != null)
                {
                    return failed(context, server, wrong);
                }
                String said = said(server, place, key, answer);
                server.answered(context, place, said);
                return new ServerAnswer(answer.status, said, null, null);
            }
            // The furthest one got tells the most: a wrong key beats nobody home.
            if (worst == null || answer.status > 0 && worst.status <= 0)
            {
                worst = answer;
            }
            if (answer.status == 401 || answer.status == 403)
            {
                worst = answer;
                break;
            }
        }
        return failed(context, server, worst.problem);
    }

    private static ServerAnswer failed(Context context, MediaServer server, String why)
    {
        server.failed(context, why);
        return new ServerAnswer(0, "", why, null);
    }

    /** A question only the right key gets an answer to. Seerr tells anybody its version. */
    private static String proof(MediaServer server)
    {
        return server == MediaServer.SEERR ? "auth/me" : "system/status";
    }

    private static String wrongServer(MediaServer server, ServerAnswer answer)
    {
        if (server == MediaServer.SEERR)
        {
            return answer.object().optInt("id") > 0 ? null : "That isn't " + server.label;
        }
        String name = answer.object().optString("appName");
        return name.equalsIgnoreCase(server.label) ? null
            : name.isEmpty() || name.length() > 20 ? "That isn't " + server.label
                                                   : "That's " + name + ", not " + server.label;
    }

    private static String said(MediaServer server, String place, String key, ServerAnswer proof)
    {
        if (server != MediaServer.SEERR)
        {
            return "Connected · " + server.label + version(proof.object().optString("version"));
        }
        ServerAnswer status = ask(server, place, key, 0, "GET", "status", null);
        ServerAnswer users = ask(server, place, key, 0, "GET", "user?take=1", null);
        int count = users.good() && users.object().optJSONObject("pageInfo") != null
            ? users.object().optJSONObject("pageInfo").optInt("results") : 0;
        return "Connected · " + server.label + version(status.object().optString("version"))
            + (count == 0 ? "" : " · " + count + (count == 1 ? " user" : " users"));
    }

    /** " 2.4" of "2.4.1"; nothing of a version that isn't a number (one built from its source). Pure. */
    static String version(String whole)
    {
        java.util.regex.Matcher two = java.util.regex.Pattern.compile("^v?(\\d+\\.\\d+)").matcher(whole);
        return two.find() ? " " + two.group(1) : "";
    }

    private static ServerAnswer ask(MediaServer server, String address, String key, int as, String method,
                                    String path, String body)
    {
        HttpUrl url = address.isEmpty() ? null : HttpUrl.parse(address + server.api + path);
        if (url == null || key.isEmpty())
        {
            return new ServerAnswer(0, "", address.isEmpty() ? "No address yet" : "No API key yet", null);
        }
        Request.Builder request = new Request.Builder().url(url);
        try
        {
            request.header("X-Api-Key", key);
        }
        catch (IllegalArgumentException odd)
        {
            return new ServerAnswer(0, "", wrongKey(server), null);
        }
        if (server == MediaServer.SEERR && as > 0)
        {
            request.header("X-Api-User", String.valueOf(as));
        }
        boolean empty = body == null && (method.equals("GET") || method.equals("DELETE"));
        request.method(method, empty ? null : RequestBody.create(body == null ? "" : body, JSON));
        long started = System.nanoTime();
        try (Response response = HTTP.newCall(request.build()).execute())
        {
            String text = text(response.body());
            record(server, response.code(), started, Outcome.ANSWERED);
            return answer(server, url, response, text, as);
        }
        catch (IOException failure)
        {
            record(server, 0, started, Outcome.FAILED);
            return new ServerAnswer(0, "", why(failure), null);
        }
    }

    private static ServerAnswer answer(MediaServer server, HttpUrl asked, Response response, String text, int as)
    {
        int status = response.code();
        if (status == 401 || status == 403)
        {
            return new ServerAnswer(status, text, refused(server, text, as), null);
        }
        if (response.isRedirect())
        {
            return new ServerAnswer(status, "", "Another address answers there", moved(server, asked, response));
        }
        String start = text.trim();
        boolean json = start.isEmpty() || start.startsWith("{") || start.startsWith("[");
        if (!json)
        {
            return new ServerAnswer(status, "", "Something else answers there, not " + server.label, null);
        }
        if (!response.isSuccessful())
        {
            String problem = status >= 500 ? server.label + " has a fault of its own (" + status + ")"
                                           : server.label + " said no (" + status + ")";
            return new ServerAnswer(status, text, problem, null);
        }
        return new ServerAnswer(status, text, null, null);
    }

    /** From http to https on the same server only: the key goes nowhere else. */
    private static String moved(MediaServer server, HttpUrl asked, Response response)
    {
        HttpUrl to = asked.resolve(response.header("Location", ""));
        if (to == null || asked.isHttps() || !to.isHttps() || !to.host().equals(asked.host()))
        {
            return null;
        }
        String whole = to.toString();
        int api = whole.indexOf(server.api);
        return api < 0 ? null : whole.substring(0, api);
    }

    /** Seerr says why it won't ("Movie Quota exceeded."), or that the user it was asked as may not; else the key. */
    private static String refused(MediaServer server, String text, int as)
    {
        if (server != MediaServer.SEERR)
        {
            return wrongKey(server);
        }
        String why = SeerrTitle.text(new ServerAnswer(0, text, null, null).object(), "message");
        return !why.isEmpty() && why.length() <= 120 ? server.label + " says: " + why
            : as > 0 ? server.label + " doesn't let that user do this" : wrongKey(server);
    }

    private static String wrongKey(MediaServer server)
    {
        return server.label + " doesn't accept that API key";
    }

    private static String why(IOException failure)
    {
        if (failure instanceof UnknownHostException)
        {
            return "No server has that name";
        }
        if (failure instanceof SSLException)
        {
            return "Its secure connection can't be trusted";
        }
        boolean nobody = failure instanceof ConnectException || failure instanceof NoRouteToHostException
            || failure instanceof SocketTimeoutException || failure instanceof java.io.InterruptedIOException;
        return nobody ? "Nothing answers at that address" : "The connection was cut off";
    }

    private static void record(MediaServer server, int status, long started, Outcome outcome)
    {
        RequestMinutes.record(server.service(), status, (System.nanoTime() - started) / 1_000_000, outcome);
    }

    private static String text(ResponseBody body) throws IOException
    {
        if (body == null)
        {
            return "";
        }
        ByteArrayOutputStream whole = new ByteArrayOutputStream();
        try (InputStream input = body.byteStream())
        {
            byte[] chunk = new byte[16 * 1024];
            int count;
            while ((count = input.read(chunk)) != -1)
            {
                if (whole.size() + count > LONGEST || Thread.currentThread().isInterrupted())
                {
                    throw new IOException("Stopped");
                }
                whole.write(chunk, 0, count);
            }
        }
        return whole.toString("UTF-8");
    }
}
