package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * R342 (SEARCH.md, `search-v6/tv/11`): OK on a genre, a person or a recent search leads to what it finds. The remote
 * goes to the first result, or to the keyboard when nothing was found; never to the top bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R342SearchFocusTest
{
    private static final List<String> PRESSED = Arrays.asList("search.genre.Drama", "search.person.Theo",
                                                              "search.recent.Slow Burn");
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewSearch search;
    private TopNavigation nav;

    @Before
    public void open()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException none)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit().clear()
            .putBoolean("supernova_onboarding_complete", true)
            .putString("preview_search_recent", "Slow Burn").commit();
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private void press(String tag)
    {
        search = new PreviewSearch(host.get(), 0, null);
        nav = new TopNavigation(host.get(), search, tab -> {
        }, () -> true);
        nav.selectTab(5);
        host.get().setContentView(nav);
        PreviewSearchTestAccess.landing(search, Review0158cSearchTest.GENRES, Review0158cSearchTest.PEOPLE);
        Review0158Fixture.settle(nav);
        View card = search.findViewWithTag(tag);
        assertNotNull(tag, card);
        assertTrue(card.requestFocus());
        card.performClick();
        // Its own search starts a quarter of a second later; the results of these tests come before it.
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
        assertTrue("on the card while it looks", card.hasFocus());
    }

    private static Movie film(long id, String name)
    {
        return new Movie(id, "/storage/Films/" + name + ".mkv", name, id, "", 2025, 0, "", null, 6720000, 0, 0, 0,
                         false, false, false, false, id, 0, 1920, 1080, null, null, null, null, 0, 1, 1000, 0);
    }

    @Test
    public void itsResultsHaveTheRemote() throws Exception
    {
        for (String tag : PRESSED)
        {
            press(tag);
            PreviewSearchTestAccess.results(search, "found", Arrays.asList(film(11, "The Glass Orchard"),
                                                                           film(12, "Harbour Lights")), null);
            assertTrue(tag + ": not in the top bar for a moment", search.hasFocus());
            Review0158Fixture.settle(nav);
            View focus = nav.findFocus();
            assertNotNull(tag, focus);
            RecyclerView list = list(focus);
            assertNotNull(tag + ": " + focus.getTag(), list);
            assertEquals(tag, 0, list.getChildAdapterPosition(list.findContainingItemView(focus)));
            assertNotNull(tag, Review0158Fixture.anyText(list.findContainingItemView(focus), "The Glass Orchard"));
        }
    }

    @Test
    public void withNothingFoundTheKeyboardHasIt() throws Exception
    {
        for (String tag : PRESSED)
        {
            press(tag);
            PreviewSearchTestAccess.results(search, "nothing", Arrays.asList(), null);
            Review0158Fixture.settle(nav);
            View focus = nav.findFocus();
            assertNotNull(tag, focus);
            assertTrue(tag + ": " + focus.getTag(), String.valueOf(focus.getTag()).contains("keyboard"));
        }
    }

    /** Someone who has gone elsewhere while it looked stays there. */
    @Test
    public void aRemoteThatWentToTheKeyboardStaysThere() throws Exception
    {
        press("search.genre.Drama");
        search.focusQuery();
        View key = nav.findFocus();
        PreviewSearchTestAccess.results(search, "found", Arrays.asList(film(11, "The Glass Orchard")), null);
        Review0158Fixture.settle(nav);
        assertSame(key, nav.findFocus());
    }

    private static RecyclerView list(View view)
    {
        View at = view;
        while (at != null && !(at instanceof RecyclerView))
        {
            at = at.getParent() instanceof ViewGroup ? (ViewGroup) at.getParent() : null;
        }
        return (RecyclerView) at;
    }
}
