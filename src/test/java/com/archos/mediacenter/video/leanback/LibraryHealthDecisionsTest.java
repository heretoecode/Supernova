package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** #388 (R459): when a file is away, when it is missing, and when the library needs a look. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class LibraryHealthDecisionsTest
{
    private final Context context = RuntimeEnvironment.getApplication();
    private final SharedPreferences health =
        context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, Context.MODE_PRIVATE);

    @Before
    @After
    public void nothingKnown()
    {
        health.edit().clear().commit();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }

    private static Entry film(long id, Uri poster, String plot)
    {
        Movie film = new Movie(id, "smb://nas.example/films/" + id + ".mkv", "Blue Harbour", 1, plot, 2024, 7f, "",
                               poster, 5_400_000, 0, 0, 0, false, false, false, false, 1, 0, 1920, 1080, "", "", null,
                               null, 0, 1, 1000, 0);
        return new Entry(film, 0, 0, "");
    }

    private static Snapshot library(Entry... entries)
    {
        Snapshot library = new Snapshot();
        library.technical.addAll(java.util.List.of(entries));
        return library;
    }

    @Test
    public void onlyAnUnfinishedTitleAMissingFileOrAnUnknownOneNeedsALook()
    {
        Uri poster = Uri.parse("file:///fixture/poster.jpg");
        assertFalse(LibraryHealth.needsAttention(context, library()));
        assertFalse(LibraryHealth.needsAttention(context, library(film(1, poster, "A lighthouse."))));
        assertTrue("no poster", LibraryHealth.needsAttention(context, library(film(1, null, "A lighthouse."))));
        assertTrue("no story", LibraryHealth.needsAttention(context, library(film(1, poster, "  "))));
        assertTrue("no story", LibraryHealth.needsAttention(context, library(film(1, poster, null))));
        assertTrue("one of two", LibraryHealth.needsAttention(
            context, library(film(1, poster, "A lighthouse."), film(2, null, "A lighthouse."))));
        Snapshot unmatched = library();
        unmatched.unmatched.add(film(3, poster, "A lighthouse."));
        assertTrue(LibraryHealth.needsAttention(context, unmatched));
        health.edit().putString("media:9", "gone.mkv").commit();
        assertTrue(LibraryHealth.needsAttention(context, library()));
    }

    @Test
    public void anotherDriveOrAnotherFileChangesNothing()
    {
        Movie film = (Movie) film(1, null, "").media;
        health.edit().putBoolean("offline:smb://nas.example/filmstrips", true).putString("media:11", "x").commit();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals(LibraryHealth.State.AVAILABLE, LibraryHealth.state(context, film));
    }

    @Test
    public void theReportListsWhatIsAwayAndWhatIsGoneInOrder()
    {
        health.edit()
            .putBoolean("offline:smb://nas.example/shows", true)
            .putBoolean("offline:smb://nas.example/films", true)
            .putString("media:4", "b.mkv")
            .putString("media:9", "a.mkv")
            .putString("media:12", "c.mkv")
            .putString("somethingelse", "d.mkv")
            .commit();
        String report = LibraryHealth.report(context);
        assertTrue(report, report.contains(
            "Sources offline: 2\nsmb://nas.example/films\nsmb://nas.example/shows\n\nConfirmed missing: 3\n"
            + "a.mkv\nb.mkv\nc.mkv"));
        assertFalse(report, report.contains("d.mkv"));
    }

    @Test
    public void everyStateHasItsWords()
    {
        assertEquals("Source offline", LibraryHealth.message(LibraryHealth.State.SOURCE_OFFLINE));
        assertEquals("Missing media", LibraryHealth.message(LibraryHealth.State.MISSING));
        assertEquals("Available", LibraryHealth.message(LibraryHealth.State.AVAILABLE));
    }
}
