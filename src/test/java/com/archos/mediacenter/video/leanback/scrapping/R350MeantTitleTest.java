package com.archos.mediacenter.video.leanback.scrapping;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Intent;
import com.archos.mediacenter.video.browser.adapters.object.NonIndexedVideo;
import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import com.archos.mediascraper.ScrapeSearchResult;
import com.archos.mediascraper.ScrapeStatus;
import com.archos.mediascraper.Scraper;
import com.archos.mediascraper.SearchResult;
import com.archos.mediascraper.preprocess.MovieSearchInfo;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;
import com.archos.mediascraper.preprocess.TvShowSearchInfo;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/**
 * R350 (RULES §15): Fix match finds the title that was meant when TMDB knows nothing of the words as they were typed.
 * This TMDB forgives as little as the real one: every word must be right, and only the last may stop short.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-xhdpi")
public class R350MeantTitleTest
{
    private static final Object[][] TITLES = {
        {"movie", 42, "The Salt Road", 2024}, {"movie", 43, "Salt", 2010}, {"movie", 77, "Tide Tables", 2026},
        {"movie", 78, "Conclave", 2024}, {"tv", 500, "Harbour Lights", 2022}, {"tv", 501, "Harbour Wives", 2023}};

    private final List<String> asked = new ArrayList<>();
    private final List<SearchInfo> searched = new ArrayList<>();
    private ActivityController<FixMatchActivity> page;
    private boolean online = true;

    @After
    public void close()
    {
        if (page != null)
        {
            page.pause().stop().destroy();
        }
    }

    private static boolean has(String title, String words)
    {
        List<String> known = Arrays.asList(title.toLowerCase(Locale.ROOT).split(" "));
        String[] typed = words.toLowerCase(Locale.ROOT).trim().split("[ .]+");
        String last = typed[typed.length - 1];
        return known.containsAll(Arrays.asList(typed).subList(0, typed.length - 1))
            && known.stream().anyMatch(word -> word.startsWith(last));
    }

    /** The search as it always was: what MediaLib asks TMDB. */
    private ScrapeSearchResult ordinary(SearchInfo typed)
    {
        SearchInfo info = SearchPreprocessor.instance().reParseInfo(typed);
        searched.add(info);
        if (!online)
        {
            return new ScrapeSearchResult(null, true, ScrapeStatus.ERROR_NETWORK, new IOException("Offline"));
        }
        boolean show = info instanceof TvShowSearchInfo;
        String words = show ? ((TvShowSearchInfo) info).getShowName() : ((MovieSearchInfo) info).getName();
        List<SearchResult> found = new ArrayList<>();
        for (Object[] title : TITLES)
        {
            if (title[0].equals(show ? "tv" : "movie") && has((String) title[2], words))
            {
                found.add(new SearchResult(show ? SearchResult.tvshow : SearchResult.movie, (String) title[2],
                                           (int) title[1]));
            }
        }
        return new ScrapeSearchResult(found, !show, ScrapeStatus.OKAY, null);
    }

    private ForgivingMatchSearch.Gateway tmdb()
    {
        return new ForgivingMatchSearch.Gateway()
        {
            @Override public JSONObject tmdb(String path, Map<String, String> with) throws IOException, JSONException
            {
                asked.add(path + with);
                if (!online)
                {
                    throw new IOException("Offline");
                }
                JSONArray films = new JSONArray();
                JSONArray shows = new JSONArray();
                for (Object[] title : TITLES)
                {
                    boolean film = title[0].equals("movie");
                    if (path.startsWith("find/") ? path.equals("find/8" + title[1]) : has((String) title[2],
                                                                                         with.get("query")))
                    {
                        (film ? films : shows).put(new JSONObject().put("id", title[1])
                                                       .put(film ? "title" : "name", title[2]));
                    }
                }
                return path.startsWith("find/")
                    ? new JSONObject().put("movie_results", films).put("tv_results", shows)
                    : new JSONObject().put("results", path.equals("search/movie") ? films : shows);
            }

            @Override public JSONArray trakt(String path)
            {
                throw new AssertionError(path);
            }
        };
    }

    private <T extends FixMatchFragment> T open(Intent intent)
    {
        page = Robolectric.buildActivity(FixMatchActivity.class, intent).setup();
        @SuppressWarnings("unchecked")
        T fragment = (T) page.get().getSupportFragmentManager().findFragmentById(android.R.id.content);
        fragment.mScraper = mock(Scraper.class);
        when(fragment.mScraper.getAllMatches(any())).thenAnswer(call -> ordinary(call.getArgument(0)));
        fragment.meantFrom = tmdb();
        return fragment;
    }

    private FixMatchFragment file(String name)
    {
        return open(new Intent().putExtra(FixMatchActivity.EXTRA_VIDEO, new NonIndexedVideo("/storage/films/" + name)));
    }

    private FixMatchFragment show()
    {
        return open(new Intent().putExtra(FixMatchActivity.EXTRA_TVSHOW_ID, 7L)
                        .putExtra(FixMatchActivity.EXTRA_TVSHOW_NAME, "Harbour Lights"));
    }

    private static List<Integer> found(ScrapeSearchResult result)
    {
        List<Integer> numbers = new ArrayList<>();
        for (SearchResult one : result.results)
        {
            numbers.add(one.getId());
        }
        return numbers;
    }

    @Test
    public void aFilmOneLetterOutIsFound()
    {
        FixMatchFragment fragment = file("Road.mkv");
        for (String typed : List.of("The Sslt Road", "The Sallt Road", "The Slt Road", "The Salt Rosd", "Salt Roads"))
        {
            assertEquals(typed, List.of(42), found(fragment.performSearch(typed)));
        }
        assertEquals("one word", List.of(78), found(fragment.performSearch("Conclsve")));
    }

    @Test
    public void theYearTypedWithItStays()
    {
        assertEquals(List.of(42), found(file("Road.mkv").performSearch("The Sslt Road 2024")));
        MovieSearchInfo last = (MovieSearchInfo) searched.get(searched.size() - 1);
        assertEquals("The Salt Road", last.getName());
        assertEquals("2024", last.getYear());
    }

    @Test
    public void anEpisodesFileKeepsItsNumbers()
    {
        assertEquals(List.of(500), found(file("Lights.S02E05.mkv").performSearch("Harbour Lihhts S02E05")));
        TvShowSearchInfo last = (TvShowSearchInfo) searched.get(searched.size() - 1);
        assertEquals("Harbour Lights", last.getShowName());
        assertEquals(2, last.getSeason());
        assertEquals(5, last.getEpisode());
    }

    @Test
    public void aShowOneLetterOutIsFound()
    {
        assertEquals(List.of(501), found(show().performSearch("Harbour Wivez")));
    }

    @Test
    public void whatIsFoundAsTypedIsNeverSecondGuessed()
    {
        assertEquals(List.of(42), found(file("Road.mkv").performSearch("The Salt Road")));
        assertEquals("nothing else was asked", List.of(), asked);
        assertEquals(1, searched.size());
    }

    @Test
    public void nothingCloseStaysNothing()
    {
        FixMatchFragment fragment = file("Road.mkv");
        assertEquals(List.of(), found(fragment.performSearch("Sakt Riad")));
        assertTrue("bounded: " + asked.size(), asked.size() <= 32);
    }

    /** No connection is no answer: the page says so, and nothing else is tried. */
    @Test
    public void withoutAConnectionItSaysSo()
    {
        FixMatchFragment fragment = file("Road.mkv");
        online = false;
        assertEquals(ScrapeStatus.ERROR_NETWORK, fragment.performSearch("The Sslt Road").status);
        assertEquals(List.of(), asked);
    }

    @Test
    public void aTvdbNumberFindsItsTitle()
    {
        MeantTitle film = MeantTitle.by("tvdb:842", "movie", tmdb());
        assertEquals(42, film.tmdb);
        assertEquals("The Salt Road", film.title);
        assertEquals(500, MeantTitle.by("TVDB:8500", "tv", tmdb()).tmdb);
        assertNull("a show's number is no film's", MeantTitle.by("tvdb:8500", "movie", tmdb()));
        assertTrue(ForgivingMatchSearch.isNumber("tvdb:842"));
        assertTrue(ForgivingMatchSearch.isNumber(" Trakt:movie:the-salt-road-2024 "));
    }
}
