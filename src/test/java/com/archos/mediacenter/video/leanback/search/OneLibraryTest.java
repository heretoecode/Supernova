package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import android.app.Activity;
import android.app.Application;
import android.database.Cursor;
import android.os.Bundle;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.people.People;

import com.archos.mediaprovider.video.LibraryCount;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * #284, #286 (check 8): the library is in memory once. Search had a second set of every film and episode, and a read
 * that found nothing new put another whole library beside the one the pages showed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class OneLibraryTest
{
    private static final String FILM = "smb://nas/films/Harbour Lights (2001).mkv";
    private static final String FIRST = "smb://nas/tv/Greenwood/Greenwood S01E01.mkv";
    private static final String SECOND = "smb://nas/tv/Greenwood/Greenwood S01E02.mkv";

    @Before
    public void aLibrary()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.invalidateHistoryCache(RuntimeEnvironment.getApplication());
        RealLibrary.empty();
        RealLibrary.folders("smb://nas/tv", "smb://nas/films");
        RealLibrary.film(FILM, "Harbour Lights", 501);
        RealLibrary.episode(FIRST, "Greenwood", 700, 1, 1);
        RealLibrary.episode(SECOND, "Greenwood", 700, 1, 2);
        LibraryChanges.watch(RuntimeEnvironment.getApplication());
        LibraryChanges.changed();
    }

    @After
    public void close() throws Exception
    {
        SearchIndex.release();
        PreviewAsyncFixtures.drain();
    }

    private static Snapshot read()
    {
        PreviewLibraryLoader loader = new PreviewLibraryLoader(RuntimeEnvironment.getApplication());
        try (Cursor rows = loader.loadInBackground())
        {
            assertNotNull(rows);
        }
        return loader.snapshot;
    }

    private static int reads()
    {
        AtomicInteger reads = ReflectionHelpers.getStaticField(PreviewLibraryLoader.class, "READS");
        return reads.get();
    }

    @Test
    public void searchLooksThroughTheLibrarysOwnTitles() throws Exception
    {
        Map<Long, Video> library = new HashMap<>();
        for (Entry file : read().technical)
        {
            library.put(((Video) file.media).getId(), (Video) file.media);
        }
        Activity host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().get();
        PreviewSearch search = new PreviewSearch(host, VideoSearchActivity.SEARCH_MODE_ALL, new Bundle());
        search.warmIndex();
        ExecutorService worker = ReflectionHelpers.getField(search, "worker");
        worker.submit(() -> { }).get(60, TimeUnit.SECONDS);
        SearchIndex<PreviewSearch.Indexed> index = SearchIndex.kept("videos:" + VideoSearchActivity.SEARCH_MODE_ALL);
        assertNotNull(index);
        assertEquals(3, index.entries.size());
        for (SearchIndex.Entry<PreviewSearch.Indexed> title : index.entries)
        {
            assertSame(library.get(title.item.video.getId()), title.item.video);
        }
        assertEquals(1, index.search("harbour").size());
        assertEquals(2, index.search("part").size());
    }

    @Test
    public void aReadThatFindsNothingNewKeepsTheLibraryThatIsThere() throws Exception
    {
        Snapshot first = read();
        int reads = reads();
        LibraryChanges.changed();
        assertSame("a notice, and nothing in the library is different (#333)", first, read());
        assertEquals("it wasn't read", reads, reads());
        Thread worker = new Thread(() -> LibraryCount.raise(RuntimeEnvironment.getApplication()));
        worker.start();
        worker.join();
        LibraryChanges.changed();
        assertSame("something was counted, and it reads the same", first, read());
        assertEquals("it was read", reads + 1, reads());
        RealLibrary.stopped(FILM, 5_400_000, 1_800_000);
        LibraryChanges.changed();
        assertNotSame("a film was begun", first, read());
    }

    @Test
    public void whatEpisodesHaveInCommonIsKeptOnce()
    {
        PreviewSearchText.Words words = new PreviewSearchText.Words();
        List<String> people = List.of("Jo Hart, Mara Ellison", "Sam Reed");
        PreviewSearchText.Fields one = new PreviewSearchText.Fields(List.of("Greenwood", "Part 1"), people, List.of(),
                                                                    0, words);
        PreviewSearchText.Fields two = new PreviewSearchText.Fields(List.of(new String("Greenwood"), "Part 2"),
                                                                    List.copyOf(people), List.of(), 0, words);
        assertSame(one.people, two.people);
        assertSame(one.titles[0], two.titles[0]);
    }
}
