package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.squareup.picasso.Picasso;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Brief H item 28/28b (R145, R146, R153, R187, R188): the landing with its genre cards and people, and the results
 * split in two: In your library above (its own list, count on the right of its heading), Stream more from … below.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R153SearchSplitTest
{
    @Before
    public void setUp()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .clear()
            .putString("preview_search_recent", "Tidelands of the Northern Coast\nSlow Burn")
            .commit();
    }

    private static Movie movie(long id, String name, int year)
    {
        return new Movie(id, "/storage/Films/" + name + ".mkv", name, id, "", year, 0, "", null, 6720000, 0, 0, 0,
                         false, false, false, false, id, 0, 1920, 1080, null, null, null, null, 0, 1, 1000, 0);
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void landingThenSplitResults() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            TopNavigation nav = new TopNavigation(host.get(), search, n -> {
            }, () -> true);
            nav.selectTab(5);
            host.get().setContentView(nav);
            PreviewSearchTestAccess.landing(search, Review0158cSearchTest.GENRES, Review0158cSearchTest.PEOPLE);
            Review0158Fixture.settle(nav);
            assertNotNull(search.findViewWithTag("search.genre.shade"));
            TextView genre = (TextView) search.findViewWithTag("search.genre.name");
            assertNotNull("R187: the genre's icon before its name", genre.getCompoundDrawablesRelative()[0]);
            PreviewPagesTest.capture(nav, "r145-search-landing");

            Tvshow show = new Tvshow(7, "Tidelands of the Northern Coast", null, 4, 40, 12, "/storage/TV/Tidelands");
            List<Object> media = Arrays.asList(show, movie(11, "The Glass Orchard", 2025),
                                               movie(12, "Harbour Lights", 2019), movie(13, "Slow Burn", 2021));
            PreviewSearchTestAccess.results(search, "tide", media, null);
            PreviewSearchTestAccess.loading(search, PreviewSearchTestAccess.heading("The Glass Orchard", false));
            Review0158Fixture.settle(nav);
            View library = search.findViewWithTag("search.library");
            View streaming = search.findViewWithTag("search.streaming");
            assertEquals(View.VISIBLE, library.getVisibility());
            assertEquals("R153: streaming has its own part below", View.VISIBLE, streaming.getVisibility());
            assertTrue("Library above streaming", library.getBottom() <= streaming.getTop() + 1);
            assertEquals("three rows of the library, and none cut", 3,
                         PreviewSearchTestAccess.wholeRows(((ViewGroup) library).getChildAt(1)).size());
            TextView count = (TextView) search.findViewWithTag("search.library.count");
            assertEquals("4 titles", count.getText().toString());
            assertNotNull("R146: a real heading", Review0158Fixture.anyText(search, "In your library"));
            assertNotNull(Review0158Fixture.anyText(search, "Looking on your services"));
            PreviewPagesTest.capture(nav, "r153-search-split");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
