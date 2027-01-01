package com.archos.mediacenter.video.requests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.diagnostics.RequestMinutes;
import com.archos.mediacenter.video.utils.backup.PortableSettingsRegistry;
import com.archos.mediacenter.video.utils.backup.PortableSettingsRegistry.Category;

import okhttp3.mockwebserver.MockResponse;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** #363: finding, testing and asking the owner's own servers, and where their addresses and keys never go. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class ServerClientTest
{
    private Application app;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        for (MediaServer server : MediaServer.values())
        {
            server.disconnect(app);
        }
    }

    @After
    public void tearDown()
    {
        RequestMinutes.reset();
    }

    private ServerAnswer test(MediaServer server, String address, String key)
    {
        server.setAddress(app, address);
        server.setApiKey(app, key);
        return ServerClient.test(app, server);
    }

    @Test
    public void anAddressIsTriedWhereItMayBe()
    {
        assertEquals(List.of("http://192.0.2.4:5055", "http://192.0.2.4"), MediaServer.SEERR.places(" 192.0.2.4 "));
        assertEquals(List.of("http://nas:8990", "https://nas:8990"), MediaServer.SONARR.places("NAS:8990/"));
        assertEquals(List.of("https://requests.example.net", "http://requests.example.net:5055",
                             "http://requests.example.net"), MediaServer.SEERR.places("requests.example.net"));
        assertEquals(List.of("https://box.example/sonarr"),
                     MediaServer.SONARR.places("https://box.example/sonarr/settings/general?x=1"));
        assertEquals(List.of("http://my_box:7878", "http://my_box"), MediaServer.RADARR.places("my_box"));
        assertEquals(List.of("http://[2001:db8::5]:7878", "https://[2001:db8::5]:7878"),
                     MediaServer.RADARR.places("[2001:db8::5]:7878"));
        for (String wrong : new String[] {"", "two words", "http://", "ftp://nas", "name:word@nas", "nas:99999"})
        {
            assertEquals(wrong, List.of(), MediaServer.SEERR.places(wrong));
        }
    }

    @Test
    public void aKeyIsNeverShownWhole()
    {
        assertEquals("••••••••3f9a", MediaServer.mask(FakeServer.KEY));
        assertEquals("a short one gives nothing away", "••••••••", MediaServer.mask("secret9"));
        MediaServer.SEERR.setApiKey(app, FakeServer.KEY);
        assertEquals("••••••••3f9a", MediaServer.SEERR.maskedKey(app));
    }

    @Test
    public void theThreeServersSayWhatTheyAre() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr(); FakeServer sonarr = FakeServer.arr("Sonarr"))
        {
            assertEquals("Connected · Seerr 2.4 · 3 users",
                         test(MediaServer.SEERR, seerr.address(), FakeServer.KEY).text);
            assertTrue(MediaServer.SEERR.connected(app));
            assertEquals("http://" + seerr.address(), MediaServer.SEERR.address(app));
            assertEquals("Connected · Sonarr 4.0", test(MediaServer.SONARR, sonarr.address(), FakeServer.KEY).text);
            assertEquals("That's Sonarr, not Radarr",
                         test(MediaServer.RADARR, sonarr.address(), FakeServer.KEY).problem);
            assertFalse(MediaServer.RADARR.connected(app));
        }
    }

    @Test
    public void whatIsWrongIsSaidInPlainWords() throws Exception
    {
        try (FakeServer page = new FakeServer(); FakeServer seerr = FakeServer.seerr())
        {
            assertEquals("Seerr doesn't accept that API key",
                         test(MediaServer.SEERR, seerr.address(), "anotherKey0123456789").problem);
            assertEquals("Seerr doesn't accept that API key", test(MediaServer.SEERR, seerr.address(), "ké y").problem);
            page.says("GET /api/v1/auth/me", "<html>A router</html>");
            assertEquals("Something else answers there, not Seerr",
                         test(MediaServer.SEERR, page.address(), FakeServer.KEY).problem);
            page.says("GET /api/v1/auth/me", 500, "{}");
            assertEquals("Seerr has a fault of its own (500)",
                         test(MediaServer.SEERR, page.address(), FakeServer.KEY).problem);
            assertEquals("That isn't a web address", test(MediaServer.SEERR, "two words", FakeServer.KEY).problem);
        }
        try (FakeServer gone = FakeServer.seerr())
        {
            gone.close();
            assertEquals("Nothing answers at that address",
                         test(MediaServer.SEERR, gone.address(), FakeServer.KEY).problem);
        }
    }

    /** Somebody else's server must never be handed the key. */
    @Test
    public void aRedirectIsNotFollowed() throws Exception
    {
        try (FakeServer other = FakeServer.seerr(); FakeServer seerr = new FakeServer())
        {
            seerr.says("GET /api/v1/auth/me", new MockResponse().setResponseCode(302)
                .setHeader("Location", "http://" + other.address() + "/api/v1/auth/me"));
            assertEquals("Another address answers there",
                         test(MediaServer.SEERR, seerr.address(), FakeServer.KEY).problem);
            assertTrue(other.asked.isEmpty());
        }
    }

    @Test
    public void aServerThatIsOffForTheEveningStaysConnected() throws Exception
    {
        FakeServer seerr = FakeServer.seerr().connect(app, MediaServer.SEERR);
        seerr.close();
        assertEquals("Nothing answers at that address", ServerClient.test(app, MediaServer.SEERR).problem);
        assertTrue(MediaServer.SEERR.connected(app));
    }

    @Test
    public void requestsAreSentAsTheUserChosen() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr().connect(app, MediaServer.SEERR))
        {
            assertEquals(List.of("Alex", "Robin", "sam"), names(SeerrUser.all(app)));
            MediaServer.SEERR.requestAs(app, 2, "Robin");
            ServerClient.get(app, MediaServer.SEERR, "request");
            assertEquals(List.of("null", "2"), seerr.users);
            assertEquals("Connected · requesting as Robin", Requests.line(app, MediaServer.SEERR));
        }
    }

    private static List<String> names(List<SeerrUser> users)
    {
        List<String> names = new java.util.ArrayList<>();
        for (SeerrUser user : users)
        {
            names.add(user.name);
        }
        return names;
    }

    @Test
    public void noBackupHoldsTheServersOrTheSwitchThatRemovesFiles() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr().connect(app, MediaServer.SEERR))
        {
            SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(app);
            settings.edit().putString(Requests.REMOVE_WATCHED, "7").putBoolean(Requests.DISCOVER, false).commit();
            for (String key : settings.getAll().keySet())
            {
                assertFalse(key, String.valueOf(settings.getAll().get(key)).contains(seerr.address()));
            }
            String backup = PortableSettingsRegistry.export(settings, Category.INTEGRATIONS).toString();
            assertTrue(backup, backup.contains(Requests.DISCOVER));
            assertFalse(backup, backup.contains(Requests.REMOVE_WATCHED));
            assertFalse(backup, backup.contains(FakeServer.KEY) || backup.contains(seerr.address()));
        }
    }

    @Test
    public void disconnectingForgetsItAll() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr().connect(app, MediaServer.SEERR))
        {
            MediaServer.SEERR.requestAs(app, 2, "Robin");
            MediaServer.SEERR.disconnect(app);
            assertTrue(app.getSharedPreferences(MediaServer.STORE, 0).getAll().isEmpty());
            assertEquals("Not set up", Requests.state(app, MediaServer.SEERR));
            assertFalse(Requests.on(app, Requests.DISCOVER));
        }
    }
}
