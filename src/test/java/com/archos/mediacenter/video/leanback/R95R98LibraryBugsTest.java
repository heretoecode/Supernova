package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Library bugs (REVIEW_0158_25 R95–R98): a show watched to the end shows as watched even when its own counts say 0,
 * held Down waits only for a row that is not built, background refreshes are weekly and wait while a video plays, and
 * the library read indexes history once instead of per show.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R95R98LibraryBugsTest
{
    /** The pages' cards ask the picture loader for artwork; the test application has none until one is set. */
    @Before
    public void pictureLoader()
    {
        try
        {
            com.squareup.picasso.Picasso.get();
        }
        catch (IllegalStateException none)
        {
            com.squareup.picasso.Picasso.setSingletonInstance(new com.squareup.picasso.Picasso.Builder(
                org.robolectric.RuntimeEnvironment.getApplication()).build());
        }
    }

    private static Entry show(long id, int episodes, int watched, int counted, int countedWatched)
    {
        Entry e = new Entry(new Tvshow(id, "Series " + id, null, 1, episodes, watched, "/fixture/tv/" + id), id, id,
                            "Drama");
        e.episodes = counted;
        e.watchedEpisodes = countedWatched;
        return e;
    }

    @Test
    public void r95AShowWatchedToTheEndIsWatchedWhenItsOwnCountsSayNothing()
    {
        Entry finished = show(1, 0, 0, 8, 8);
        assertTrue(LibraryPageModel.watched(finished));
        assertTrue(LibraryPageModel.started(finished));
        assertEquals(1f, LibraryPageModel.badge(finished), 0.001f);
        Entry halfway = show(2, 0, 0, 8, 4);
        assertFalse(LibraryPageModel.watched(halfway));
        assertEquals(0.5f, LibraryPageModel.badge(halfway), 0.001f);
        Entry untouched = show(3, 6, 0, 6, 0);
        assertFalse(LibraryPageModel.started(untouched));
        assertEquals(0f, LibraryPageModel.badge(untouched), 0.001f);
        // The show's own counts still win when they are there.
        Entry own = show(4, 10, 10, 0, 0);
        assertTrue(LibraryPageModel.watched(own));
    }

    @Test
    public void r95TvShowsPageShowsTheWatchedShows() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            Snapshot s = new Snapshot();
            s.shows.addAll(Arrays.asList(show(1, 0, 0, 8, 8), show(2, 0, 0, 8, 4), show(3, 6, 0, 6, 0),
                                         show(4, 10, 10, 10, 0)));
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(s);
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setTab(2);
            nav.selectTab(2);
            for (int i = 0; i < 6; i++)
            {
                PreviewPagesTest.layout(nav);
            }
            PreviewAsyncFixtures.drain();
            PreviewPagesTest.capture(nav, "r95-tv-watched");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void r96AHeldPressWaitsOnlyForARowThatIsNotBuilt()
    {
        assertFalse(RowBuiltAhead.mustWait(true, true, true, false));
        assertTrue(RowBuiltAhead.mustWait(true, true, false, false));
        assertTrue(RowBuiltAhead.mustWait(true, true, true, true));
        assertFalse(RowBuiltAhead.mustWait(true, false, false, false));
        assertFalse(RowBuiltAhead.mustWait(false, true, false, true));
        assertEquals(2, RowBuiltAhead.ROWS);
    }

    @Test
    public void r97RefreshesAreWeeklyAndWaitWhileAVideoPlays()
    {
        assertEquals(7L * 24 * 60 * 60 * 1000, PreviewEnrichmentQueue.STALE);
        assertEquals(0, PreviewEnrichmentQueue.backgroundWait(0, false));
        assertEquals(1500, PreviewEnrichmentQueue.backgroundWait(1500, false));
        assertEquals(PreviewEnrichmentQueue.PLAYING_WAIT_MS, PreviewEnrichmentQueue.backgroundWait(0, true));
        assertEquals(90_000, PreviewEnrichmentQueue.backgroundWait(90_000, true));
    }

    @Test
    public void r98HistoryIsIndexedOnceForEveryShowWithThatId()
    {
        Map<Long, List<Long>> byOnline = new HashMap<>();
        byOnline.put(500L, new ArrayList<>(Arrays.asList(10L, 11L)));
        byOnline.put(600L, new ArrayList<>(Arrays.asList(20L)));
        Set<Long> started = new HashSet<>();
        Map<Long, Set<String>> completed = new HashMap<>();
        Map<Long, Long> times = new HashMap<>();
        ViewingHistory.Record done = new ViewingHistory.Record(true, true, 0, 100, 1, 4000);
        ViewingHistory.Record begun = new ViewingHistory.Record(false, true, 30, 100, 1, 0);
        ViewingHistory.Record nothing = new ViewingHistory.Record(false, false, 0, 100, 1, 0);
        PreviewLibraryLoader.indexHistory("tmdb:tv:500:1:2", done, byOnline, started, completed, times);
        PreviewLibraryLoader.indexHistory("tmdb:tv:600:1:1", begun, byOnline, started, completed, times);
        PreviewLibraryLoader.indexHistory("tmdb:tv:700:1:1", done, byOnline, started, completed, times);
        PreviewLibraryLoader.indexHistory("tmdb:movie:500", done, byOnline, started, completed, times);
        PreviewLibraryLoader.indexHistory("tmdb:tv:x:1", done, byOnline, started, completed, times);
        PreviewLibraryLoader.indexHistory("tmdb:tv:500:1:3", nothing, byOnline, started, completed, times);
        assertEquals(new HashSet<>(Arrays.asList(10L, 11L, 20L)), started);
        assertEquals(new HashSet<>(Arrays.asList("1:2")), completed.get(10L));
        assertEquals(new HashSet<>(Arrays.asList("1:2")), completed.get(11L));
        assertFalse(completed.containsKey(20L));
        assertEquals(4000L, (long) times.get(11L));
        assertEquals(8, PreviewLibraryLoader.HOME_METADATA_AHEAD);
    }
}
