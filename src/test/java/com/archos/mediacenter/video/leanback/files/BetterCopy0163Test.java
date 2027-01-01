package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediaprovider.video.VideoStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** #366 (AI_PICKS.md `05`, `06`): Worth a Better Copy, with a made-up library, Radarr and Sonarr. */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class BetterCopy0163Test
{
    private static final String PLACE = "smb://seedbox/media/";
    private static final String GLASS = "2019 · Film · 720p, 1.8 Mb/s · stereo only";

    private Application app;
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
        app.getSharedPreferences("supernova_better_copies", 0).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        CareSpace.forget();
        CareCopies.forget();
        RealLibrary.empty();
        radarr = FakeServer.arr("Radarr").connect(app, MediaServer.RADARR)
            .says("GET /api/v3/movie", "[{'id':9,'title':'Glass Garden','tmdbId':201,"
                + "'movieFile':{'qualityCutoffNotMet':true}}]")
            .says("POST /api/v3/command", 201, "{'id':1}");
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR)
            .says("GET /api/v3/series", "[{'id':4,'title':'Copper Coast','tmdbId':700}]")
            .says("GET /api/v3/episodefile", "[{'seasonNumber':1,'qualityCutoffNotMet':true}]")
            .says("POST /api/v3/command", 201, "{'id':1}");
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        CareCopies.forget();
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        radarr.close();
        sonarr.close();
        PreviewLibraryLoader.cached = null;
    }

    private static Entry film(int id, String name, int year, String picture, double megabits, String sound)
    {
        int lines = picture.isEmpty() ? 0 : Integer.parseInt(picture.replace("p", ""));
        Movie film = new Movie(id, PLACE + "Films/" + name + ".mkv", name, id, "A film.", year, 7, "", null, 6_000_000,
                               0, 0, 0, false, false, false, false, id, id, lines * 16 / 9, lines, sound, null, null,
                               null, 0, 1, 1000, 0);
        Entry entry = new Entry(film, 1_778_000_000L, 0, "Drama");
        entry.resolution = picture;
        entry.bitrate = (long) (megabits * 1_000_000);
        entry.audio = sound;
        entry.codec = "H.264";
        entry.container = "MKV";
        entry.onlineId = id;
        return entry;
    }

    private static Entry part(long show, String name, int season, int number, String picture, String container)
    {
        int lines = picture.equals("SD") ? 480 : Integer.parseInt(picture.replace("p", ""));
        Episode part = new Episode(show * 1000 + season * 100 + number, show, season, number, "Part " + number, 0, 0, "",
                                   "", name, PLACE + "TV/" + name + " S" + season + "E" + number + "." + container,
                                   null, null, 2_700_000, 0, 0, 0, false, false, false, false, 1, 100, lines * 16 / 9,
                                   lines, null, null, null, null, 0, 1, 1000);
        Entry entry = new Entry(part, 1, show, "Drama");
        entry.resolution = picture;
        entry.container = container;
        entry.codec = container.equals("AVI") ? "XviD" : "H.264";
        entry.bitrate = 5_000_000;
        entry.onlineId = show;
        return entry;
    }

    private static Snapshot library()
    {
        Snapshot library = new Snapshot();
        library.technical.addAll(List.of(
            film(201, "Glass Garden", 2019, "720p", 1.8, "AAC · Stereo"),
            film(202, "Night Harbour", 2022, "1080p", 8, "AAC · Stereo"),
            film(203, "Old Mill", 1973, "1080p", 2.1, "AC3 · 5.1"),
            film(204, "A Good One", 2021, "1080p", 9, "DTS · 5.1"),
            film(205, "Made in Mono", 1948, "1080p", 9, "FLAC · Mono"),
            film(206, "Never Looked Into", 2020, "", 0, "")));
        for (int number = 1; number <= 6; number++)
        {
            library.technical.add(part(700, "Copper Coast", 1, number, "SD", "AVI"));
            library.technical.add(part(701, "Salt Road", 1, number, "1080p", "MKV"));
            library.technical.add(part(701, "Salt Road", 2, number, "720p", "MKV"));
        }
        library.technical.add(part(701, "Salt Road", 0, 1, "SD", "MKV"));
        for (Entry file : library.technical)
        {
            if (file.media instanceof Movie)
            {
                library.movies.add(file);
            }
        }
        return library;
    }

    private static List<String> lines(List<WeakCopies.Item> items)
    {
        List<String> lines = new ArrayList<>();
        items.forEach(item -> lines.add(item.line + " [" + item.weakness.words + "]"));
        return lines;
    }

    @Test
    public void weakCopiesAreListedWorstFirstEachWithOneLabel()
    {
        assertEquals(List.of(GLASS + " [Low quality]", "TV show · Season 1 · 480p · AVI files [Old format]",
                             "2022 · Film · 1080p · no surround track [Stereo only]",
                             "1973 · Film · 1080p, 2.1 Mb/s [Low bitrate]",
                             "TV show · Season 2 · 720p while Season 1 is 1080p [Mixed quality]"),
                     lines(WeakCopies.of(library(), Set.of(), true, true)));
        assertEquals("only what Sonarr could replace", 2, WeakCopies.of(library(), Set.of(), false, true).size());
        WeakCopies.Item first = WeakCopies.of(library(), Set.of(), true, true).get(0);
        assertEquals(4, WeakCopies.of(library(), Set.of(first.key()), true, true).size());
    }

    @Test
    public void aFilmWithAGoodCopyBesideAWeakOneIsNotListed()
    {
        Snapshot library = new Snapshot();
        library.technical.add(film(201, "Glass Garden", 2019, "720p", 1.8, "AAC · Stereo"));
        library.technical.add(film(201, "Glass Garden", 2019, "1080p", 9, "DTS · 5.1"));
        assertEquals(List.of(), lines(WeakCopies.of(library, Set.of(), true, true)));
    }

    private void libraryCare()
    {
        page = new PeopleScreen("network", library());
        page.tabs().tab(FilesPage.LIBRARY_CARE).requestFocus();
        page.settle();
    }

    private void open() throws Exception
    {
        libraryCare();
        page.pressText(CareCopies.NAME);
        page.settle();
    }

    @Test
    public void withoutAServerThereIsNoSuchRow()
    {
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        libraryCare();
        assertNull(page.text(CareCopies.NAME));
    }

    @Test
    public void keepTakesItOffForGoodAndUndoBringsItBack() throws Exception
    {
        open();
        assertNotNull(page.text(GLASS));
        View find = page.clickable("Find a better copy");
        assertTrue(find.requestFocus());
        page.settle();
        page.picture("better-copy-05");
        TextView words = (TextView) page.clickable("Keep this one");
        assertTrue("all of its words show", words.getLayout().getEllipsisCount(0) == 0
            && words.getLayout().getLineWidth(0) <= words.getWidth() - words.getCompoundPaddingLeft()
                                                        - words.getCompoundPaddingRight());
        page.pressText("Keep this one");
        page.settle();
        assertNull(page.text(GLASS));
        assertEquals(1, BetterCopies.kept(app).size());
        page.press("undo.notice.undo");
        assertNotNull(page.text(GLASS));
        assertEquals(Set.of(), BetterCopies.kept(app));
        assertFalse("nobody was asked for anything", radarr.asked.contains("POST /api/v3/command"));
    }

    @Test
    public void findAsksRadarrOnceTheNoticeHasGoneAndShowsItComing() throws Exception
    {
        open();
        radarr.says("GET /api/v3/queue/details", "[{'movieId':9,'size':1000,'sizeleft':690,"
            + "'quality':{'quality':{'name':'WEBDL-1080p','resolution':1080}}}]");
        page.pressText("Find a better copy");
        page.settle();
        assertNotNull(page.text("Radarr is searching for Glass Garden"));
        assertNotNull(page.text("2019 · Film · Radarr is looking for a better copy"));
        assertFalse("not before Undo has gone", radarr.asked.contains("POST /api/v3/command"));
        page.press("undo.notice.understood");
        page.waitFor(() -> page.text("Downloading 31%") != null);
        assertTrue(radarr.bodies.contains("{\"name\":\"MoviesSearch\",\"movieIds\":[9]}"));
        assertNotNull(page.text("2019 · Film · Radarr found a 1080p copy · downloading"));
        page.settle();
        page.picture("better-copy-06");
    }

    @Test
    public void undoAsksNobody() throws Exception
    {
        open();
        page.pressText("Find a better copy");
        page.settle();
        page.press("undo.notice.undo");
        page.settle();
        assertNotNull(page.text(GLASS));
        assertEquals(Map.of(), BetterCopies.asked(app));
        assertFalse(radarr.asked.contains("POST /api/v3/command"));
    }

    // A better copy arrives

    private static Snapshot of(Entry... files)
    {
        Snapshot library = new Snapshot();
        library.technical.addAll(List.of(files));
        return library;
    }

    private static Entry real(String path, long online, long show)
    {
        Entry entry = new Entry(RealLibrary.read(path), 1, show, "Drama");
        entry.onlineId = online;
        entry.resolution = "SD";
        return entry;
    }

    @Test
    public void theNewCopyGoesOnWhereTheOldOneWasEvenAfterThatHasGone() throws Exception
    {
        String old = PLACE + "Films/Glass Garden DVD.avi";
        RealLibrary.film(old, "Glass Garden", 201);
        RealLibrary.stopped(old, 6_000_000, 1_500_000);
        Snapshot before = of(real(old, 201, 0));
        BetterCopies.asked(app, WeakCopies.of(before, Set.of(), true, false).get(0), 9, System.currentTimeMillis());
        // Watched some more while Radarr was looking
        RealLibrary.stopped(old, 6_000_000, 2_400_000);
        BetterCopies.arrived(app, before);
        assertEquals(1, BetterCopies.asked(app).size());
        RealLibrary.empty();
        String fresh = PLACE + "Films/Glass Garden 1080p.mkv";
        RealLibrary.film(fresh, "Glass Garden", 201);
        BetterCopies.arrived(app, of(real(fresh, 201, 0)));
        assertEquals(2_400_000, RealLibrary.number(fresh, VideoStore.Video.VideoColumns.BOOKMARK));
        assertEquals("nothing more to wait for", Map.of(), BetterCopies.asked(app));
    }

    @Test
    public void eachEpisodeGetsItsOwnPlaceAndTheOthersAreWaitedFor() throws Exception
    {
        List<String> old = List.of(PLACE + "TV/Coast 1.avi", PLACE + "TV/Coast 2.avi");
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < 2; i++)
        {
            RealLibrary.episode(old.get(i), "Copper Coast", 700, 1, i + 1);
            RealLibrary.stopped(old.get(i), 2_700_000, 600_000 * (i + 1));
            entries.add(real(old.get(i), 700, RealLibrary.show(old.get(i))));
        }
        WeakCopies.Item season = WeakCopies.of(of(entries.toArray(new Entry[0])), Set.of(), false, true).get(0);
        BetterCopies.asked(app, season, 4, System.currentTimeMillis());
        String fresh = PLACE + "TV/Coast 2 1080p.mkv";
        RealLibrary.episode(fresh, "Copper Coast", 700, 1, 2);
        BetterCopies.arrived(app, of(entries.get(0), real(fresh, 700, RealLibrary.show(fresh))));
        assertEquals(1_200_000, RealLibrary.number(fresh, VideoStore.Video.VideoColumns.BOOKMARK));
        assertEquals("the first is still to come", 1, BetterCopies.asked(app).size());
    }
}
