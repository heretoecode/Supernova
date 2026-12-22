package com.archos.mediacenter.video.leanback.screensaver;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.Settings;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Order;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Title;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The screensaver's choices, its order of pictures and the way to Android's own chooser. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class ScreensaverTest
{
    static Title title(String name, String facts)
    {
        return new Title(null, Uri.parse("file:///pictures/" + name.replace(' ', '-') + ".jpg"), name, facts);
    }

    private static List<Title> titles(int count)
    {
        List<Title> titles = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            titles.add(title("Title " + i, "Movie"));
        }
        return titles;
    }

    private static SharedPreferences prefs()
    {
        SharedPreferences prefs = RuntimeEnvironment.getApplication().getSharedPreferences("screensaver", 0);
        prefs.edit().clear().commit();
        return prefs;
    }

    @Test
    public void everyTitleComesOnceBeforeAnyComesAgain()
    {
        for (int seed = 0; seed < 50; seed++)
        {
            Order order = new Order(titles(7), new Random(seed));
            Title before = null;
            for (int round = 0; round < 4; round++)
            {
                Set<Title> seen = new HashSet<>();
                for (int i = 0; i < 7; i++)
                {
                    Title next = order.next();
                    assertNotSame("The same picture twice running", before, next);
                    assertTrue("Twice in one round", seen.add(next));
                    before = next;
                }
            }
        }
    }

    @Test
    public void oneTitleOrNoneIsNoTrouble()
    {
        assertNull(new Order(titles(0), new Random(1)).next());
        Order one = new Order(titles(1), new Random(1));
        assertNotNull(one.next());
        assertNotNull(one.next());
    }

    private static Entry film(int year, Uri backdrop)
    {
        Movie movie = new Movie(year, "/films/a.mkv", "The Quiet Coast", year, "", year, 7, "", null, 5400000, 0, 0, 0,
                                false, false, false, false, 1, 1, 1920, 1080, "", null, null, null, 0, 1, 1000, 0);
        Entry entry = new Entry(movie, 1, 0, "Drama");
        entry.backdrop = backdrop;
        return entry;
    }

    private static Entry show(String name, Uri backdrop)
    {
        Entry entry = new Entry(new Tvshow(9, name, null, 2, 12, 0, "/tv/" + name), 1, 9, "Drama");
        entry.backdrop = backdrop;
        return entry;
    }

    @Test
    public void filmsShowsOrBothWithAPictureOfTheirOwn()
    {
        Snapshot library = new Snapshot();
        library.movies.add(film(2019, Uri.parse("file:///backdrops/1.jpg")));
        library.movies.add(film(2020, null));
        library.shows.add(show("Slow Harbour", Uri.parse("file:///backdrops/2.jpg")));
        library.shows.add(show("No Picture Yet", null));
        List<Title> films = Screensaver.titles(library, Screensaver.FILMS);
        assertEquals(1, films.size());
        assertEquals("The Quiet Coast", films.get(0).name);
        assertEquals("Movie · 2019", films.get(0).facts);
        List<Title> shows = Screensaver.titles(library, Screensaver.TV);
        assertEquals(1, shows.size());
        assertEquals("Slow Harbour", shows.get(0).name);
        assertTrue(shows.get(0).facts, shows.get(0).facts.startsWith("TV show"));
        assertEquals(2, Screensaver.titles(library, Screensaver.BOTH).size());
        assertEquals(0, Screensaver.titles((Snapshot) null, Screensaver.BOTH).size());
    }

    @Test
    public void factsSayTheKindAndTheYearWhenItIsKnown()
    {
        assertEquals("TV show · 2022", Screensaver.facts(true, 2022));
        assertEquals("Movie · 2019", Screensaver.facts(false, 2019));
        assertEquals("Movie", Screensaver.facts(false, 0));
    }

    @Test
    public void choicesHaveTheirApprovedDefaultsAndSurviveAnythingElse()
    {
        SharedPreferences prefs = prefs();
        assertEquals(Screensaver.BOTH, Screensaver.shows(prefs));
        assertEquals(20000, Screensaver.everyMs(prefs));
        assertTrue(Screensaver.words(prefs));
        prefs.edit().putString(Screensaver.SHOWS, Screensaver.TV).putString(Screensaver.EVERY, "30").commit();
        assertEquals(Screensaver.TV, Screensaver.shows(prefs));
        assertEquals(30000, Screensaver.everyMs(prefs));
        prefs.edit().putString(Screensaver.SHOWS, "?").putString(Screensaver.EVERY, "0").commit();
        assertEquals(Screensaver.BOTH, Screensaver.shows(prefs));
        assertEquals(20000, Screensaver.everyMs(prefs));
    }

    @Test
    public void openAndroidSettingsGoesToAndroidsOwnChooser()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Screensaver.openAndroidSettings(activity);
        Intent opened = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(Settings.ACTION_DREAM_SETTINGS, opened.getAction());
        assertNull(ShadowDialog.getLatestDialog());
    }

    @Test
    public void aTvWithoutThatPageSaysWhereToChooseIt()
    {
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true);
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Screensaver.openAndroidSettings(activity);
        Dialog notice = ShadowDialog.getLatestDialog();
        assertNotNull("Nothing said", notice);
        assertTrue(notice.isShowing());
        assertNotNull(ScreensaverViewTest.words(notice.getWindow().getDecorView(), Screensaver.NO_CHOOSER));
        notice.dismiss();
    }
}
