package com.archos.mediacenter.video.leanback;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.webdav.WebdavUtils;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import org.robolectric.RuntimeEnvironment;

/** A made-up file server for tests that delete: a real folder, reached over WebDAV through the app's own library. */
public final class ServedFolder implements AutoCloseable
{
    private final MockWebServer server = new MockWebServer();
    private final File root;
    /** What the server answers instead of deleting, by a file's name. */
    private final Map<String, Integer> refused = new ConcurrentHashMap<>();
    /** The names whose deleting is done, but the line drops before the answer. */
    private final Set<String> dropped = ConcurrentHashMap.newKeySet();
    private final List<String> asked = new CopyOnWriteArrayList<>();
    private volatile CountDownLatch held = new CountDownLatch(0);

    public ServedFolder() throws IOException
    {
        root = Files.createTempDirectory("served").toFile();
        server.setDispatcher(new Dispatcher()
        {
            @Override public MockResponse dispatch(RecordedRequest request) throws InterruptedException
            {
                File file = file(request.getRequestUrl());
                asked.add(request.getMethod() + " " + root.toPath().relativize(file.toPath()));
                held.await(60, TimeUnit.SECONDS);
                return answer(request, file);
            }
        });
        server.start(InetAddress.getByName("127.0.0.1"), 0);
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        WebdavUtils.getInstance(RuntimeEnvironment.getApplication());
    }

    /** Its address in the library: "webdav://127.0.0.1:4711/Films/Anchor.mkv". */
    public String at(String path)
    {
        return "webdav://127.0.0.1:" + server.getPort() + "/" + path;
    }

    /** Puts an empty file there, with the folders it lies in. */
    public String add(String path) throws IOException
    {
        File file = new File(root, path);
        file.getParentFile().mkdirs();
        file.createNewFile();
        return at(path);
    }

    public boolean has(String path)
    {
        return new File(root, path).exists();
    }

    /** What lies in a folder, by name. */
    public List<String> in(String folder)
    {
        String[] names = new File(root, folder).list();
        Arrays.sort(names);
        return List.of(names);
    }

    /** From now on the server answers so when it is told to delete this name. */
    public void refuse(String name, int status)
    {
        refused.put(name, status);
    }

    /** It will delete this one, and the line drops before it can say so. */
    public void dropAfterDeleting(String name)
    {
        dropped.add(name);
    }

    /** From now on nobody gets an answer, until {@link #answer()}. */
    public void hold()
    {
        held = new CountDownLatch(1);
    }

    public void answer()
    {
        held.countDown();
    }

    /** What it was asked to do with files of this name: "DELETE Films/Anchor.mkv". */
    public List<String> asked(String about)
    {
        List<String> found = new ArrayList<>(asked);
        found.removeIf(request -> !request.contains(about));
        return found;
    }

    /** The server is off: its port answers nobody. */
    @Override public void close() throws IOException
    {
        answer();
        server.shutdown();
    }

    private File file(HttpUrl url)
    {
        return new File(root, String.join("/", url.pathSegments())).toPath().normalize().toFile();
    }

    private MockResponse answer(RecordedRequest request, File file)
    {
        switch (request.getMethod())
        {
            case "PROPFIND":
                return file.exists() ? facts(file, "0".equals(request.getHeader("Depth"))) : code(404);
            case "HEAD":
                return code(file.exists() ? 200 : 404);
            case "DELETE":
                Integer no = refused.get(file.getName());
                MockResponse answer = code(no != null ? no : file.delete() ? 204 : 404);
                return dropped.remove(file.getName()) ? answer.setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)
                                                      : answer;
            default:
                return code(405);
        }
    }

    private static MockResponse code(int code)
    {
        return new MockResponse().setResponseCode(code);
    }

    private MockResponse facts(File file, boolean itselfOnly)
    {
        StringBuilder answer = new StringBuilder("<?xml version=\"1.0\"?><d:multistatus xmlns:d=\"DAV:\">");
        answer.append(facts(file));
        File[] inside = itselfOnly ? null : file.listFiles();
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
        String path = root.toPath().relativize(file.toPath()).toString();
        for (String name : path.isEmpty() ? new String[0] : path.split("/"))
        {
            address.addPathSegment(name);
        }
        SimpleDateFormat date = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.ENGLISH);
        date.setTimeZone(TimeZone.getTimeZone("GMT"));
        // Web servers write brackets as codes; the address builder leaves them
        String href = address.build().encodedPath().replace("[", "%5B").replace("]", "%5D").replace("&", "&amp;");
        String slash = file.isDirectory() && !href.endsWith("/") ? "/" : "";
        return "<d:response><d:href>" + href + slash + "</d:href><d:propstat><d:prop><d:getlastmodified>"
            + date.format(new Date(file.lastModified())) + "</d:getlastmodified>"
            + (file.isDirectory() ? "<d:resourcetype><d:collection/></d:resourcetype>"
                                  : "<d:resourcetype/><d:getcontentlength>" + file.length() + "</d:getcontentlength>")
            + "</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>";
    }
}
