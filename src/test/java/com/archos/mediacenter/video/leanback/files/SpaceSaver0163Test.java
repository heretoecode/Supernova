package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.FinishedCard;
import com.archos.mediacenter.video.leanback.PageInFront;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.leanback.ServedFolder;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.ViewerProgress;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * #365 (ARR_SPACE_NIGHT.md, `ideas-v1/tv/01`): Space Saver, and "Remove watched titles by themselves": made-up files
 * on a made-up server, and a made-up Radarr and Sonarr.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class SpaceSaver0163Test
{
    private static final long GB = 1_000_000_000L;
    private static final long NOW = System.currentTimeMillis();
    private static final String PLACE = "smb://seedbox/media/";

    private Application app;
    private ServedFolder server;
    private FakeServer radarr;
    private FakeServer sonarr;
    private PeopleScreen page;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        app.getSharedPreferences("supernova_space_saver_choices", 0).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        CareSpace.forget();
        RealLibrary.empty();
        server = new ServedFolder();
        RealLibrary.folders(server.at("Films"), server.at("TV"));
        String disks = "[{'path':'/media','freeSpace':580000000000,'totalSpace':2000000000000}]";
        radarr = FakeServer.arr("Radarr").connect(app, MediaServer.RADARR)
            .says("GET /api/v3/rootfolder", "[{'path':'/media/films'}]").says("GET /api/v3/diskspace", disks)
            .says("PUT /api/v3/movie/editor", 202, "[]");
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR)
            .says("GET /api/v3/rootfolder", "[{'path':'/media/tv'}]").says("GET /api/v3/diskspace", disks)
            .says("PUT /api/v3/episode/monitor", 202, "[]");
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        radarr.close();
        sonarr.close();
        server.close();
        PreviewLibraryLoader.cached = null;
    }

    private static Entry film(int id, String name, long gb, boolean watched, int resume, int height)
    {
        Movie film = new Movie(id, PLACE + "Films/" + name + ".mkv", name, id, "A film.", 2001, 7, "", null, 6_000_000,
                               resume, 0, 0, watched, false, false, false, id, id, height * 16 / 9, height, "Atmos",
                               null, null, null, 0, 1, 1000, 0);
        Entry entry = new Entry(film, 1_778_000_000L, 0, "Drama");
        entry.bytes = gb * GB;
        entry.resolution = height > 1080 ? "4K" : "1080p";
        entry.onlineId = id;
        entry.playedAt = watched ? NOW / 1000 - TimeUnit.DAYS.toSeconds(20) : 0;
        return entry;
    }

    private static Entry part(long show, String name, int season, int number, boolean watched)
    {
        Episode part = new Episode(show * 1000 + season * 100 + number, show, season, number, "Part " + number, 0, 0, "",
                                   "", name, PLACE + "TV/" + name + " S" + season + "E" + number + ".mkv", null, null,
                                   2_700_000, 0, 0, 0, watched, false, false, false, 1, 100, 1920, 1080, null, null,
                                   null, null, 0, 1, 1000);
        Entry entry = new Entry(part, 1, show, "Drama");
        entry.bytes = 2 * GB;
        return entry;
    }

    private static Snapshot watchedAndNot()
    {
        Snapshot library = new Snapshot();
        for (Entry film : List.of(film(101, "Glass Garden", 58, true, 0, 2160), film(102, "Anchor", 31, true, 0, 1080),
                                  film(103, "Half Way", 20, true, 60_000, 1080), film(104, "New", 40, false, 0, 1080)))
        {
            library.movies.add(film);
            library.technical.add(film);
        }
        for (int number = 1; number <= 8; number++)
        {
            library.technical.add(part(700, "Copper Coast", 1, number, true));
            library.technical.add(part(700, "Copper Coast", 2, number, false));
            library.technical.add(part(701, "Salt Road", 1, number, number < 3));
        }
        for (int show = 700; show <= 701; show++)
        {
            String name = show == 700 ? "Copper Coast" : "Salt Road";
            Entry of = new Entry(new Tvshow(show, name, null, 2, 16, 8, PLACE + "TV/" + name), 1, show, "Drama");
            of.onlineId = show;
            library.shows.add(of);
        }
        return library;
    }

    @Test
    public void onlyWhatWasFinishedIsListedTheBiggestFirst()
    {
        List<WatchedSpace.Item> items = WatchedSpace.of(watchedAndNot(), Set.of());
        List<String> lines = new ArrayList<>();
        items.forEach(item -> lines.add(item.line()));
        String day = WatchedSpace.day(NOW - TimeUnit.DAYS.toMillis(20));
        assertEquals(List.of("Film · watched " + day + " · 58 GB · 4K", "Film · watched " + day + " · 31 GB",
                             "TV show · Season 1 watched, Season 2 not started · 16 GB"), lines);
        assertEquals("only the watched season would go", 8, items.get(2).files.size());
        assertFalse(items.get(2).whole);
        assertEquals(2, WatchedSpace.of(watchedAndNot(), Set.of(items.get(0).title)).size());
    }

    @Test
    public void seasonsAreNamedShortly()
    {
        assertEquals("Season 2", WatchedSpace.names(new TreeSet<>(Set.of(2))));
        assertEquals("Seasons 1 and 2", WatchedSpace.names(new TreeSet<>(Set.of(1, 2))));
        assertEquals("Seasons 1–4", WatchedSpace.names(new TreeSet<>(Set.of(1, 2, 3, 4))));
        assertEquals("Seasons 1, 3 and 5 and Specials", WatchedSpace.names(new TreeSet<>(Set.of(0, 1, 3, 5))));
        assertEquals("Specials", WatchedSpace.names(new TreeSet<>(Set.of(0))));
    }

    private void libraryCare()
    {
        page = new PeopleScreen("network", watchedAndNot());
        page.tabs().tab(FilesPage.LIBRARY_CARE).requestFocus();
        page.settle();
    }

    private void spaceSaver() throws Exception
    {
        libraryCare();
        assertNotNull(page.text("Watched titles still take 105 GB"));
        page.clickable("Space Saver").requestFocus();
        page.settle();
        page.picture("space-i01-library-care");
        page.pressText("Space Saver");
        page.settle();
    }

    @Test
    public void thePageShowsTheRoomAndWhatCouldGo() throws Exception
    {
        radarr.says("GET /api/v3/movie", "[{'id':9,'tmdbId':101,'sizeOnDisk':58000000000},"
            + "{'id':8,'tmdbId':102,'sizeOnDisk':31000000000}]");
        sonarr.says("GET /api/v3/series", "[{'id':4,'tmdbId':700,'statistics':{'sizeOnDisk':32000000000}}]");
        spaceSaver();
        page.waitFor(() -> page.find("space.room") != null);
        page.settle();
        assertNotNull(page.text("580 GB free · Radarr and Sonarr report it"));
        assertNotNull(page.text("Watched titles take 105 GB of that (the amber mark)"));
        page.picture("space-i01-page");
        // Keep: off the list, and back with Undo
        View keep = page.clickable("Keep");
        assertTrue(keep.requestFocus());
        keep.performClick();
        page.settle();
        String line = "Film · watched " + WatchedSpace.day(NOW - TimeUnit.DAYS.toMillis(20)) + " · 58 GB · 4K";
        assertNull(page.text(line));
        assertEquals(1, SpaceChoices.kept(app).size());
        page.press("undo.notice.undo");
        assertNotNull(page.text(line));
        assertEquals(Set.of(), SpaceChoices.kept(app));
        // Remove: the one question every removal asks
        page.pressText("Remove");
        page.waitFor(() -> page.find("delete.warning") != null);
        assertEquals("delete.keep", page.focused());
    }

    @Test
    public void switchedOffThereIsNoSuchRow() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(Requests.SPACE_SAVER, Requests.SPACE_OFF).commit();
        libraryCare();
        assertNull(page.text("Space Saver"));
    }

    // Remove watched titles by themselves

    private void finished(String path, int daysAgo)
    {
        ContentValues values = new ContentValues();
        values.put(VideoStore.Video.VideoColumns.BOOKMARK, -2);
        values.put(VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED,
                   daysAgo < 0 ? 0 : NOW / 1000 - TimeUnit.DAYS.toSeconds(daysAgo));
        assertEquals(1, app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values, "_data=?",
                                                        new String[] {path}));
    }

    private static Entry entry(Video video, long online, long show)
    {
        Entry entry = new Entry(video, NOW / 1000, show, "Drama");
        entry.bytes = 2_100_000_000L;
        entry.onlineId = online;
        return entry;
    }

    private void library(Entry... files)
    {
        Snapshot library = new Snapshot();
        for (Entry file : files)
        {
            library.technical.add(file);
        }
        PreviewLibraryLoader.cached = library;
    }

    private Entry film(String name, long online, int daysAgo) throws Exception
    {
        String path = server.add("Films/" + name + ".mkv");
        RealLibrary.film(path, name, online);
        finished(path, daysAgo);
        return entry(RealLibrary.read(path), online, 0);
    }

    private void radarrHolds(String name, long size)
    {
        radarr.says("GET /api/v3/movie", "[{'id':9,'title':'" + name + "','tmdbId':101,'monitored':true,'movieFile':"
            + "{'path':'/media/films/" + name + ".mkv','size':" + size + "}}]");
    }

    private boolean now(long user)
    {
        return ReflectionHelpers.callStaticMethod(UserSwitch.class, "now", ClassParameter.from(Context.class, app),
                                                  ClassParameter.from(long.class, user));
    }

    private void clearOut(int days)
    {
        ClearOut.run(app, days, NOW);
    }

    @Test
    public void nothingEverGoesByItselfUnlessThatWasChosen() throws Exception
    {
        library(film("Glass Garden", 101, 400));
        radarrHolds("Glass Garden", 2_100_000_000L);
        assertEquals(0, ClearOut.days(app));
        ClearOut.whenDue(app);
        assertEquals("not even looked", 0, SpaceChoices.looked(app));
        assertTrue(server.has("Films/Glass Garden.mkv"));
        assertEquals(List.of(), radarr.asked);
    }

    @Test
    public void aFilmGoesAfterItsDaysAndRadarrHearsFirst() throws Exception
    {
        library(film("Glass Garden", 101, 8));
        radarrHolds("Glass Garden", 2_100_000_000L);
        clearOut(30);
        assertTrue("its days aren't over", server.has("Films/Glass Garden.mkv"));
        clearOut(7);
        assertFalse(server.has("Films/Glass Garden.mkv"));
        assertEquals("{\"movieIds\":[9],\"monitored\":false}", radarr.bodies.get(radarr.bodies.size() - 1));
        assertEquals("Glass Garden", SpaceChoices.went(app).get(0).name());
        assertEquals(2_100_000_000L, SpaceChoices.went(app).get(0).bytes());
    }

    @Test
    public void whateverIsNotCertainStays() throws Exception
    {
        Entry film = film("Glass Garden", 101, 30);
        library(film);
        radarrHolds("Glass Garden", 2_000_000_000L);
        clearOut(7);
        assertTrue("not the file Radarr has", server.has("Films/Glass Garden.mkv"));
        radarrHolds("Glass Garden", 2_100_000_000L);
        radarr.says("PUT /api/v3/movie/editor", 500, "{}");
        clearOut(7);
        assertTrue("Radarr couldn't be told", server.has("Films/Glass Garden.mkv"));
        radarr.says("PUT /api/v3/movie/editor", 202, "[]");
        SpaceChoices.keep(app, Titles.of(film), true);
        clearOut(7);
        assertTrue("it is kept", server.has("Films/Glass Garden.mkv"));
        SpaceChoices.keep(app, Titles.of(film), false);
        finished(server.at("Films/Glass Garden.mkv"), -1);
        clearOut(7);
        assertTrue("nobody knows when", server.has("Films/Glass Garden.mkv"));
        finished(server.at("Films/Glass Garden.mkv"), 30);
        MediaServer.RADARR.disconnect(app);
        clearOut(7);
        assertTrue("outside what Radarr manages", server.has("Films/Glass Garden.mkv"));
        assertEquals(List.of(), SpaceChoices.went(app));
    }

    @Test
    public void aFilmStaysUntilEveryUserHasFinishedIt() throws Exception
    {
        Entry film = film("Glass Garden", 101, 30);
        library(film);
        radarrHolds("Glass Garden", 2_100_000_000L);
        long alex = People.of(app).addPerson("Alex", "Rocket").id;
        try
        {
            clearOut(7);
            assertTrue(server.has("Films/Glass Garden.mkv"));
            assertTrue(now(alex));
            library(film);
            finished(server.at("Films/Glass Garden.mkv"), 3);
            clearOut(7);
            assertTrue("the last of them only just has", server.has("Films/Glass Garden.mkv"));
            finished(server.at("Films/Glass Garden.mkv"), 9);
            clearOut(7);
            assertFalse(server.has("Films/Glass Garden.mkv"));
        }
        finally
        {
            Bundle fresh = new Bundle();
            fresh.putLong(ViewerProgress.ONLY, Person.FIRST);
            fresh.putLong(ViewerProgress.FORGET, Person.FIRST);
            app.getContentResolver().call(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, ViewerProgress.CALL, null, fresh);
        }
    }

    @Test
    public void aShowStaysWhileAnEpisodeIsLeftAndSonarrKeepsFetchingNewOnes() throws Exception
    {
        List<String> paths = List.of(server.add("TV/Coast 1.mkv"), server.add("TV/Coast 2.mkv"));
        Entry[] parts = new Entry[2];
        for (int i = 0; i < 2; i++)
        {
            RealLibrary.episode(paths.get(i), "Copper Coast", 700, 1, i + 1);
            parts[i] = entry(RealLibrary.read(paths.get(i)), 700, RealLibrary.show(paths.get(i)));
        }
        library(parts);
        sonarr.says("GET /api/v3/series", "[{'id':4,'title':'Copper Coast','tmdbId':700}]")
            .says("GET /api/v3/episodefile", "[{'path':'/media/tv/Coast 1.mkv','size':2100000000},"
                + "{'path':'/media/tv/Coast 2.mkv','size':2100000000}]")
            .says("GET /api/v3/episode", "[{'id':40,'seasonNumber':1,'episodeNumber':1},"
                + "{'id':41,'seasonNumber':1,'episodeNumber':2},{'id':42,'seasonNumber':2,'episodeNumber':1}]");
        finished(paths.get(0), 30);
        clearOut(7);
        assertEquals(2, server.in("TV").size());
        finished(paths.get(1), 30);
        clearOut(7);
        assertEquals(List.of(), server.in("TV"));
        assertEquals("{\"episodeIds\":[40,41],\"monitored\":false}", sonarr.bodies.get(sonarr.bodies.size() - 1));
        assertFalse("the show itself goes on", sonarr.asked.contains("PUT /api/v3/series/editor"));
    }

    // Ask in a week

    private static void press(View card, int key)
    {
        ((FinishedCard) card).handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        ((FinishedCard) card).handleKey(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    @Test
    public void aWeekLaterHomeAsksOnceMore() throws Exception
    {
        Snapshot library = watchedAndNot();
        String title = Titles.of(library.movies.get(0));
        SpaceChoices.askInAWeek(app, title, NOW);
        assertEquals(Set.of(), SpaceChoices.toAsk(app, NOW));
        assertEquals(Set.of(title), SpaceChoices.toAsk(app, NOW + SpaceChoices.A_WEEK_MS));
        SpaceChoices.askInAWeek(app, title, NOW - SpaceChoices.A_WEEK_MS);
        page = new PeopleScreen("home", library);
        PageInFront.arrived((FragmentActivity) page.activity());
        Class<?> again = Class.forName("com.archos.mediacenter.video.leanback.SpaceAgain");
        ReflectionHelpers.callStaticMethod(again, "ask", ClassParameter.from(Activity.class, page.activity()));
        page.settle();
        View card = page.find("finished.card");
        assertNotNull(card);
        assertEquals("Glass Garden", ((TextView) page.find("finished.title")).getText().toString());
        assertEquals("finished.Keep it", page.focused());
        page.picture("space-i02-a-week-later");
        press(card, KeyEvent.KEYCODE_BACK);
        page.settle();
        assertNull(page.find("finished.card"));
        assertEquals("asked once", Set.of(), SpaceChoices.toAsk(app, NOW + 10 * SpaceChoices.A_WEEK_MS));
        assertEquals("and nothing was decided", Set.of(), SpaceChoices.kept(app));
        assertTrue(((ViewGroup) page.pages).getChildCount() > 0);
    }
}
