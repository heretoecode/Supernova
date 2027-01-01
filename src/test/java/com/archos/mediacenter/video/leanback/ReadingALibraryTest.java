package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.withSettings;

import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;
import com.archos.mediaprovider.ArchosMediaCommon;
import com.archos.mediaprovider.VideoDb;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** R382: a reading of the library asks for little memory for each file, and says the same words once. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class ReadingALibraryTest
{
    private static final int FILMS = 1_000;
    private static final int EPISODES = 1_000;
    private static final int SHOW = 800_001;

    private Context app;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PeopleScreen.ready();
        PreviewAsyncFixtures.holdLookUps();
        People.reread();
        RealLibrary.empty();
        fill(VideoDb.getHolder(app).get());
    }

    @After
    public void close() throws Exception
    {
        PreviewAsyncFixtures.drain();
        PreviewLibraryLoader.cached = null;
    }

    private static long file(SQLiteDatabase library, String folder, String name, int kind, long match)
    {
        ContentValues row = new ContentValues();
        row.put("_data", "smb://nas/films/" + folder + "/" + name + ".mkv");
        row.put("_display_name", name + ".mkv");
        row.put("_size", 1_500_000_000L + match);
        row.put("date_added", 1_700_000_000L + match);
        row.put("date_modified", 1_700_000_000L + match);
        row.put("mime_type", "video/x-matroska");
        row.put("title", name);
        row.put("media_type", 3);
        long id = library.insertOrThrow("files_scanned", null, row) + ArchosMediaCommon.SCANNED_ID_OFFSET;
        library.execSQL("UPDATE files SET ArchosMediaScraper_id=?,ArchosMediaScraper_type=?,duration=5400000,"
                            + "width=1920,height=1080 WHERE remote_id=?",
                        new Object[] {match, kind, id});
        return id;
    }

    private static void fill(SQLiteDatabase library)
    {
        library.beginTransaction();
        for (int number = 1; number <= FILMS; number++)
        {
            String name = "The Clockwork Observatory " + number;
            ContentValues film = new ContentValues();
            film.put("_id", 700_000 + number);
            film.put("video_id", file(library, name + " (2001)", name, 11, 700_000 + number));
            film.put("name_movie", name);
            film.put("year_movie", 2001);
            film.put("m_online_id", 80_000_000 + number);
            film.put("m_genres", "Drama, Mystery");
            library.insertOrThrow("movie", null, film);
        }
        ContentValues show = new ContentValues();
        show.put("_id", SHOW);
        show.put("name_show", "The Borrowed Marmalade Club");
        show.put("s_online_id", 81_000_000);
        show.put("s_genres", "Comedy");
        library.insertOrThrow("show", null, show);
        for (int number = 1; number <= EPISODES; number++)
        {
            int season = (number - 1) / 20 + 1;
            String name = "The Borrowed Marmalade Club S" + season + "E" + number;
            ContentValues episode = new ContentValues();
            episode.put("_id", 900_000 + number);
            episode.put("video_id", file(library, "The Borrowed Marmalade Club/Season " + season, name, 12,
                                         900_000 + number));
            episode.put("show_episode", SHOW);
            episode.put("name_episode", "Part " + number);
            episode.put("season_episode", season);
            episode.put("number_episode", (number - 1) % 20 + 1);
            episode.put("e_online_id", 90_000_000 + number);
            library.insertOrThrow("episode", null, episode);
        }
        library.setTransactionSuccessful();
        library.endTransaction();
    }

    private Snapshot read()
    {
        PreviewLibraryLoader.invalidateHistoryCache(app);
        PreviewLibraryLoader loader = new PreviewLibraryLoader(app);
        try (Cursor rows = loader.loadInBackground())
        {
            return loader.snapshot;
        }
        finally
        {
            loader.reset();
        }
    }

    @Test
    public void eachFileAsksForAFewKilobytes() throws Exception
    {
        assertEquals(FILMS + EPISODES, read().technical.size());
        long before = BigLibrary.asked();
        read();
        long each = (BigLibrary.asked() - before) / (FILMS + EPISODES);
        System.out.println("MEMORY asked for to read a file of the library: " + each + " bytes");
        assertTrue(each + " bytes for each file", each < 15_000);
    }

    @Test
    public void whatManyFilesSayIsKeptOnce()
    {
        Snapshot library = read();
        assertEquals(EPISODES, library.episodes.size());
        Entry first = library.episodes.get(0);
        Entry last = library.episodes.get(EPISODES - 1);
        assertEquals("The Borrowed Marmalade Club", ((Episode) first.media).getShowName());
        assertSame(((Episode) first.media).getShowName(), ((Episode) last.media).getShowName());
        assertSame(first.genres, last.genres);
        assertSame(library.movies.get(0).genres, library.movies.get(FILMS - 1).genres);
    }

    /** Every title is marked: a mock that kept a note of each call ran out of memory. */
    private static MockedStatic<LibraryMark> marks()
    {
        return mockStatic(LibraryMark.class, withSettings().stubOnly().defaultAnswer(CALLS_REAL_METHODS));
    }

    /** #423 (R494): another person chosen while the library is read spoils that read; it closed the app. */
    @Test
    public void aReadThatIsSpoiltIsBegunAgain() throws Exception
    {
        int[] reads = {0};
        PreviewLibraryLoader loader = new PreviewLibraryLoader(app);
        try (MockedStatic<LibraryMark> marks = marks())
        {
            marks.when(() -> LibraryMark.of(any(Snapshot.class))).thenAnswer(mark -> {
                if (++reads[0] <= 2)
                    PreviewLibraryLoader.invalidateHistoryCache(app);
                return mark.callRealMethod();
            });
            try (Cursor rows = loader.loadInBackground())
            {
                assertEquals("spoilt twice, good the third time", 3, reads[0]);
                assertEquals(FILMS + EPISODES, loader.snapshot.technical.size());
            }
        }
        finally
        {
            loader.reset();
        }
    }

    /** However often it is spoilt, the app goes on with the library as it was. */
    @Test
    public void aReadThatIsAlwaysSpoiltLeavesTheLibraryAsItWas() throws Exception
    {
        PreviewLibraryLoader loader = new PreviewLibraryLoader(app);
        try (MockedStatic<LibraryMark> marks = marks())
        {
            marks.when(() -> LibraryMark.of(any(Snapshot.class))).thenAnswer(mark -> {
                PreviewLibraryLoader.invalidateHistoryCache(app);
                return mark.callRealMethod();
            });
            assertNull(loader.loadInBackground());
            assertNotNull("a library to show", loader.snapshot);
            assertNotNull("and why it isn't new", loader.loadWarning);
        }
        finally
        {
            loader.reset();
        }
    }
}
