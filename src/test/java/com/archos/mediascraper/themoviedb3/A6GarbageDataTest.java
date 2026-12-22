package com.archos.mediascraper.themoviedb3;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;
import com.archos.environment.ArchosUtils;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.SearchResult;
import com.archos.mediascraper.ShowTags;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;
import com.archos.mediascraper.preprocess.TvShowSearchInfo;
import com.uwetrottmann.tmdb2.entities.BaseMovie;
import com.uwetrottmann.tmdb2.entities.BaseTvShow;
import com.uwetrottmann.tmdb2.entities.Credits;
import com.uwetrottmann.tmdb2.entities.CrewMember;
import com.uwetrottmann.tmdb2.entities.Genre;
import com.uwetrottmann.tmdb2.entities.Image;
import com.uwetrottmann.tmdb2.entities.Images;
import com.uwetrottmann.tmdb2.entities.Movie;
import com.uwetrottmann.tmdb2.entities.MovieResultsPage;
import com.uwetrottmann.tmdb2.entities.TvEpisode;
import com.uwetrottmann.tmdb2.entities.TvShow;
import com.uwetrottmann.tmdb2.entities.TvShowResultsPage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import retrofit2.Response;

/** 0.160.1, garbage data: broken file names, missing artwork and TMDB answers with holes in them. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 34)
public class A6GarbageDataTest
{
    private Context context;

    @Before
    public void setUp()
    {
        context = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(context);
    }

    /** One hit without a name used to lose the whole search, the right show included. */
    @Test
    public void aShowSearchKeepsItsGoodHits()
    {
        BaseTvShow nameless = new BaseTvShow();
        nameless.id = 5;
        BaseTvShow good = new BaseTvShow();
        good.id = 7;
        good.name = "Quiet Harbour";
        good.original_name = "Quiet Harbour";
        TvShowResultsPage page = new TvShowResultsPage();
        page.results = Arrays.asList(null, new BaseTvShow(), nameless, good);
        TvShowSearchInfo asked = new TvShowSearchInfo(Uri.parse("/films/Quiet Harbour S01E02.mkv"),
                                                      "Quiet Harbour", 1, 2, null, "GB");
        List<SearchResult> anyCountry = SearchShowParser.getResult(Response.success(page),
            new TvShowSearchInfo(asked.getFile(), "Quiet Harbour", 1, 2, null, null), null, "en", 10, null);
        assertEquals(7, anyCountry.get(0).getId());
        assertTrue("no country given", SearchShowParser.getResult(Response.success(page), asked, null, "en", 10, null)
                       .isEmpty());
        assertTrue(SearchShowParser.getResult(Response.success(new TvShowResultsPage()), asked, null, "en", 10, null)
                       .isEmpty());
    }

    @Test
    public void aFilmSearchKeepsItsGoodHits()
    {
        BaseMovie good = new BaseMovie();
        good.id = 9;
        good.title = "Harbour Lights";
        MovieResultsPage page = new MovieResultsPage();
        page.results = Arrays.asList(null, new BaseMovie(), good);
        List<SearchResult> found =
            SearchMovieParser2.getResult(Response.success(page), "Harbour Lights", "en", null, 10);
        assertEquals(9, found.get(0).getId());
        assertTrue(SearchMovieParser2.getResult(Response.success(new MovieResultsPage()), "Harbour", "en", null, 10)
                       .isEmpty());
    }

    /** A show nobody has rated, with no genres or networks, used to be "no match". */
    @Test
    public void aBareShowIsStillAMatch()
    {
        TvShow show = new TvShow();
        show.id = 7;
        show.name = "Quiet Harbour";
        show.credits = odd(new Credits());
        ShowTags tags = ShowIdParser.getResult(show, null, context, "en");
        assertEquals("Quiet Harbour", tags.getTitle());
        assertEquals(7, tags.getOnlineId());
        assertEquals(0f, tags.getRating(), 0f);
        show.name = null;
        show.genres = Arrays.asList(null, new Genre());
        assertEquals("", ShowIdParser.getResult(show, "2010", context, "en").getTitle());
    }

    /** No poster, no backdrop, pictures without a rating, a crew member without a job. */
    @Test
    public void aFilmWithoutArtworkIsStillAMatch()
    {
        Movie film = new Movie();
        film.id = 9;
        film.title = "Harbour Lights";
        film.genres = Arrays.asList(null, new Genre());
        film.credits = odd(new Credits());
        film.images = new Images();
        film.images.posters = Arrays.asList(new Image(), new Image());
        film.images.backdrops = Arrays.asList(new Image(), new Image());
        MovieTags tags = MovieIdParser2.getResult(film, context, "en");
        assertEquals("Harbour Lights", tags.getTitle());
        assertTrue(tags.getPosters().isEmpty());
        assertTrue(tags.getBackdrops().isEmpty());
        assertEquals(List.of("Ada Example"), new ArrayList<>(tags.getDirectors()));
    }

    /** One half-filled episode used to lose every episode of its season. */
    @Test
    public void aHalfFilledEpisodeDoesNotLoseTheSeason()
    {
        TvEpisode unnumbered = new TvEpisode();
        TvEpisode bare = episode(1);
        bare.crew = new ArrayList<>(List.of(new CrewMember()));
        TvEpisode good = episode(2);
        good.id = 22;
        good.vote_average = 7.46;
        ShowTags show = new ShowTags();
        show.setTitle("Quiet Harbour");
        Map<String, EpisodeTags> found = ShowIdEpisodes.getEpisodes("7|1|en", 7,
            Arrays.asList(null, unnumbered, bare, good), new HashMap<>(), show, "en", false, null, context);
        assertEquals(2, found.size());
        assertEquals(7.5f, found.get("7|1|2|en").getRating(), 0.001f);
        assertEquals(0f, found.get("7|1|1|en").getRating(), 0f);
    }

    /** Names all in symbols, empty, half a pattern or as long as a drive allows: read without a fault, quickly. */
    @Test(timeout = 20000)
    public void brokenFileNamesAreRead()
    {
        String[] names = {
            "", ".mkv", "...", "-.mkv", "()[]{}.mkv", "((((((((.mkv", "S01E.mkv", "E.S.mkv", "S99999E99999.mkv",
            "1x.mkv", "x264.mkv", "2010.mkv", "(2010).mkv", "%.mkv", "%E0%A4%A.mkv", "a%2Fb.mkv", "\u0000\u0007.mkv",
            "\uD83C\uDFAC\uD83C\uDFAC.mkv", "\uD83C.mkv", "\u200F\u202E.mkv", "Harbour\nLights.mkv", "'.mkv", "\\.mkv",
            "$1 ${name}.mkv", "a'b\"c;--.mkv", "no extension", " .mkv", "Harbour.2010.S01E02E03E04-E09.1x04.mkv",
            "tt0000000 {tmdb-99999999999999999999}.mkv", "[tmdbid=].mkv", "9".repeat(250) + ".mkv",
            "a.".repeat(125) + "mkv", "((".repeat(120) + ".mkv", "Harbour ".repeat(30) + "S01E01.mkv",
            "1.2.3.4.5.6.7.8.9.10.11.12.13.14.15.mkv",
        };
        for (String folder : new String[] {"/films/", "/", "smb://box/films/Season 1/", "/films/Season/"})
            for (String name : names) {
                SearchInfo read = SearchPreprocessor.instance().parseFileBasedWithTitleFallback(
                    Uri.parse(folder + Uri.encode(name)), null);
                assertNotNull(name, read);
                assertNotNull(name, read.getSearchSuggestion());
                assertFalse(name, read.getSearchSuggestion().equals("null"));
            }
    }

    private static TvEpisode episode(int number)
    {
        TvEpisode episode = new TvEpisode();
        episode.season_number = 1;
        episode.episode_number = number;
        episode.still_path = "/still" + number + ".jpg";
        episode.name = "Part " + number;
        episode.overview = "Boats.";
        return episode;
    }

    private static Credits odd(Credits credits)
    {
        CrewMember director = new CrewMember();
        director.job = "Director";
        director.name = "Ada Example";
        credits.crew = Arrays.asList(new CrewMember(), director);
        return credits;
    }
}
