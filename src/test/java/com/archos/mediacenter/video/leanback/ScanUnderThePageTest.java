package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A scan fills the library while the remote rests on a film of Movies: it stays on that film (R435). */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class ScanUnderThePageTest
{
    private static final String FILM = "v131";

    private PeopleScreen page;

    @Before
    public void ready()
    {
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
    }

    /** Films found so far: these numbers, some looked up online since. */
    private static Snapshot found(List<Integer> films, Random chance)
    {
        List<Entry> videos = new ArrayList<>();
        for (int film : films)
        {
            Entry entry = new Entry(BigLibrary.film(film, 0), 1_700_000_000L + film, 0, "Drama");
            entry.tagline = chance.nextInt(3) == 0 ? "Looked up " + chance.nextInt(1000) : "";
            videos.add(entry);
        }
        return PreviewLibraryLoader.build(videos, new ArrayList<>());
    }

    private final List<String> lost = new ArrayList<>();
    private Random chance;
    private List<Integer> films;

    private void onAFilm(int seed)
    {
        chance = new Random(seed);
        films = new ArrayList<>();
        for (int film = 100; film < 140; film++)
        {
            films.add(film);
        }
        page = new PeopleScreen("movies", found(films, chance));
        page.row(FILM).requestFocus();
        page.settle();
        assertEquals(FILM, page.focused());
    }

    private void more()
    {
        for (int n = chance.nextInt(4); n > 0; n--)
        {
            films.add(films.size() + 200);
        }
        page.library(found(films, chance));
        page.pass(chance.nextInt(12) * 16L);
        notInTheTopBar();
    }

    private void notInTheTopBar()
    {
        if (String.valueOf(page.focused()).startsWith("semantic:topnav"))
        {
            lost.add("the top bar");
        }
    }

    private void atRest(String film) throws Exception
    {
        page.settle();
        page.pass(1000);
        if (film != null && !film.equals(page.focused()))
        {
            lost.add(page.focused());
        }
        notInTheTopBar();
        page.close();
    }

    @Test
    public void theRemoteStaysOnItsFilm() throws Exception
    {
        for (int seed = 0; seed < 12; seed++)
        {
            onAFilm(seed);
            for (int turn = 0; turn < 25; turn++)
            {
                more();
            }
            atRest(FILM);
        }
        assertEquals("[]", lost.toString());
    }

    /** The scan goes on behind the film's Details, whose page is not drawn meanwhile. */
    @Test
    public void backFromDetailsItIsStillThere() throws Exception
    {
        for (int seed = 0; seed < 12; seed++)
        {
            onAFilm(seed);
            page.behind(true);
            for (int turn = 0; turn < 5; turn++)
            {
                more();
            }
            page.behind(false);
            more();
            atRest(FILM);
        }
        assertEquals("[]", lost.toString());
    }

    /** Down, pressed while the page puts itself together, goes down the page or nowhere. */
    @Test
    public void aPressMeanwhileStaysOnThePage() throws Exception
    {
        for (int seed = 0; seed < 12; seed++)
        {
            onAFilm(seed);
            for (int turn = 0; turn < 10; turn++)
            {
                more();
                page.library(found(films, new Random(turn)));
                page.down();
                notInTheTopBar();
            }
            atRest(null);
        }
        assertEquals("[]", lost.toString());
    }
}
