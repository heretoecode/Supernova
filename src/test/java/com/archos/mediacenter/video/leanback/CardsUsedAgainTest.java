package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Check 4 (speed): a page's cards are made once and used again, on Movies and in Home's rows (#333). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CardsUsedAgainTest
{
    private static final int HOME = 0;
    private static final int MOVIES = 1;
    private static final int FILES = 3;
    private PeopleScreen page;

    @Before
    public void setUp()
    {
        PeopleScreen.ready();
    }

    @After
    public void close() throws Exception
    {
        page.close();
    }

    private static Snapshot library()
    {
        Snapshot library = new Snapshot();
        for (int i = 1; i <= 60; i++)
        {
            Movie film = new Movie(i, "/fixture/Films/A Made Up Film " + i + ".mkv", "A Made Up Film " + i, i, "", 2021,
                                   7, "", null, 100_000, 0, 0, 0, false, false, false, false, i, i, 1920, 1080, null,
                                   null, null, null, 0, 1, 1000, 0);
            Entry entry = new Entry(film, i, 0, "Drama");
            library.movies.add(entry);
            library.recent.add(entry);
            library.technical.add(entry);
        }
        return library;
    }

    private static void cards(View view, Set<View> found)
    {
        if (view instanceof PreviewCardPresenter.Card)
        {
            found.add(view);
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            cards(((ViewGroup) view).getChildAt(i), found);
        }
    }

    private Set<View> open(int tab)
    {
        page.pages.setTab(tab);
        page.settle();
        Set<View> found = Collections.newSetFromMap(new IdentityHashMap<>());
        cards(page.pages, found);
        return found;
    }

    private void usedAgain(int tab, int shown)
    {
        Set<View> first = open(tab);
        assertTrue("a screenful: " + first.size(), first.size() >= shown);
        assertTrue(open(FILES).isEmpty());
        Set<View> again = open(tab);
        assertFalse(again.isEmpty());
        again.removeAll(first);
        assertTrue(again.size() + " cards made anew", again.isEmpty());
    }

    @Test
    public void moviesOpensWithTheCardsItHad()
    {
        page = new PeopleScreen("movies", library());
        usedAgain(MOVIES, 7);
    }

    @Test
    public void homesRowsOpenWithTheCardsTheyHad()
    {
        page = new PeopleScreen("home", library());
        usedAgain(HOME, 4);
    }
}
