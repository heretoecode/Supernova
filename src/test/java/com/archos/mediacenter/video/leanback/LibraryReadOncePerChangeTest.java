package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediaprovider.video.LibraryCount;
import com.archos.mediaprovider.video.LoaderUtils;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoOpenHelper;
import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/**
 * #333 (29 Dec report): 33 library reads for 14 page visits. A scan that found nothing, a thumbnail or a restart
 * reads nothing now; whatever a page shows is still read as soon as it changes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class LibraryReadOncePerChangeTest
{
    private static final Uri FILES = VideoStore.Video.Media.EXTERNAL_CONTENT_URI;

    private Context app;

    @Before
    public void aSmallLibrary() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app)
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
        try (VideoOpenHelper helper = new VideoOpenHelper(app))
        {
            var library = helper.getWritableDatabase();
            for (int film = 1; film <= 3; film++)
            {
                library.execSQL("INSERT INTO files(_id,remote_id,_data,title,media_type,volume_hidden,"
                                    + "Archos_smbserver,date_added,ArchosMediaScraper_id,ArchosMediaScraper_type) "
                                    + "VALUES(?,?,?,?,3,0,0,?,?,11)",
                                new Object[] {film, film, "/storage/films/Film " + film + ".mkv", "Film " + film,
                                              film, film});
                library.execSQL("INSERT INTO movie(_id,video_id,name_movie,m_online_id,backdrop_url_movie) "
                                    + "VALUES(?,?,?,?,?)",
                                new Object[] {film, film, "Film " + film, 50_000 + film,
                                              "https://image.example/" + film + ".jpg"});
            }
            library.execSQL("INSERT INTO show(_id,name_show,s_online_id) VALUES(1,'A Show',900)");
            library.execSQL("INSERT INTO show_backdrops(_id,show_id,s_bd_large_url) "
                            + "VALUES(4,1,'https://image.example/show.jpg')");
            library.execSQL("UPDATE show SET s_backdrop_id=4 WHERE _id=1");
            library.execSQL("INSERT INTO files(_id,remote_id,_data,title,media_type,volume_hidden,Archos_smbserver,"
                            + "date_added,ArchosMediaScraper_id,ArchosMediaScraper_type) "
                            + "VALUES(9,9,'/storage/shows/E1.mkv','E1',3,0,0,9,9,12)");
            library.execSQL("INSERT INTO episode(_id,video_id,show_episode,season_episode,number_episode,"
                            + "name_episode,e_online_id) VALUES(9,9,1,1,1,'One',901)");
        }
        PreviewLibraryLoader.cached = null;
        PreviewAsyncFixtures.forgetCopy();
        LibraryChanges.watch(app);
        LibraryChanges.changed();
    }

    @After
    public void close() throws Exception
    {
        PreviewAsyncFixtures.forgetCopy();
        PreviewLibraryLoader.cached = null;
    }

    private Snapshot visit()
    {
        PreviewLibraryLoader page = new PreviewLibraryLoader(app);
        try (Cursor rows = page.loadInBackground())
        {
            assertNotNull(page.snapshot);
        }
        return page.snapshot;
    }

    private int reads(Runnable change)
    {
        visit();
        int before = PreviewLibraryLoader.READS.get();
        change.run();
        // Every write is announced, whether a page shows it or not.
        LibraryChanges.changed();
        visit();
        return PreviewLibraryLoader.READS.get() - before;
    }

    private void write(String column, Object value)
    {
        ContentValues row = new ContentValues();
        row.put(column, String.valueOf(value));
        assertEquals(1, app.getContentResolver().update(FILES, row, "_id=?", new String[] {"1"}));
    }

    @Test
    public void whatNoPageShowsReadsNothing()
    {
        assertEquals("a scan that found nothing", 0, reads(() -> LoaderUtils.notifyCategoryRowsIfReady(app)));
        assertEquals("a thumbnail tried", 0, reads(() -> write("Archos_thumbTry", 4)));
        assertEquals("the subtitles' delay", 0, reads(() -> write("Archos_playerSubtitleDelay", 250)));
        assertEquals("half an hour later", 0, reads(() -> {
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMinutes(31));
        }));
    }

    @Test
    public void whatAPageShowsIsReadOnce()
    {
        assertEquals("watched a while", 1, reads(() -> write("bookmark", 90_000)));
        assertEquals("a folder left out", 1, reads(() -> {
            PreferenceManager.getDefaultSharedPreferences(app)
                .edit()
                .putStringSet("supernova_library_exclusions", java.util.Set.of("/storage/films/none"))
                .commit();
        }));
        assertEquals("a file has gone", 1, reads(() -> {
            app.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0).edit().putString("media:2", "x").commit();
            LibraryCount.raise(app);
        }));
        assertEquals("the history", 1, reads(() -> PreviewLibraryLoader.invalidateHistoryCache(app)));
    }

    @Test
    public void aRestartShowsTheCopyAndReadsNothing() throws Exception
    {
        Snapshot before = visit();
        assertEquals(3, before.movies.size());
        assertEquals(1, before.shows.size());
        Path copy = app.getCacheDir().toPath().resolve("preview-library-v42");
        try (var out = new java.io.ObjectOutputStream(Files.newOutputStream(copy)))
        {
            out.writeObject(before);
        }
        PreviewLibraryLoader.cached = null;
        LibraryChanges.changed();
        int reads = PreviewLibraryLoader.READS.get();
        Snapshot after = visit();
        assertEquals("nothing has changed since", reads, PreviewLibraryLoader.READS.get());
        assertEquals("the copy says all that the library said", LibraryMark.of(before), LibraryMark.of(after));
        Entry show = after.shows.get(0);
        assertEquals(Uri.parse("https://image.example/show.jpg"), show.backdrop);
        assertSame("and it is the one in memory", after, visit());
        PreviewLibraryLoader.cached = null;
        write("bookmark", 5);
        visit();
        assertEquals("a change while Supernova was away", reads + 1, PreviewLibraryLoader.READS.get());
    }

    /** Whoever announces a change by hand counts it too; a bare notice would be taken for one that says nothing. */
    @Test
    public void everyChangeAnnouncedByHandIsCounted() throws Exception
    {
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java")))
        {
            List<String> bare = files.filter(file -> file.toString().endsWith(".java"))
                                    .filter(file -> read(file).contains("notifyChange(VideoStore"))
                                    .map(Path::toString)
                                    .collect(Collectors.toList());
            assertTrue(bare.toString(), bare.isEmpty());
        }
    }

    private static String read(Path file)
    {
        try
        {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            return text.replaceAll("\\s+|com\\.archos\\.mediaprovider\\.video\\.", "");
        }
        catch (java.io.IOException unreadable)
        {
            throw new java.io.UncheckedIOException(unreadable);
        }
    }
}
