package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.leanback.files.TitleCopy;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.UserSwitchAccess;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.TransferScenes;
import com.archos.mediacenter.video.transfers.Transfers;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/** #329: Copy to this device from a held poster's menu and from Details' More, a show's season or all of it. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class TitleCopyTest
{
    private static final long HARBOUR = 500;
    private static final long GB = 1_000_000_000L;
    private static final String NAS = "smb://nas/";
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();
    private final Snapshot library = new Snapshot();
    private final Tvshow show = new Tvshow(8, "Harbour Lights", null, 2, 6, 0, "/fixture");
    private Application app;
    private Transfers queue;
    private PeopleScreen page;
    private PreviewMoviePage details;

    @Before
    public void aLibraryOnAConnection()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        queue = TransferScenes.empty(app, folder.getRoot());
    }

    @After
    public void close() throws Exception
    {
        page.close();
        TransferScenes.none();
        UserSwitchAccess.now(app, Person.FIRST);
    }

    private Movie film(long id, String path, long online)
    {
        Movie film = new Movie(id, path, "The Salt Road", online, "", 2023, 7, "", null, 100000, 0, 0, 0, false, false,
                               false, false, online, 0, 1920, 1080, "AAC", "h264", null, null, 0, 1, 14 * GB, 0);
        Entry entry = new Entry(film, 1, 0, "Drama");
        library.movies.add(entry);
        library.technical.add(entry);
        return film;
    }

    private void episode(int season, int number, String place)
    {
        long id = season * 10L + number;
        Episode episode = new Episode(id, id, season, number, "Chapter " + number, 0, 0, "", "", "Harbour Lights",
                                      place + "Harbour.Lights.S0" + season + "E0" + number + ".mkv", null, null,
                                      1800000, 0, 0, 0, false, false, false, false, HARBOUR, 0, 1920, 1080, "AAC",
                                      "h264", null, null, 0, 1, 2 * GB);
        Entry entry = new Entry(episode, 1, 8, "Drama");
        entry.onlineId = HARBOUR;
        library.episodes.add(entry);
        library.technical.add(entry);
    }

    private void series()
    {
        Entry entry = new Entry(show, 1, 8, "Drama");
        entry.onlineId = HARBOUR;
        library.shows.add(entry);
        episode(1, 1, NAS);
        episode(1, 2, NAS);
        episode(2, 1, "/storage/emulated/0/TV Shows/");
        episode(2, 1, NAS);
        episode(2, 2, NAS);
        episode(2, 3, NAS);
    }

    private LibraryItemMenu.Spec held(Base media)
    {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        TitleCopy.into(page.activity(), spec, media);
        return spec;
    }

    @Test
    public void aFilmOnAConnectionAloneIsCopiedAsFromFiles() throws Exception
    {
        Movie film = film(1, NAS + "The Salt Road (2023).mkv", 77);
        page = new PeopleScreen("home", library);
        LibraryItemMenu.Spec spec = held(film);
        assertEquals("Copy to this device\nTo Movies · 14 GB", spec.copyLabel);
        assertTrue(LibraryItemMenu.rows(spec).labels.toString(),
                   LibraryItemMenu.rows(spec).labels.contains("— Files & Media"));
        spec.copy.run();
        page.settle();
        List<Transfer> copies = queue.all();
        assertEquals(1, copies.size());
        assertEquals(NAS + "The Salt Road (2023).mkv", copies.get(0).source);
        assertEquals(14 * GB, copies.get(0).size);
        assertNotNull(page.text("Follow it in Files › Transfers."));
        assertNull("on its way already", held(film).copy);
        page.pressText("Undo");
        assertNotNull("offered again", held(film).copy);
    }

    @Test
    public void notWithACopyHereOrForAFileThatIsHere() throws Exception
    {
        Movie far = film(1, NAS + "The Salt Road (2023).mkv", 77);
        film(2, "/storage/emulated/0/Movies/The Salt Road (2023) 4K.mkv", 77);
        Movie home = film(3, "/storage/emulated/0/Movies/Home video.mkv", 0);
        page = new PeopleScreen("home", library);
        assertNull(held(far).copy);
        assertNull(held(home).copy);
    }

    @Test
    public void aHeldShowIsAllOfItsEpisodesThatArentHere() throws Exception
    {
        series();
        page = new PeopleScreen("home", library);
        LibraryItemMenu.Spec spec = held(show);
        assertEquals("four of five: one is here", "Copy to this device\nTo TV Shows · 8 GB", spec.copyLabel);
        spec.copy.run();
        page.settle();
        assertEquals(4, queue.all().size());
        assertNotNull(page.text("4 videos · follow them in Files › Transfers."));
    }

    private void more()
    {
        details = new PreviewMoviePage(page.activity(), ArrayObjectAdapter::new, action -> {
        });
        details.setSnapshot(library);
        details.bindShow(show, () -> {
        });
        List<Episode> first = new ArrayList<>();
        List<Episode> second = new ArrayList<>();
        for (Entry entry : library.episodes)
        {
            Episode episode = (Episode) entry.media;
            (episode.getSeasonNumber() == 1 ? first : second).add(episode);
        }
        ShowPageFiles.give(details, first, second);
        page.show(details);
        page.settle();
        View more = details.findViewWithTag("action:More");
        page.press(more);
    }

    @Test
    public void detailsMoreHasTheSeasonAndTheWholeShow() throws Exception
    {
        series();
        page = new PeopleScreen("home", library);
        more();
        assertNotNull(page.onTop().toString(), page.text("Copy this season"));
        assertNotNull(page.text("To TV Shows · Season 1 · 4 GB"));
        assertNotNull(page.text("Copy the whole show"));
        assertNotNull(page.text("To TV Shows · 8 GB"));
        page.focus("Copy this season");
        page.picture("details-more-copy-show");
        page.press(page.clickable("Copy this season"));
        assertEquals(2, queue.all().size());
        assertNotNull(page.text("2 videos · follow them in Files › Transfers."));
        assertTrue(page.onTop().toString(), String.join("", page.onTop()).contains("Season 1 of Harbour Lights"));
    }

    @Test
    public void guestCopiesNothing() throws Exception
    {
        series();
        UserSwitchAccess.now(app, People.of(app).guest().id);
        page = new PeopleScreen("home", library);
        more();
        page.press(page.clickable("Copy the whole show"));
        assertTrue(queue.all().isEmpty());
    }
}
