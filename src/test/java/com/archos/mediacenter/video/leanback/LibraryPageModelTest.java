package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryColumns.Column;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** #388 (R459): the library pages' sums and words, each on both sides of where it changes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class LibraryPageModelTest
{
    private static final int MINUTE = 60_000;

    private static Entry film(int year, int minutes, int resumeMs)
    {
        Movie film = new Movie(1, "/fixture/film.mkv", "Blue Harbour", 1, "", year, 7f, "", null, minutes * MINUTE,
                               resumeMs, 0, 0, false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1,
                               1000, 0);
        return new Entry(film, 0, 0, "");
    }

    private static Entry episode(int season, int number, int minutes, int resumeMs)
    {
        Episode episode = new Episode(2, 3, season, number, "The Lamp", 0, 7f, "", "", "Quiet Shore",
                                      "/fixture/e.mkv", null, null, minutes * MINUTE, resumeMs, 0, 0, false, false,
                                      false, false, 3, 0, 1920, 1080, "", "", null, null, 0, 1, 1000);
        return new Entry(episode, 0, 40, "");
    }

    private static Entry show(int seasons, int episodes, int watched)
    {
        return new Entry(new Tvshow(40, "Quiet Shore", null, seasons, episodes, watched, ""), 0, 40, "");
    }

    private static List<String> keys(boolean trakt, boolean series, boolean tvOnly)
    {
        return LibraryPageModel.sortItems(trakt, series, tvOnly).stream().map(item -> item.key).toList();
    }

    @Test
    public void theSortMenuHoldsWhatThePageCanSortBy()
    {
        assertEquals(List.of("added", "title", "release", "DURATION", "SIZE"), keys(false, false, false));
        assertEquals(List.of("added", "title", "release", "trending", "popular", "DURATION", "SIZE"),
                     keys(true, false, false));
        assertEquals(List.of("added", "title", "release", "LATEST", "SEASONS", "EPISODES", "DURATION", "AVERAGE"),
                     keys(false, true, true));
        assertEquals("Air date", LibraryPageModel.sortItems(false, true, true).get(2).label);
        assertEquals("Release date", LibraryPageModel.sortItems(false, false, false).get(2).label);
        LibraryPageModel.SortItem size = LibraryPageModel.sortItems(false, false, false).get(4);
        assertSame(Column.SIZE, size.column);
        assertEquals(-1, size.preset);
        LibraryPageModel.SortItem popular = LibraryPageModel.sortItems(true, false, false).get(4);
        assertEquals(4, popular.preset);
        assertNull(popular.column);
    }

    @Test
    public void aSortIsKnownByItsColumnOrItsNumber()
    {
        assertEquals("SEASONS", LibraryPageModel.key(0, Column.SEASONS));
        assertEquals("added", LibraryPageModel.key(0, null));
        assertEquals("release", LibraryPageModel.key(2, null));
        assertEquals("popular", LibraryPageModel.key(4, null));
        assertEquals("nothing past the last", "popular", LibraryPageModel.key(5, null));
        assertEquals("nothing before the first", "added", LibraryPageModel.key(-1, null));
    }

    @Test
    public void wordsStartAtAAndNumbersAtTheMost()
    {
        for (String words : List.of("title", "HDR", "AUDIO", "CODEC", "CONTAINER", "PATH"))
        {
            assertTrue(words, LibraryPageModel.startsAscending(words));
            assertEquals(words, "A → Z", LibraryPageModel.orderLabel(words, true));
            assertEquals(words, "Z → A", LibraryPageModel.orderLabel(words, false));
        }
        for (String numbers : List.of("added", "release", "trending", "popular", "DURATION", "SIZE", "SEASONS"))
        {
            assertFalse(numbers, LibraryPageModel.startsAscending(numbers));
        }
    }

    @Test
    public void theOrderButtonSaysItInTheSortsOwnWords()
    {
        order("Oldest first", "Newest first", "added", "release", "MODIFIED", "LATEST");
        order("Lowest ranked first", "Highest ranked first", "trending", "popular");
        order("Shortest first", "Longest first", "DURATION");
        order("Fewest first", "Most first", "SEASONS", "EPISODES");
        order("Lowest first", "Highest first", "RESOLUTION");
        order("Smallest first", "Largest first", "SIZE", "AVERAGE");
        assertEquals("arrow-up", LibraryPageModel.orderIcon(true));
        assertEquals("arrow-down", LibraryPageModel.orderIcon(false));
    }

    private static void order(String up, String down, String... keys)
    {
        for (String key : keys)
        {
            assertEquals(key, up, LibraryPageModel.orderLabel(key, true));
            assertEquals(key, down, LibraryPageModel.orderLabel(key, false));
        }
    }

    @Test
    public void datesInSecondsAndInMillisecondsAreTheSameDay()
    {
        long seconds = 1_793_620_800L;
        assertEquals("2 Nov 2026", LibraryPageModel.date(seconds));
        assertEquals("2 Nov 2026", LibraryPageModel.date(seconds * 1000));
        assertEquals("", LibraryPageModel.date(0));
        assertEquals("", LibraryPageModel.date(-1));
    }

    @Test
    public void aReleaseDateInWordsOrTheYearAlone()
    {
        Entry film = film(2024, 90, 0);
        film.releaseDate = "2024-03-14";
        assertEquals("14 Mar 2024", LibraryPageModel.releaseDate(film));
        film.releaseDate = "2024-03-14T00:00:00";
        assertEquals("14 Mar 2024", LibraryPageModel.releaseDate(film));
        film.releaseDate = "2024";
        assertEquals("2024", LibraryPageModel.releaseDate(film));
        film.releaseDate = "not a date";
        assertEquals("2024", LibraryPageModel.releaseDate(film));
        Entry unknown = film(0, 90, 0);
        unknown.releaseDate = null;
        assertEquals("", LibraryPageModel.releaseDate(unknown));
    }

    @Test
    public void aShowSaysItsSizeOrHowMuchIsLeft()
    {
        assertEquals("3 seasons · 30 episodes", LibraryPageModel.secondLine(show(3, 30, 0), null));
        assertEquals("10 episodes", LibraryPageModel.secondLine(show(1, 10, 0), null));
        assertEquals("1 episode", LibraryPageModel.secondLine(show(1, 1, 0), null));
        assertEquals("18 of 30 left", LibraryPageModel.secondLine(show(3, 30, 12), null));
        assertEquals("S2 E3 · 18 of 30 left",
                     LibraryPageModel.secondLine(show(3, 30, 12), episode(2, 3, 42, 0)));
        assertEquals("a film is no next episode", "18 of 30 left",
                     LibraryPageModel.secondLine(show(3, 30, 12), film(2024, 90, 0)));
        assertEquals("3 seasons · 30 episodes", LibraryPageModel.secondLine(show(3, 30, 30), null));
        Entry counted = show(0, 0, 0);
        counted.seasons = 2;
        counted.episodes = 12;
        assertEquals("2 seasons · 12 episodes", LibraryPageModel.secondLine(counted, null));
        assertEquals("never less than none", 0, LibraryPageModel.episodesLeft(show(1, 10, 12)));
    }

    @Test
    public void aFilmSaysItsYearAndLengthOrHowMuchIsLeft()
    {
        assertEquals("2024 · 1 h 30 min", LibraryPageModel.secondLine(film(2024, 90, 0), null));
        assertEquals("1 h 30 min", LibraryPageModel.secondLine(film(0, 90, 0), null));
        assertEquals("2024", LibraryPageModel.secondLine(film(2024, 0, 0), null));
        assertEquals("30 min left", LibraryPageModel.secondLine(film(2024, 90, 60 * MINUTE), null));
        Entry looked = film(2024, 90, 60 * MINUTE);
        looked.runtime = 100 * MINUTE;
        assertEquals("the looked-up length first", "40 min left", LibraryPageModel.secondLine(looked, null));
        assertEquals("never under a minute", "1 min left",
                     LibraryPageModel.secondLine(film(2024, 90, 90 * MINUTE - 5_000), null));
    }

    @Test
    public void anEpisodeOnHomeSaysWhereItIsAndHowMuchIsLeft()
    {
        assertEquals("S1 E2", LibraryPageModel.rowLine(episode(1, 2, 45, 0)));
        assertEquals("S1 E2 · 31 min left", LibraryPageModel.rowLine(episode(1, 2, 45, 14 * MINUTE)));
        assertEquals("no length, nothing to say", "S1 E2", LibraryPageModel.rowLine(episode(1, 2, 0, 14 * MINUTE)));
        assertEquals("2024 · 1 h 30 min", LibraryPageModel.rowLine(film(2024, 90, 0)));
    }

    @Test
    public void theBarIsAsLongAsWhatWasWatched()
    {
        assertEquals(0, LibraryPageModel.rowProgress(film(2024, 100, 0)));
        assertEquals("a start shows", 1, LibraryPageModel.rowProgress(film(2024, 100, 1_000)));
        assertEquals(40, LibraryPageModel.rowProgress(film(2024, 100, 40 * MINUTE)));
        assertEquals(0, LibraryPageModel.rowProgress(film(2024, 0, 40 * MINUTE)));
        assertEquals(0, LibraryPageModel.rowProgress(show(1, 10, 5)));
        assertEquals(0.4f, LibraryPageModel.badge(film(2024, 100, 40 * MINUTE)), 0.001f);
        assertEquals(0.5f, LibraryPageModel.badge(show(1, 10, 5)), 0.001f);
        assertEquals("never more than all", 1f, LibraryPageModel.badge(show(1, 10, 12)), 0.001f);
        assertEquals(0f, LibraryPageModel.badge(show(1, 0, 0)), 0.001f);
        assertEquals(40, LibraryPageModel.progress(film(2024, 100, 40 * MINUTE), null));
        assertEquals("a show's is its next episode's", 25,
                     LibraryPageModel.progress(show(1, 10, 5), episode(1, 6, 40, 10 * MINUTE)));
        assertEquals(0, LibraryPageModel.progress(show(1, 10, 5), null));
        assertEquals(0, LibraryPageModel.progress(show(1, 10, 10), episode(1, 6, 40, 10 * MINUTE)));
        assertEquals(0, LibraryPageModel.progress(film(2024, 100, 0), null));
    }

    @Test
    public void theThirdLineFollowsTheSort()
    {
        Context context = RuntimeEnvironment.getApplication();
        PreviewLibraryColumns columns = new PreviewLibraryColumns(context, false);
        Entry show = new Entry(show(1, 10, 0).media, 1_793_620_800L, 40, "");
        show.seasons = 1;
        show.episodes = 10;
        assertEquals("", LibraryPageModel.thirdLine(context, columns, "title", show));
        assertEquals("", LibraryPageModel.thirdLine(context, columns, "trending", show));
        assertEquals("", LibraryPageModel.thirdLine(context, columns, "popular", show));
        assertEquals("", LibraryPageModel.thirdLine(context, columns, "no such sort", show));
        assertEquals("Added 2 Nov 2026", LibraryPageModel.thirdLine(context, columns, "added", show));
        assertEquals("1 season", LibraryPageModel.thirdLine(context, columns, "SEASONS", show));
        assertEquals("10 episodes", LibraryPageModel.thirdLine(context, columns, "EPISODES", show));
        assertEquals("Unknown", LibraryPageModel.thirdLine(context, columns, "MODIFIED", show));
        show.modified = 1_793_620_800L;
        show.seasons = 2;
        show.episodes = 1;
        assertEquals("Modified 2 Nov 2026", LibraryPageModel.thirdLine(context, columns, "MODIFIED", show));
        assertEquals("2 seasons", LibraryPageModel.thirdLine(context, columns, "SEASONS", show));
        assertEquals("1 episode", LibraryPageModel.thirdLine(context, columns, "EPISODES", show));
        assertEquals("", LibraryPageModel.thirdLine(context, columns, "added", show(1, 10, 0)));
    }

    @Test
    public void aYearAfterTheNameIsLeftOutUnlessItIsTheName()
    {
        assertEquals("Nocturne", LibraryPageModel.shownTitle("Nocturne 2026"));
        assertEquals("The Agency", LibraryPageModel.shownTitle("The Agency (2024)"));
        assertEquals("1923", LibraryPageModel.shownTitle("1923"));
        assertEquals("Room 2199", LibraryPageModel.shownTitle("Room 2199"));
        assertEquals("", LibraryPageModel.shownTitle(null));
    }
}
