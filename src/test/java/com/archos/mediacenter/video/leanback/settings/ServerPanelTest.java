package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/** #363: Services › Requests, Sonarr and Radarr, and a server's panel, every row of it pressed. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class ServerPanelTest
{
    private Application app;
    private PeopleScreen screen;
    private VideoSettingsFragment.PrefsFragment fragment;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "systemLocale", Locale.getDefault());
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(CustomApplication.class, "log",
                                         LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        for (MediaServer server : MediaServer.values())
        {
            server.disconnect(app);
        }
        PeopleScreen.ready();
        People.reread();
    }

    @After
    public void tearDown() throws Exception
    {
        if (screen != null)
        {
            screen.close();
        }
    }

    private void settings()
    {
        screen = new PeopleScreen("movies");
        FrameLayout page = new FrameLayout(screen.activity());
        page.setId(R.id.settingsFragment);
        screen.show(page);
        ViewParent above = page.getParent();
        while (!(above instanceof TopNavigation))
        {
            above = above.getParent();
        }
        ((TopNavigation) above).selectTab(4);
        fragment = new SettingsPrefsFragment();
        ((androidx.fragment.app.FragmentActivity) screen.activity()).getSupportFragmentManager().beginTransaction()
            .replace(R.id.settingsFragment, fragment).commitNow();
        fragment.workspace.open(4, null);
        screen.settle();
    }

    private View setting(String key)
    {
        return fragment.requireView().findViewWithTag("settings.preference." + key);
    }

    private String said(String key)
    {
        return setting(key).getContentDescription().toString();
    }

    private void open(String key)
    {
        setting(key).requestFocus();
        setting(key).performClick();
        screen.settle();
    }

    private String test()
    {
        return ((TextView) screen.find("server.test").findViewWithTag("second")).getText().toString();
    }

    @Test
    public void everythingWaitsForAConnection() throws Exception
    {
        settings();
        setting(Requests.SEERR).requestFocus();
        screen.settle();
        screen.picture("requests-settings-not-connected");
        assertTrue(said(Requests.SEERR), said(Requests.SEERR).contains("Not set up"));
        assertTrue(said(Requests.DISCOVER), said(Requests.DISCOVER).contains("Connect Seerr first"));
        assertTrue(said(Requests.COMING), said(Requests.COMING).contains("Connect Seerr, Sonarr or Radarr first"));
        assertTrue(said(Requests.TELL), said(Requests.TELL).contains("Connect Sonarr or Radarr first"));
        assertFalse(fragment.findPreference(Requests.DISCOVER).isEnabled());
        assertTrue("removing watched titles is never on by itself", said(Requests.REMOVE_WATCHED).contains("Never"));
    }

    @Test
    public void anAddressAndAKeyAreTypedTestedAndKept() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr())
        {
            seerr.key = "k2345678901234567890xyz9";
            settings();
            open(Requests.SEERR);
            assertEquals("server.address", screen.focused());
            assertEquals("Not tested yet", test());
            assertEquals("nothing to choose yet", View.GONE, screen.find("server.as").getVisibility());
            screen.press("server.test");
            assertEquals("Needs its address first", test());
            screen.press("server.address");
            screen.type(seerr.address());
            screen.picture("requests-server-address-typed");
            screen.press("server.test");
            assertEquals("Needs its API key first", test());
            screen.press("server.key");
            screen.type(seerr.key);
            assertEquals("••••••••xyz9", screen.value("server.key"));
            screen.waitFor(() -> test().startsWith("Connected"));
            assertEquals("Connected · Seerr 2.4 · 3 users", test());
            assertEquals(seerr.address(), screen.value("server.address"));
            assertEquals("Me", screen.value("server.as"));
            screen.back();
            assertTrue(said(Requests.SEERR), said(Requests.SEERR).contains("Connected · requesting as Me"));
            assertTrue(fragment.findPreference(Requests.DISCOVER).isEnabled());
            assertTrue("its row has the remote", setting(Requests.SEERR).isFocused());
        }
    }

    @Test
    public void aWrongKeyIsSaidUnderTest() throws Exception
    {
        try (FakeServer radarr = FakeServer.arr("Radarr"))
        {
            MediaServer.RADARR.setAddress(app, radarr.address());
            MediaServer.RADARR.setApiKey(app, "aKeyThatIsWrong0000");
            settings();
            open(Requests.RADARR);
            assertNull("only Seerr has users", screen.find("server.as"));
            screen.press("server.test");
            screen.waitFor(() -> test().equals("Radarr doesn't accept that API key"));
            screen.picture("requests-server-wrong-key");
        }
    }

    @Test
    public void requestAsListsSeerrsUsersAndDisconnectAsksFirst() throws Exception
    {
        try (FakeServer seerr = FakeServer.seerr(); FakeServer sonarr = FakeServer.arr("Sonarr"))
        {
            seerr.connect(app, MediaServer.SEERR);
            sonarr.connect(app, MediaServer.SONARR);
            settings();
            setting(Requests.SEERR).requestFocus();
            screen.settle();
            screen.picture("requests-settings-connected");
            setting(Requests.REMOVE_WATCHED).requestFocus();
            screen.settle();
            screen.picture("requests-settings-sonarr-radarr");
            open(Requests.SEERR);
            assertEquals("server.test", screen.focused());
            screen.picture("requests-seerr-panel");
            screen.press("server.ask");
            assertTrue(MediaServer.SEERR.asksFirst(app));
            screen.press("server.as");
            screen.waitFor(() -> screen.find("server.user.2") != null);
            assertNotNull("an email address is never shown", screen.text("sam"));
            screen.picture("requests-seerr-request-as");
            screen.press("server.user.2");
            assertEquals("Robin", screen.value("server.as"));
            screen.press("server.disconnect");
            screen.picture("requests-seerr-disconnect");
            assertEquals("server.disconnect.choice.0", screen.focused());
            screen.press("server.disconnect.choice.0");
            assertTrue(MediaServer.SEERR.connected(app));
            screen.press("server.disconnect");
            screen.press("server.disconnect.choice.1");
            assertFalse(MediaServer.SEERR.connected(app));
            assertTrue(said(Requests.SEERR), said(Requests.SEERR).contains("Not set up"));
            assertTrue("Sonarr stays", said(Requests.SONARR).contains("Connected · " + sonarr.address() + " · TV shows"));
        }
    }
}
