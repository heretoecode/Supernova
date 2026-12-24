package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;

import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.tvprovider.media.tv.TvContractCompat;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.homescreen.FakeHomeScreen;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.homescreen.SlowLibrary;
import com.archos.mediacenter.video.people.People;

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

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** #78: Settings › Library › Shield Home Screen, its panel, and Android's question (`home-screen-rows-v1/tv/01`–`03`). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class HomeScreenSettingsTest
{
    private static final String ROW = "home.screen.row:";
    private static final String ROWS = "[{'id':'recent','name':'Recently Added'},{'id':'watchnext','name':'Watch Next'},"
        + "{'id':'trending','name':'Trending'},{'id':'custom:1','name':'Friday Films','icon':'Film reel'},"
        + "{'id':'custom:2','name':'Kids','icon':'Tag'},{'id':'popular','name':'Popular','visible':false},"
        + "{'id':'watched','name':'Watched','visible':false},{'id':'similar','name':'Similar','visible':false},"
        + "{'id':'trakt:9','name':'A List','list':9}]";

    private Application app;
    private SharedPreferences prefs;
    private FakeHomeScreen android;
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
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().putString("preview_home_rows41", ROWS.replace('\'', '"')).commit();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PeopleScreen.ready();
        People.reread();
        android = FakeHomeScreen.install();
    }

    @After
    public void tearDown() throws Exception
    {
        FakeHomeScreen.quiet();
        if (screen != null)
        {
            screen.close();
        }
    }

    /** Settings › Library as it opens. */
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
        fragment.workspace.open(3, null);
        screen.settle();
    }

    private View setting(String key)
    {
        return fragment.requireView().findViewWithTag("settings.preference." + key);
    }

    private void panel() throws Exception
    {
        setting(HomeScreen.ROWS).performClick();
        screen.waitFor(() -> screen.find(ROW + "recent") != null);
    }

    /** Android's question about the row that was just turned on. */
    private Intent question() throws Exception
    {
        Intent[] asked = {null};
        screen.waitFor(() -> {
            if (asked[0] == null)
            {
                asked[0] = Shadows.shadowOf(screen.activity()).getNextStartedActivity();
            }
            return asked[0] != null;
        });
        assertEquals(TvContractCompat.ACTION_REQUEST_CHANNEL_BROWSABLE, asked[0].getAction());
        return asked[0];
    }

    /** The question has closed and Supernova has the remote again. */
    private void answered(View inWindow)
    {
        for (boolean focused : new boolean[] {false, true})
        {
            ReflectionHelpers.callInstanceMethod(inWindow.getViewTreeObserver(), "dispatchOnWindowFocusChange",
                                                 ReflectionHelpers.ClassParameter.from(boolean.class, focused));
        }
        screen.settle();
    }

    private Set<String> chosen()
    {
        return prefs.getStringSet(HomeScreen.ROWS, Set.of("recent"));
    }

    @Test
    public void theSectionBesideItsMockup() throws Exception
    {
        People.of(app).addPerson("Robin", "Rocket");
        prefs.edit().putStringSet(HomeScreen.ROWS, Set.of("recent", "trending")).commit();
        settings();
        View rows = setting(HomeScreen.ROWS);
        assertNotNull(fragment.requireView().findViewWithTag("settings.heading.Shield Home Screen"));
        assertNotNull(setting(HomeScreen.FOR));
        rows.requestFocus();
        screen.settle();
        screen.picture("home-screen-01-settings");
    }

    @Test
    public void withOneUserThereIsNobodyToChoose()
    {
        settings();
        assertNotNull(setting(HomeScreen.ON));
        assertNull(setting(HomeScreen.FOR));
    }

    @Test
    public void thePanelListsHomesRowsInHomesOrder() throws Exception
    {
        prefs.edit().putStringSet(HomeScreen.ROWS, Set.of("recent", "trending")).commit();
        settings();
        panel();
        View last = null;
        for (String row : List.of("recent", "watchnext", "trending", "custom:1", "custom:2"))
        {
            View here = screen.find(ROW + row);
            assertNotNull(row, here);
            assertTrue(row + " stands below the one before it", last == null || here.getTop() > last.getTop());
            last = here;
        }
        assertNull("not on Home", screen.find(ROW + "popular"));
        assertNull("its titles have no Details", screen.find(ROW + "trakt:9"));
        assertNull("that is Play Next", screen.find(ROW + "continue"));
        screen.focus("Watch Next");
        screen.picture("home-screen-02-rows");
    }

    @Test
    public void aYesPutsTheRowOnTheHomeScreen() throws Exception
    {
        settings();
        panel();
        screen.press(ROW + "watchnext");
        Intent question = question();
        assertEquals("Supernova · Watch Next", android.asked(question));
        android.allow("Supernova · Watch Next");
        answered(screen.find(ROW + "watchnext"));
        // Nothing more is asked, and what the worker has to do with the answer is done.
        Thread.sleep(300);
        screen.settle();
        assertTrue(chosen().contains("watchnext"));
        assertNotNull("the panel stays open", screen.find(ROW + "watchnext"));
        assertTrue(android.rowNames().contains("Supernova · Watch Next"));
        screen.picture("home-screen-03-row-on");
    }

    /** A busy box takes a while to put Android's question up. */
    @Test
    public void aQuestionThatIsStillOnItsWayIsNotANo() throws Exception
    {
        settings();
        panel();
        screen.press(ROW + "watchnext");
        question();
        screen.paused(true);
        for (int i = 0; i < 4; i++)
        {
            screen.pass(1500);
            Thread.sleep(50);
        }
        assertTrue("still being asked", chosen().contains("watchnext"));
        assertTrue(android.rowNames().contains("Supernova · Watch Next"));
        android.allow("Supernova · Watch Next");
        screen.paused(false);
        answered(screen.find(ROW + "watchnext"));
        Thread.sleep(300);
        screen.settle();
        assertTrue(chosen().contains("watchnext"));
        assertTrue(android.rowNames().contains("Supernova · Watch Next"));
    }

    /** A big library takes seconds to read, and every row that is turned on or off has it read again. */
    @Test
    public void nothingHereWaitsForTheLibraryToBeRead() throws Exception
    {
        settings();
        SlowLibrary slow = SlowLibrary.install();
        HomeScreen.settingChanged(app);
        slow.waitUntilRead();
        panel();
        screen.press(ROW + "watchnext");
        assertEquals("Supernova · Watch Next", android.asked(question()));
        android.allow("Supernova · Watch Next");
        answered(screen.find(ROW + "watchnext"));
        slow.done();
        assertTrue(chosen().contains("watchnext"));
    }

    /** A page that is about to be drawn holds back whatever comes after it, and it is only drawn once time goes on. */
    @Test
    public void anUpdateEndsAlsoWhileThePageIsAboutToBeDrawn() throws Exception
    {
        settings();
        fragment.requireView().requestLayout();
        HomeScreen.settingChanged(app);
        Thread.sleep(500);
        FakeHomeScreen.quiet();
    }

    @Test
    public void aNoTurnsTheSwitchOffAgainAndSaysWhy() throws Exception
    {
        settings();
        panel();
        screen.press(ROW + "watchnext");
        question();
        assertTrue("on while Android asks", chosen().contains("watchnext"));
        answered(screen.find(ROW + "watchnext"));
        screen.waitFor(() -> screen.text("Watch Next isn’t on the home screen · Android needs a yes") != null);
        screen.waitFor(() -> screen.find(ROW + "watchnext") != null);
        assertEquals(Set.of("recent"), chosen());
        assertFalse(android.rowNames().contains("Supernova · Watch Next"));
        assertTrue("the remote is where it was", screen.find(ROW + "watchnext").isFocused());
        screen.picture("home-screen-04-android-said-no");
    }

    @Test
    public void offTheRowsBelowAreQuietAndOnAgainAndroidIsAskedAboutEach() throws Exception
    {
        prefs.edit().putStringSet(HomeScreen.ROWS, Set.of("recent", "watchnext")).commit();
        settings();
        setting(HomeScreen.ON).requestFocus();
        setting(HomeScreen.ON).performClick();
        screen.settle();
        assertFalse(HomeScreen.on(app));
        assertFalse(fragment.findPreference(HomeScreen.PLAY_NEXT).isEnabled());
        assertFalse(fragment.findPreference(HomeScreen.ROWS).isEnabled());
        for (String below : List.of(HomeScreen.PLAY_NEXT, HomeScreen.ROWS))
        {
            String said = setting(below).getContentDescription().toString();
            assertTrue(said, said.contains("Turn on Supernova on the home screen first"));
        }
        setting(HomeScreen.PLAY_NEXT).requestFocus();
        screen.settle();
        screen.picture("home-screen-05-off");
        setting(HomeScreen.ON).performClick();
        screen.settle();
        assertTrue(HomeScreen.on(app));
        assertTrue(fragment.findPreference(HomeScreen.ROWS).isEnabled());
        assertEquals("Supernova · Recently Added", android.asked(question()));
        android.allow("Supernova · Recently Added");
        answered(setting(HomeScreen.ON));
        assertEquals("Supernova · Watch Next", android.asked(question()));
        answered(setting(HomeScreen.ON));
        screen.waitFor(() -> chosen().equals(Set.of("recent")));
        assertNotNull(screen.text("Watch Next isn’t on the home screen · Android needs a yes"));
    }
}
