package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.List;

/**
 * Whether a page has to be drawn again after the library was read: told by numbers, without writing the library out,
 * and a show's card follows the episode that was just watched.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class LibraryMarkTest
{
    private static final long MEGABYTE = 1024 * 1024;

    private PeopleScreen page;

    @Before
    public void setUp()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        PeopleScreen.ready();
        People.reread();
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
    }

    @Test
    public void aLibraryReadAgainUnchangedCostsNextToNoMemory() throws Exception
    {
        PreviewAsyncFixtures.holdLookUps();
        Snapshot library = BigLibrary.of(BigLibrary.FILMS, BigLibrary.SHOWS, BigLibrary.EPISODES);
        Snapshot again = BigLibrary.of(BigLibrary.FILMS, BigLibrary.SHOWS, BigLibrary.EPISODES);
        Activity host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().get();
        PreviewPages pages = new PreviewPages(host, (holder, item) -> {
        });
        pages.setSnapshot(library);
        long before = BigLibrary.asked();
        pages.setSnapshot(again);
        long used = BigLibrary.asked() - before;
        PreviewAsyncFixtures.drain();
        System.out.println("MEMORY to see that 60,000 videos are the same: " + used / 1024 + " KB");
        assertTrue(used / MEGABYTE + " MB", used < 2 * MEGABYTE);
    }

    private static Entry episode(int number, int resume)
    {
        long id = 10 + number;
        Episode episode = new Episode(id, id, 1, number, "Chapter " + number, 0, 0, "", "", "Harbour Lights",
                                      "/fixture/S1E" + number + ".mkv", null, null, 1800000, resume, 0, 0, false, false,
                                      false, false, 1, resume == 0 ? 0 : 1_700_000_000L, 1920, 1080, "AAC", "h264",
                                      null, null, 0, 1, 1000);
        return new Entry(episode, 1, 8, "Drama");
    }

    /** Four episodes, the first so many of them watched and the next one begun. */
    private static Snapshot harbourLights(int watched)
    {
        List<Entry> videos = new ArrayList<>();
        for (int number = 1; number <= 4; number++)
        {
            videos.add(episode(number, number <= watched ? -2 : number == watched + 1 ? 600_000 : 0));
        }
        // The library's own count of what was watched comes with the show; here it is the older, slower one: none.
        Tvshow show = new Tvshow(8, "Harbour Lights", null, 1, 4, 0, null);
        return PreviewLibraryLoader.build(videos, List.of(new Entry(show, 1, 8, "Drama")));
    }

    @Test
    public void aShowsCardFollowsTheEpisodeJustWatched() throws Exception
    {
        page = new PeopleScreen("tv", harbourLights(1));
        assertEquals(1, page.count("S1 E2 · 3 of 4 left"));
        page.pages.setSnapshot(harbourLights(2));
        page.settle();
        assertEquals(1, page.count("S1 E3 · 2 of 4 left"));
        assertEquals("nothing of before is left", 0, page.count("S1 E2"));
    }

    /** An episode that says how often its facts were gone through. */
    private static final class Read extends Episode
    {
        private int times;

        Read()
        {
            super(90, 90, 1, 9, "Chapter 9", 0, 0, "", "", "Harbour Lights", "/fixture/S1E9.mkv", null, null, 1800000,
                  0, 0, 0, false, false, false, false, 1, 0, 1920, 1080, "AAC", "h264", null, null, 0, 1, 1000);
        }

        @Override
        public String getDescriptionBody()
        {
            times++;
            return super.getDescriptionBody();
        }
    }

    /** Check 4 (speed): ten thousand titles were summed up a second time, on the screen's own thread. */
    @Test
    public void aNewReadingBringsItsOwnSumAndAChangeOnTheSameOneIsStillSeen() throws Exception
    {
        page = new PeopleScreen("tv", harbourLights(1));
        Snapshot next = harbourLights(2);
        Read episode = new Read();
        next.technical.add(new Entry(episode, 1, 8, "Drama"));
        next.mark = LibraryMark.of(next);
        episode.times = 0;
        page.pages.setSnapshot(next);
        assertEquals("summed up as it was read, and not again", 0, episode.times);
        page.settle();
        assertEquals(1, page.count("S1 E3 · 2 of 4 left"));

        next.shows.get(0).sortTitle = "Lights, Harbour";
        episode.times = 0;
        page.pages.setSnapshot(next);
        assertTrue("one changed where it stands is looked through", episode.times > 0);
        long now = ReflectionHelpers.getField(page.pages, "snapshotMark");
        assertNotEquals("and the page has noticed", next.mark, now);
    }

    @Test
    public void everyFactOnACardCounts()
    {
        Entry before = episode(1, 0);
        assertEquals(LibraryMark.of(before), LibraryMark.of(episode(1, 0)));
        assertNotEquals("begun", LibraryMark.of(before), LibraryMark.of(episode(1, 600_000)));
        assertNotEquals("another", LibraryMark.of(before), LibraryMark.of(episode(2, 0)));
        for (String fact : List.of("resolution", "audio", "codec", "hdr", "tagline", "secondary", "releaseDate"))
        {
            Entry changed = episode(1, 0);
            ReflectionHelpers.setField(changed, fact, "4K");
            assertNotEquals(fact, LibraryMark.of(before), LibraryMark.of(changed));
        }
        Entry matched = episode(1, 0);
        matched.homeMetadata = new SharedMetadata.Facts();
        long without = LibraryMark.of(matched);
        assertNotEquals("its facts", LibraryMark.of(before), without);
        matched.homeMetadata.rating = 7.5;
        assertNotEquals("the rating", without, LibraryMark.of(matched));
        matched.homeMetadata.rating = 0;
        matched.homeMetadata.technical.add("4K");
        assertNotEquals("a badge", without, LibraryMark.of(matched));
    }

    @Test
    public void theOrderOfTheTitlesCounts()
    {
        List<Entry> one = List.of(episode(1, 0), episode(2, 0));
        List<Entry> other = List.of(episode(2, 0), episode(1, 0));
        assertNotEquals(LibraryMark.with(0, one), LibraryMark.with(0, other));
        assertNotEquals("a row more", LibraryMark.with(0, one), LibraryMark.with(0, one.subList(0, 1)));
    }
}
