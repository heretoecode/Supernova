package com.archos.mediacenter.video.leanback;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import org.junit.*;
import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.app.Application;
import java.util.*;
import org.json.*;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import static org.junit.Assert.*;

/** Checks discovery identity matching, release sorting and safe source labels. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewDiscoveryTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    private Entry movie(long id, String title, String date) {
        Movie movie = new Movie(id, "/film" + id, title, id, "Plot", 2024, 7, "", null, 100000, 0, 0, 0, false, false,
            false, false, id, 0, 1920, 1080, null, null, null, null, 0, 1, 1000, 0);
        Entry e = new Entry(movie, id, 0, "Drama");
        e.releaseDate = date;
        return e;
    }

    @Test
    public void chartsMatchIdsNotNamesAndKeepFilmShowNamespacesSeparate() throws Exception {
        PreviewDiscovery charts = new PreviewDiscovery();
        PreviewDiscovery.parse(
            new JSONArray("[{\"movie\":{\"ids\":{\"tmdb\":12}}},{\"movie\":{\"ids\":{\"tmdb\":99}}}]"), "movie",
            charts.trending, 0);
        Snapshot s = new Snapshot();
        s.movies.add(movie(12, "Match", "2024-01-01"));
        s.movies.add(movie(13, "Same title", "2024-01-02"));
        Entry show = new Entry(new Tvshow(12, "Match", null, 1, 1, 0, "/show"), 0, 12, "Drama");
        show.onlineId = 12;
        s.shows.add(show);
        assertEquals(1, charts.matches(s, true).size());
        assertEquals(12, charts.matches(s, true).get(0).onlineId);
    }

    @Test
    public void releaseSortUsesActualDateAndBothDirections() {
        Entry a = movie(1, "Zulu", "2024-01-01"), b = movie(2, "Alpha", "2024-12-31");
        assertSame(a, LibraryArrangement.sortEntries(Arrays.asList(a, b), 2, true, new PreviewDiscovery()).get(0));
        assertSame(b, LibraryArrangement.sortEntries(Arrays.asList(a, b), 2, false, new PreviewDiscovery()).get(0));
    }

    @Test
    public void unrankedTitlesStayAfterRankedInEitherOrder() {
        Entry a = movie(1, "A", ""), b = movie(2, "B", ""), c = movie(3, "C", "");
        PreviewDiscovery charts = new PreviewDiscovery();
        charts.trending.put("movie:1", 0);
        charts.trending.put("movie:2", 1);
        assertSame(c, LibraryArrangement.sortEntries(Arrays.asList(c, b, a), 3, true, charts).get(2));
        assertSame(c, LibraryArrangement.sortEntries(Arrays.asList(c, b, a), 3, false, charts).get(2));
    }

    /** 0.161.2: every title's genres were taken apart for one title's More Like This, on the page's own thread. */
    @Test
    public void moreLikeThisInABigLibrary() {
        Snapshot library = BigLibrary.of(BigLibrary.FILMS, BigLibrary.SHOWS, 1);
        Entry drama = library.movies.stream().filter(e -> e.genres.equals("Drama")).findFirst().get();
        PreviewDiscovery.similar(drama, library);
        long before = WorkDone.nanos();
        java.util.List<Entry> found = PreviewDiscovery.similar(drama, library);
        long took = WorkDone.nanos() - before;
        assertTrue(found.stream().allMatch(e -> e.genres.contains("Drama")));
        // Two of the five kinds of genres have Drama in them, and the film itself is left out.
        org.junit.Assert.assertEquals((BigLibrary.FILMS + BigLibrary.SHOWS) * 2 / 5 - 1, found.size());
        System.out.println("more like this: " + took / 1_000 + " µs");
        assertTrue(took / 1_000_000 + " ms", took < 30_000_000L);
    }

    @Test
    public void emptyGenreDoesNotInventRecommendations() {
        Snapshot s = new Snapshot();
        s.movies.add(movie(1, "A", ""));
        Entry blank = new Entry(s.movies.get(0).media, 0, 0, "");
        assertTrue(PreviewDiscovery.similar(blank, s).isEmpty());
    }

    @Test
    public void sourceLabelsNeverExposeEmbeddedCredentials() {
        String label = PreviewMoviePage.source(
            Uri.parse("smb://user:password@server/film.mkv"));
        assertEquals("NAS / SMB", label);
    }
}
