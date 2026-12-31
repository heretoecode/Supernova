package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Check 14 (#343): a big library is filtered, sorted and compared on a thread of its own, never on the screen's. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public final class BigLibraryPageTest
{
    private static final int FILMS = 3_000;
    /** The films the screen's thread has asked for their names. */
    private static final Set<Long> ASKED = ConcurrentHashMap.newKeySet();
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewPages pages;

    private static final class Film extends Movie
    {
        Film(int number, String name)
        {
            super(number, "/film" + number, name, number, "", 2000 + number % 20, 7, "", null, 100000, 0, 0, 0, false,
                  false, false, false, number, number, 3840, 2160, "Atmos", null, null, null, 0, 1, 1000, 0);
        }

        @Override
        public String getName()
        {
            if (Looper.myLooper() == Looper.getMainLooper())
            {
                ASKED.add(getId());
            }
            return super.getName();
        }
    }

    @Before
    public void open()
    {
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException missing)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (card, item) -> {
        });
        FrameLayout screen = new FrameLayout(host.get());
        screen.addView(pages, new FrameLayout.LayoutParams(-1, -1));
        host.get().setContentView(screen);
        pages.setDiscovery(new PreviewDiscovery());
    }

    @After
    public void close() throws Exception
    {
        host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    /** Named so that the last one added comes first by its name. */
    private static Snapshot library(int films)
    {
        Snapshot library = new Snapshot();
        for (int number = 1; number <= films; number++)
        {
            Entry film = new Entry(new Film(number, "Film " + (90_000 - number)), number, 0, "Drama");
            library.movies.add(film);
            library.technical.add(film);
        }
        ASKED.clear();
        return library;
    }

    private List<PreviewPages.Cell> cells()
    {
        return ReflectionHelpers.getField(pages, "cells");
    }

    private long films()
    {
        return cells().stream().filter(cell -> cell.value instanceof Entry).count();
    }

    private String first()
    {
        return cells().stream().filter(cell -> cell.value instanceof Entry)
            .map(cell -> ((Entry) cell.value).key()).findFirst().orElse(null);
    }

    private void done() throws Exception
    {
        for (int turn = 0; turn < 3; turn++)
        {
            LibraryArrangement.THREAD.submit(() -> {
            }).get(60, TimeUnit.SECONDS);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        PreviewPagesTest.layout(pages);
    }

    private static void leftAlone(String what)
    {
        assertTrue(what + ": " + ASKED.size() + " films gone through on the screen's thread",
                   ASKED.size() < FILMS / 10);
        ASKED.clear();
    }

    @Test
    public void moviesIsArrangedOffTheScreensThread() throws Exception
    {
        pages.setSnapshot(library(FILMS));
        done();
        ASKED.clear();
        pages.setTab(1);
        assertTrue(cells().stream().anyMatch(cell -> "Loading…".equals(cell.title)));
        assertNotNull("The page is there at once", cells().stream().filter(cell -> cell.type == 0).findFirst().get());
        done();
        assertEquals(FILMS, films());
        assertEquals("v" + FILMS, first());
        assertTrue(cells().stream().noneMatch(cell -> "Loading…".equals(cell.title)));
        leftAlone("Opening Movies");
        ReflectionHelpers.callInstanceMethod(pages, "setOrder", new ReflectionHelpers.ClassParameter<>(boolean.class,
                                                                                                      true));
        assertEquals("What was there stays until the new order is ready", "v" + FILMS, first());
        done();
        assertEquals("v1", first());
        leftAlone("Another order");
    }

    @Test
    public void yourOwnPageIsArrangedOffTheScreensThread() throws Exception
    {
        CustomLibraryPage own = new CustomLibraryPage();
        own.name = "Drama";
        own.genres.add("Drama");
        pages.configureCustomLibrary(own, () -> {
        });
        pages.setSnapshot(library(FILMS));
        done();
        assertEquals(FILMS, films());
        assertEquals("v" + FILMS, first());
        leftAlone("Your own page");
    }

    @Test
    public void theSameLibraryAgainIsComparedOffTheScreensThread() throws Exception
    {
        pages.setSnapshot(library(FILMS));
        done();
        ASKED.clear();
        pages.setSnapshot(library(FILMS));
        done();
        leftAlone("The same library");
        Snapshot more = library(FILMS + 1);
        pages.setSnapshot(library(FILMS));
        pages.setSnapshot(more);
        done();
        assertEquals("The newest reading wins", more, ReflectionHelpers.getField(pages, "snapshot"));
    }

    @Test
    public void aSmallLibraryIsThereWithThePagesFirstPicture() throws Exception
    {
        pages.setSnapshot(library(200));
        pages.setTab(1);
        assertEquals(200, films());
        assertNull(cells().stream().filter(cell -> "Loading…".equals(cell.title)).findFirst().orElse(null));
    }

    @Test
    public void anotherPageOpenedMeanwhileIsNotPutBack() throws Exception
    {
        pages.setSnapshot(library(FILMS));
        done();
        pages.setTab(1);
        pages.setTab(2);
        done();
        assertEquals("TV shows has no films", 0, films());
    }

    /** List view asked for while the page is still being put in order: what is there changes its look, no more. */
    @Test
    public void anotherLookMeanwhileSaysNothingOfLoading() throws Exception
    {
        pages.setSnapshot(library(FILMS));
        done();
        pages.setTab(1);
        done();
        ReflectionHelpers.callInstanceMethod(pages, "setOrder", ReflectionHelpers.ClassParameter.from(boolean.class,
                                                                                                      true));
        ReflectionHelpers.callInstanceMethod(pages, "setListMode", ReflectionHelpers.ClassParameter.from(boolean.class,
                                                                                                         true));
        assertEquals(FILMS, films());
        assertTrue(cells().stream().noneMatch(cell -> "Loading…".equals(cell.title)));
        done();
        assertEquals("v1", first());
    }

    @Test
    public void theRemoteStaysOnItsFilmThroughANewReading() throws Exception
    {
        pages.setSnapshot(library(FILMS));
        done();
        pages.setTab(1);
        done();
        View film = pages.findViewWithTag("v" + (FILMS - 2));
        assertTrue(film.requestFocus());
        pages.setSnapshot(library(FILMS + 1));
        done();
        done();
        assertEquals("v" + (FILMS + 1), first());
        assertEquals("v" + (FILMS - 2), pages.findFocus().getTag());
    }
}
