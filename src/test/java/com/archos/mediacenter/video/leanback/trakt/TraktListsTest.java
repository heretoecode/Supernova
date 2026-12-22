package com.archos.mediacenter.video.leanback.trakt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.List;

/** Reading Trakt's public lists (TRAKT_ROW.md): the groups, a search, a pasted link, and what is on a list. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class TraktListsTest
{
    private Context context;

    @Before
    public void trakt()
    {
        context = RuntimeEnvironment.getApplication();
        TraktFixture.answering();
    }

    @After
    public void real()
    {
        TraktFixture.forget();
    }

    @Test
    public void aGroupsListsSayWhoMadeThemAndHowManyTitles() throws Exception
    {
        TraktFixture.lists(context);
        List<TraktLists.Named> trending = TraktLists.trending(context);
        assertEquals(3, trending.size());
        assertEquals("Christmas Classics", trending.get(0).name());
        assertEquals("by holly_j · 48 titles", trending.get(0).line());
        assertEquals("by cinephile_88 · 1,001 titles", TraktLists.popular(context).get(0).line());
        assertEquals("1 title", new TraktLists.Named(1, "Mine", "", 1, true).line());
    }

    @Test
    public void aRowWithoutANumberOrANameIsPassedOverAndNoneComesTwice() throws Exception
    {
        JSONObject nameless = TraktFixture.list(5, " ", "someone", 3);
        JSONObject numberless = TraktFixture.list(0, "No number", "someone", 3);
        JSONArray rows = new JSONArray(TraktFixture.lists(TraktFixture.list(4, "Kept", "someone", 3), nameless,
                                                         numberless, TraktFixture.list(4, "Kept", "someone", 3)));
        rows.put("not a row at all");
        assertEquals(List.of(new TraktLists.Named(4, "Kept", "someone", 3, false)), TraktLists.named(rows));
    }

    @Test
    public void aPastedLinkIsRecognisedHoweverItWasCopied()
    {
        assertEquals("users/holly_j/lists/christmas-classics",
                     TraktLists.linked("https://trakt.tv/users/holly_j/lists/christmas-classics"));
        assertEquals("users/holly_j/lists/christmas-classics",
                     TraktLists.linked(" trakt.tv/users/holly_j/lists/christmas-classics?sort=rank,asc "));
        assertEquals("lists/12345", TraktLists.linked("https://app.trakt.tv/lists/12345"));
        assertEquals("lists/a-film-series", TraktLists.linked("https://trakt.tv/lists/official/a-film-series"));
        assertNull(TraktLists.linked("christmas films"));
        assertNull(TraktLists.linked("https://example.com/users/holly_j/lists/christmas-classics"));
        assertNull(TraktLists.linked("https://trakt.tv/users/holly_j/lists/../../secrets"));
        assertNull(TraktLists.linked(null));
    }

    @Test
    public void searchAsksForTheWordsAndALinkForItsOneList() throws Exception
    {
        TraktFixture.answer("search/list?query=cosy+winter+%26+snow&page=1&limit=20",
                            TraktFixture.lists(TraktFixture.list(102, "Cosy Winter Films", "snowday", 36)));
        TraktFixture.answer("users/holly_j/lists/christmas-classics",
                            TraktFixture.list(101, "Christmas Classics", "holly_j", 48).toString());
        assertEquals(1, TraktLists.search(context, " cosy winter & snow ").size());
        List<TraktLists.Named> linked =
            TraktLists.search(context, "https://trakt.tv/users/holly_j/lists/christmas-classics");
        assertEquals("Christmas Classics", linked.get(0).name());
        assertThrows(IOException.class, () -> TraktLists.search(context, "nobody answers"));
    }

    @Test
    public void onlyFilmsAndShowsThatCanBeLookedUpAreRead() throws Exception
    {
        JSONArray rows = new JSONArray()
                             .put(TraktFixture.film(603, "Glass Harbour", 1999))
                             .put(TraktFixture.show(1399, "Tidelands", 2011))
                             .put(TraktFixture.film(603, "Glass Harbour", 1999))
                             .put(TraktFixture.film(0, "Not on TMDB", 2001))
                             .put(TraktFixture.show(1400, "An episode of it", 2011).put("episode", new JSONObject()))
                             .put(TraktFixture.show(1401, "A season of it", 2011).put("season", new JSONObject()))
                             .put(new JSONObject().put("type", "person").put("person", new JSONObject()));
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100", rows.toString());
        TraktLists.Contents held = TraktLists.contents(context, 7, false, 48);
        assertEquals(List.of(new TraktLists.Title("movie", 603, "Glass Harbour", 1999),
                             new TraktLists.Title("tv", 1399, "Tidelands", 2011)), held.titles());
        assertEquals("A short list says how many it really gave", 2, held.all());
    }

    @Test
    public void aVeryLongListIsReadToThreeHundredAndSaysSo() throws Exception
    {
        for (int page = 1; page <= 4; page++)
        {
            JSONArray rows = new JSONArray();
            for (int i = 0; i < 100; i++)
            {
                rows.put(TraktFixture.film(page * 1000 + i, "Film " + page + "." + i, 2000));
            }
            TraktFixture.answer("lists/8/items/movie,show?page=" + page + "&limit=100", rows.toString());
        }
        TraktLists.Contents held = TraktLists.contents(context, 8, false, 1001);
        assertEquals(TraktLists.MOST_TITLES, held.titles().size());
        assertEquals(1001, held.all());
        assertEquals("Never a fourth page", 3, TraktFixture.ASKED.size());
        assertEquals("0 of the first 300", new TraktRows.Found(300, held.all(), List.of()).count());
    }

    @Test
    public void nothingButTheListsItselfIsEverAskedOfTrakt()
    {
        TraktFixture.forget();
        for (String path : new String[] {"sync/history", "users/me", "lists/5/items/episode?page=1&limit=100",
                                         "lists/trending?page=1&limit=20&extra=1", "../lists/5"})
        {
            Exception refused = assertThrows(IOException.class, () -> TraktLists.source.read(context, path));
            assertTrue(path, refused.getMessage().contains("Invalid list request"));
        }
    }
}
