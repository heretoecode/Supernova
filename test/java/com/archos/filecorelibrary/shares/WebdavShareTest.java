package com.archos.filecorelibrary.shares;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.AuthenticationException;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.filecorelibrary.webdav.WebdavUtils;
import java.io.File;
import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** WebDAV, from a small web server that keeps the made-up folder. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class WebdavShareTest extends ShareContract
{
    private final MockWebServer server = new MockWebServer();
    private File served;

    @Override Uri serve(File folder) throws Exception
    {
        served = folder;
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request)
            {
                try
                {
                    return answer(request);
                }
                catch (IOException broken)
                {
                    return new MockResponse().setResponseCode(500);
                }
            }
        });
        server.start(InetAddress.getByName("127.0.0.1"), 0);
        WebdavUtils.getInstance(context);
        return Uri.parse("webdav://127.0.0.1:" + server.getPort());
    }

    @Override void stop() throws Exception
    {
        server.shutdown();
    }

    /** 401 is how a web server refuses a login; it can also stand in the number of its port (0.161.1). */
    @Test public void aPortIsNoAnswer() throws Exception
    {
        int port = freePort(40_100, 40_200);
        try
        {
            RawListerFactory.getRawListerForUrl(Uri.parse("webdav://127.0.0.1:" + port + "/Films")).getFileList();
            fail("listed a server that isn't there");
        }
        catch (AuthenticationException wrong)
        {
            fail("nobody was there to refuse the login");
        }
        catch (IOException expected)
        {
            assertTrue(expected.toString(), expected.getMessage().contains("401"));
        }
    }

    private static int freePort(int from, int to) throws IOException
    {
        for (int port = from; port < to; port++)
        {
            try (ServerSocket free = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1")))
            {
                return free.getLocalPort();
            }
            catch (BindException taken)
            {
                // The next one, then
            }
        }
        throw new IOException("No free port between " + from + " and " + to);
    }

    private MockResponse answer(RecordedRequest request) throws IOException
    {
        String login = USER + ":" + PASSWORD;
        String expected = "Basic " + Base64.getEncoder().encodeToString(login.getBytes(StandardCharsets.UTF_8));
        if (!expected.equals(request.getHeader("Authorization")))
        {
            return code(401).setHeader("WWW-Authenticate", "Basic realm=\"films\"");
        }
        File file = file(request.getRequestUrl());
        switch (request.getMethod())
        {
            case "PROPFIND":
                return file.exists() ? facts(file, "0".equals(request.getHeader("Depth"))) : code(404);
            case "HEAD":
                return code(file.exists() ? 200 : 404);
            case "GET":
                return file.isFile() ? bytes(file, request.getHeader("Range")) : code(404);
            case "PUT":
                Files.write(file.toPath(), request.getBody().readByteArray());
                return code(201);
            case "MKCOL":
                return code(file.mkdir() ? 201 : 405);
            case "MOVE":
                File target = file(HttpUrl.get(request.getHeader("Destination")));
                return code(file.renameTo(target) ? 201 : 409);
            case "DELETE":
                return code(file.delete() ? 204 : 404);
            default:
                return code(405);
        }
    }

    private static MockResponse code(int code)
    {
        return new MockResponse().setResponseCode(code);
    }

    private File file(HttpUrl url)
    {
        return new File(served, String.join("/", url.pathSegments())).toPath().normalize().toFile();
    }

    private static MockResponse bytes(File file, String range) throws IOException
    {
        byte[] all = Files.readAllBytes(file.toPath());
        if (range == null)
        {
            return code(200).setBody(new Buffer().write(all));
        }
        int from = Integer.parseInt(range.substring("bytes=".length(), range.length() - 1));
        return code(206)
            .setHeader("Content-Range", "bytes " + from + "-" + (all.length - 1) + "/" + all.length)
            .setBody(new Buffer().write(Arrays.copyOfRange(all, from, all.length)));
    }

    private MockResponse facts(File asked, boolean itselfOnly)
    {
        StringBuilder answer = new StringBuilder("<?xml version=\"1.0\"?><d:multistatus xmlns:d=\"DAV:\">");
        answer.append(facts(asked));
        File[] inside = itselfOnly ? null : asked.listFiles();
        for (File one : inside == null ? new File[0] : inside)
        {
            answer.append(facts(one));
        }
        return code(207)
            .setHeader("Content-Type", "application/xml; charset=utf-8")
            .setBody(answer.append("</d:multistatus>").toString());
    }

    private String facts(File file)
    {
        HttpUrl.Builder address = new HttpUrl.Builder().scheme("http").host("127.0.0.1");
        String path = served.toPath().relativize(file.toPath()).toString();
        for (String name : path.isEmpty() ? new String[0] : path.split("/"))
        {
            address.addPathSegment(name);
        }
        SimpleDateFormat date = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.ENGLISH);
        date.setTimeZone(TimeZone.getTimeZone("GMT"));
        // Web servers write brackets as codes; the address builder leaves them
        String href = address.build().encodedPath().replace("[", "%5B").replace("]", "%5D").replace("&", "&amp;");
        String slash = file.isDirectory() && !href.endsWith("/") ? "/" : "";
        return "<d:response><d:href>" + href
            + slash + "</d:href><d:propstat><d:prop><d:getlastmodified>"
            + date.format(new Date(file.lastModified())) + "</d:getlastmodified>"
            + (file.isDirectory() ? "<d:resourcetype><d:collection/></d:resourcetype>"
                                  : "<d:resourcetype/><d:getcontentlength>" + file.length() + "</d:getcontentlength>")
            + "</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>";
    }
}
