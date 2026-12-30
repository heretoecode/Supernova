package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.NetworkInitialization;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.filecorelibrary.webdav.WebdavUtils;
import com.archos.mediaprovider.video.NetworkScannerServiceVideo;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.spec.SecretKeySpec;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * A whole scan, from a made-up share to the library's own database (0.160.5: only its parts had tests). What must never
 * happen: a share that is off, half read or empty costing the library its films.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 33)
public class ScanOfAShareTest
{
    private static final int A_FILM = 700_000_000;

    /** Path → size; a folder ends with "/". */
    private final Map<String, Integer> share = new TreeMap<>();
    private final Set<String> broken = ConcurrentHashMap.newKeySet();
    private MockWebServer server;
    private Context app;
    private NetworkScannerServiceVideo scanner;
    private Uri root;

    @Before public void aShareWithThreeFilms() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app)
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
        WebdavUtils.getInstance(app);
        // As when the app starts: the logins are read before any share is (#313); a scan of the app's waits for them.
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        Thread logins = new Thread(() -> {
            try
            {
                NetworkInitialization.awaitReady(app);
            }
            catch (Exception failed)
            {
                throw new AssertionError(failed);
            }
        });
        logins.start();
        logins.join();
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request)
            {
                return answer(request);
            }
        });
        server.start();
        root = Uri.parse(server.url("/Films/").toString()).buildUpon().scheme("webdav").build();
        share.put("/Films/", 0);
        share.put("/Films/Quiet Harbour (2024)/", 0);
        share.put("/Films/Quiet Harbour (2024)/Quiet Harbour (2024).mkv", A_FILM);
        share.put("/Films/Harbour Lights (2025)/", 0);
        share.put("/Films/Harbour Lights (2025)/Harbour Lights (2025).mkv", A_FILM);
        share.put("/Films/Low Tide (2026).mkv", A_FILM);
        scanner = Robolectric.buildService(NetworkScannerServiceVideo.class).create().get();
    }

    @After public void closeTheShare() throws Exception
    {
        server.shutdown();
    }

    @Test public void everyFilmOnTheShareIsInTheLibraryOnce() throws Exception
    {
        assertTrue(scan());
        assertEquals(Set.of("Quiet Harbour (2024).mkv", "Harbour Lights (2025).mkv", "Low Tide (2026).mkv"),
                     library());
        assertTrue(scan());
        assertEquals("a second scan adds nothing", 3, rows());
        assertEquals(Set.of(), missing());
    }

    @Test public void aNewFilmIsAddedAndARemovedOneGoes() throws Exception
    {
        scan();
        share.put("/Films/The Fourth Film (2026).mkv", A_FILM);
        share.remove("/Films/Low Tide (2026).mkv");
        assertTrue(scan());
        assertEquals(Set.of("Quiet Harbour (2024).mkv", "Harbour Lights (2025).mkv", "The Fourth Film (2026).mkv"),
                     library());
    }

    @Test public void aFolderThatCannotBeReadKeepsItsFilms() throws Exception
    {
        scan();
        broken.add("/Films/Quiet Harbour (2024)/");
        share.remove("/Films/Low Tide (2026).mkv");
        scan();
        assertEquals("a scan that didn't see everything removes nothing", 3, rows());
        assertEquals("only the film whose own folder was read", Set.of("Low Tide (2026).mkv"), missing());
    }

    @Test public void aShareThatComesBackEmptyLosesNothing() throws Exception
    {
        scan();
        share.keySet().removeIf(path -> !path.equals("/Films/"));
        scan();
        assertEquals(3, rows());
        assertEquals("marked missing until it is back", library(), missing());
    }

    @Test public void aShareThatIsOffLosesNothing() throws Exception
    {
        scan();
        broken.add("/Films/");
        scan();
        assertEquals(3, rows());
        assertEquals(Set.of(), missing());
    }

    @Test public void aFilmThatComesBackIsNoLongerMissing() throws Exception
    {
        scan();
        Map<String, Integer> before = new TreeMap<>(share);
        share.keySet().removeIf(path -> !path.equals("/Films/"));
        scan();
        share.putAll(before);
        assertTrue(scan());
        assertEquals(Set.of(), missing());
        assertEquals(3, rows());
    }

    @Test public void aFolderMarkedNomediaIsNotRead() throws Exception
    {
        share.put("/Films/Harbour Lights (2025)/.nomedia", 0);
        assertTrue(scan());
        assertEquals(Set.of("Quiet Harbour (2024).mkv", "Low Tide (2026).mkv"), library());
    }

    private boolean scan() throws Exception
    {
        Object result = ReflectionHelpers.callInstanceMethod(NetworkScannerServiceVideo.class, scanner, "performScan",
                                                             ClassParameter.from(Uri.class, root));
        return ReflectionHelpers.getField(result, "resolved");
    }

    private int rows()
    {
        try (Cursor films = films())
        {
            return films.getCount();
        }
    }

    private Set<String> library()
    {
        return named(null);
    }

    private Set<String> missing()
    {
        return named(app.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0).getAll().keySet());
    }

    private Set<String> named(Set<String> health)
    {
        Set<String> names = new TreeSet<>();
        try (Cursor films = films())
        {
            while (films.moveToNext())
            {
                if (health == null || health.contains("media:" + films.getLong(0)))
                    names.add(Uri.parse(Uri.encode(films.getString(1), "/:@%")).getLastPathSegment());
            }
        }
        return names;
    }

    private Cursor films()
    {
        return app.getContentResolver().query(Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files"),
                                              new String[] {"remote_id", "_data"},
                                              "media_type=3 AND _data LIKE ?", new String[] {root + "%"}, null);
    }

    private MockResponse answer(RecordedRequest request)
    {
        if (!"PROPFIND".equals(request.getMethod()))
            return new MockResponse().setHeader("DAV", "1");
        String asked = Uri.decode(request.getRequestUrl().encodedPath());
        String folder = asked.endsWith("/") ? asked : asked + "/";
        if (broken.contains(folder))
            return new MockResponse().setResponseCode(503);
        if (!share.containsKey(folder) && !share.containsKey(asked))
            return new MockResponse().setResponseCode(404);
        StringBuilder listing = new StringBuilder("<d:multistatus xmlns:d=\"DAV:\">");
        for (Map.Entry<String, Integer> item : share.entrySet())
        {
            String path = item.getKey();
            boolean itself = path.equals(folder) || path.equals(asked);
            boolean inside = path.startsWith(folder) && path.indexOf('/', folder.length()) < 0
                || path.startsWith(folder) && path.indexOf('/', folder.length()) == path.length() - 1;
            boolean onlyItself = "0".equals(request.getHeader("Depth"));
            if (itself || inside && !onlyItself)
                listing.append(entry(path, item.getValue()));
        }
        return new MockResponse()
            .setResponseCode(207)
            .setHeader("Content-Type", "application/xml")
            .setBody(listing + "</d:multistatus>");
    }

    private static String entry(String path, int size)
    {
        boolean folder = path.endsWith("/");
        return "<d:response><d:href>" + Uri.encode(path, "/") + "</d:href><d:propstat><d:prop>"
            + (folder ? "<d:resourcetype><d:collection/></d:resourcetype>"
                      : "<d:resourcetype/><d:getcontentlength>" + size + "</d:getcontentlength>")
            + "<d:getlastmodified>Mon, 01 Jun 2026 10:00:00 GMT</d:getlastmodified>"
            + "</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>";
    }
}
