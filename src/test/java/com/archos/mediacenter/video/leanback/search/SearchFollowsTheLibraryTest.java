package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Bundle;
import android.os.Looper;
import android.widget.EditText;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.leanback.LibraryActions;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.leanback.Removal;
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

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/** The audit's loose end: what Search shows after a title of its results was marked as watched, or removed. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class SearchFollowsTheLibraryTest
{
    private static final String LIGHTS = "smb://nas/films/Harbour Lights (2001).mkv";
    private static final String NIGHTS = "smb://nas/films/Harbour Nights (2001).mkv";
    private Application app;
    private PeopleScreen page;
    private PreviewSearch search;

    @Before
    public void twoFilmsFound() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.invalidateHistoryCache(app);
        SearchIndex.release();
        RealLibrary.empty();
        RealLibrary.tellsAsAndroidDoes();
        RealLibrary.folders("smb://nas/films");
        RealLibrary.film(LIGHTS, "Harbour Lights", 501);
        RealLibrary.film(NIGHTS, "Harbour Nights", 502);
        LibraryChanges.watch(app);
        LibraryChanges.changed();
        page = new PeopleScreen("home", new Snapshot());
        search = new PreviewSearch(page.activity(), VideoSearchActivity.SEARCH_MODE_ALL, new Bundle());
        page.show(search);
        search.resumed();
        EditText query = ReflectionHelpers.getField(search, "query");
        query.setText("harbour");
        until("both are found", () -> titles().equals(List.of("Harbour Lights", "Harbour Nights")));
    }

    @After
    public void close() throws Exception
    {
        page.close();
        SearchIndex.release();
    }

    private void until(String what, BooleanSupplier so) throws InterruptedException
    {
        long end = System.nanoTime() + 20_000_000_000L;
        while (!so.getAsBoolean())
        {
            assertTrue(what + ": " + titles(), System.nanoTime() < end);
            Thread.sleep(5);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(50));
        }
    }

    private List<Video> found()
    {
        List<?> items = ReflectionHelpers.getField(search, "items");
        return items.stream().map(item -> (Video) ReflectionHelpers.getField(item, "video"))
            .filter(video -> video != null).collect(Collectors.toList());
    }

    private List<String> titles()
    {
        return found().stream().map(Video::getName).collect(Collectors.toList());
    }

    @Test
    public void aTitleMarkedOnItsOwnPageIsMarkedInSearch() throws Exception
    {
        assertFalse(found().get(0).isWatched());
        search.paused();
        LibraryActions.markWatched(app, found().get(0), true);
        search.resumed();
        until("marked", () -> found().size() == 2 && found().get(0).isWatched());
        assertFalse("the other isn't", found().get(1).isWatched());
        page.picture("search-after-marking-watched");
    }

    @Test
    public void aTitleRemovedGoesFromSearchAndUndoBringsItBack() throws Exception
    {
        Removal.from(page.activity(), found().get(0));
        until("gone", () -> titles().equals(List.of("Harbour Nights")));
        page.picture("search-after-removing");
        page.settle();
        assertEquals(List.of("Harbour Nights"), titles());
        page.pressText("Undo");
        until("back", () -> titles().equals(List.of("Harbour Lights", "Harbour Nights")));
    }
}
