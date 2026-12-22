package com.archos.mediacenter.video.audit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ShowTags;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/** The 0.160 audit, area 1: the library database and Continue Watching (docs/0.160/AUDIT.md, A1 to A6). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class A1LibraryDatabaseTest
{
    private Context app;
    private SQLiteDatabase library;

    @Before
    public void aSmallLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        library = SQLiteDatabase.create(null);
        library.execSQL("CREATE TABLE video(_id INTEGER PRIMARY KEY, _data TEXT, s_id INTEGER, e_season INTEGER,"
                        + " e_episode INTEGER, bookmark INTEGER DEFAULT 0, Archos_traktSeen INTEGER DEFAULT 0,"
                        + " Archos_hiddenByUser INTEGER DEFAULT 0, Supernova_personalVideo INTEGER)");
        // The real tables beside the view, as far as a show's pages look things up in them
        library.execSQL("CREATE VIEW episode AS SELECT _id AS video_id, s_id AS show_episode FROM video");
    }

    @After
    public void close()
    {
        library.close();
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
    }

    private void episode(int season, int number, boolean watched)
    {
        library.execSQL("INSERT INTO video(_data,s_id,e_season,e_episode,Archos_traktSeen) VALUES(?,?,?,?,?)",
                        new Object[] {"/films/Quiet Harbour S" + season + "E" + number + ".mkv", 7, season, number,
                                      watched ? 1 : 0});
    }

    private List<String> found(LibraryRead read)
    {
        List<String> places = new ArrayList<>();
        String selection = read.selection.replace("scraperType", "0");
        try (Cursor rows = library.query("video", new String[] {"e_season", "e_episode"}, selection,
                                         read.selectionArgs, null, null, read.sortOrder))
        {
            while (rows.moveToNext())
                places.add(rows.getInt(0) + "x" + rows.getInt(1));
        }
        return places;
    }

    private static EpisodeTags at(int season, int number)
    {
        ShowTags show = new ShowTags();
        show.setId(7);
        EpisodeTags tags = new EpisodeTags();
        tags.setShowTags(show);
        tags.setShowId(7);
        tags.setSeason(season);
        tags.setEpisode(number);
        return tags;
    }

    /** A2: with episode 5 missing, the next after 4 is 6, not the next season's first. */
    @Test
    public void aMissingEpisodeDoesNotSkipTheRestOfTheSeason()
    {
        episode(1, 4, false);
        episode(1, 6, false);
        episode(2, 1, false);
        episode(4, 2, false);
        assertEquals(List.of("1x6"), found(LibraryRows.nextEpisode(at(1, 4))));
        assertEquals(List.of("2x1"), found(LibraryRows.nextEpisode(at(1, 6))));
        assertEquals("a missing season is stepped over", List.of("4x2"), found(LibraryRows.nextEpisode(at(2, 1))));
        assertEquals(List.of(), found(LibraryRows.nextEpisode(at(4, 2))));
    }

    /** A3: deleting an episode asks what else the season holds, hidden and watched episodes included. */
    @Test
    public void theSeasonIsOnlyEmptyWhenNothingAtAllIsLeft()
    {
        episode(1, 1, true);
        episode(1, 2, false);
        episode(2, 1, true);
        library.execSQL("UPDATE video SET Archos_hiddenByUser=1 WHERE e_season=1 AND e_episode=1");
        assertEquals(List.of("1x1", "1x2"), found(LibraryRows.everyFile(7, 1)));
        assertEquals(List.of("1x1", "1x2", "2x1"), found(LibraryRows.everyFile(7, -1)));
    }

    @Test
    public void deletingAsksForEveryFile() throws Exception
    {
        String text = Files.readString(Path.of("src/main/java/com/archos/mediacenter/video/browser/Delete.java"));
        assertTrue(text.contains("LibraryRows.everyFile("));
        assertFalse("The visible list decides what is left", text.contains("LibraryRows.episodes("));
        assertFalse(text.contains("LibraryRows.seasons("));
    }

    /** A4: two changes at the same moment are two changes, so a read between them is never kept. */
    @Test
    public void changesAtTheSameMomentAreAllCounted() throws Exception
    {
        int before = LibraryChanges.version();
        together(8, () -> {
            for (int i = 0; i < 20_000; i++)
                LibraryChanges.changed();
        });
        assertEquals(before + 160_000, LibraryChanges.version());
    }

    /** A5: dates are read by several matching threads at once, each its own date. */
    @Test
    public void airDatesReadTogetherDoNotMix() throws Exception
    {
        AtomicInteger wrong = new AtomicInteger();
        AtomicInteger next = new AtomicInteger();
        together(8, () -> {
            int year = 1990 + next.getAndIncrement();
            EpisodeTags episode = new EpisodeTags();
            ShowTags show = new ShowTags();
            for (int i = 0; i < 4_000; i++)
            {
                try
                {
                    episode.setAired(year + "-03-04");
                    show.setPremiered(year + "-05-06");
                    if (yearOf(episode.getAired().getTime()) != year || yearOf(show.getPremiered().getTime()) != year)
                        wrong.incrementAndGet();
                }
                catch (RuntimeException mixed)
                {
                    wrong.incrementAndGet();
                }
            }
        });
        assertEquals("dates mixed up between threads", 0, wrong.get());
    }

    private static int yearOf(long time)
    {
        java.util.Calendar date = java.util.Calendar.getInstance();
        date.setTimeInMillis(time);
        return date.get(java.util.Calendar.YEAR);
    }

    private static void together(int threads, Runnable work) throws InterruptedException
    {
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> all = new ArrayList<>();
        for (int i = 0; i < threads; i++)
        {
            Thread one = new Thread(() -> {
                try
                {
                    go.await();
                    work.run();
                }
                catch (InterruptedException stopped)
                {
                    Thread.currentThread().interrupt();
                }
            });
            one.start();
            all.add(one);
        }
        go.countDown();
        for (Thread one : all)
            one.join();
    }
}
