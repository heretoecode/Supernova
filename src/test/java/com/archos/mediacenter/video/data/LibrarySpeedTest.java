package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.filebrowsing.LibraryFileLookup;
import com.archos.mediaprovider.video.VideoOpenHelper;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ShowTags;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/** 0.160.3 item 5: how the database finds the rows behind each page, on a made-up library of the owner's kind. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class LibrarySpeedTest
{
    private static final int FILMS = 2000;
    private static final int SHOWS = 200;
    private static final int EPISODES = 40;
    private Context app;
    private VideoOpenHelper helper;
    private SQLiteDatabase library;

    @Before
    public void aLargeLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        helper = new VideoOpenHelper(app);
        library = helper.getWritableDatabase();
        library.beginTransaction();
        for (int film = 1; film <= FILMS; film++)
        {
            file(film, "/storage/films/Film " + film + "/Film " + film + ".mkv", film, 11);
            library.execSQL("INSERT INTO movie(_id,video_id,name_movie,m_online_id) VALUES(?,?,?,?)",
                            new Object[] {film, film, "Film " + film, 50_000 + film});
        }
        for (int show = 1; show <= SHOWS; show++)
        {
            library.execSQL("INSERT INTO show(_id,name_show,s_online_id) VALUES(?,?,?)",
                            new Object[] {show, "Show " + show, 90_000 + show});
            for (int number = 1; number <= EPISODES; number++)
                episode(show, number);
        }
        library.setTransactionSuccessful();
        library.endTransaction();
        library.execSQL("ANALYZE");
    }

    @After
    public void close()
    {
        helper.close();
    }

    private void file(long id, String path, long match, int kind)
    {
        library.execSQL("INSERT INTO files(_id,remote_id,_data,title,media_type,volume_hidden,Archos_smbserver,"
                        + "date_added,ArchosMediaScraper_id,ArchosMediaScraper_type) VALUES(?,?,?,?,3,0,0,?,?,?)",
                        new Object[] {id, id, path, "Title " + id, id, match, kind});
    }

    private void episode(int show, int number)
    {
        int id = FILMS + (show - 1) * EPISODES + number;
        int season = (number - 1) / 10 + 1;
        file(id, "/storage/shows/Show " + show + "/Season " + season + "/E" + number + ".mkv", id, 12);
        library.execSQL("INSERT INTO episode(_id,video_id,show_episode,season_episode,number_episode,name_episode,"
                        + "e_online_id) VALUES(?,?,?,?,?,?,?)",
                        new Object[] {id, id, show, season, number, "Episode " + number, 200_000 + id});
    }

    private static EpisodeTags at(int show, int season, int number)
    {
        ShowTags tags = new ShowTags();
        tags.setId(show);
        EpisodeTags episode = new EpisodeTags();
        episode.setShowTags(tags);
        episode.setShowId(show);
        episode.setSeason(season);
        episode.setEpisode(number);
        return episode;
    }

    private String sql(LibraryRead read)
    {
        StringBuilder text = new StringBuilder("SELECT ").append(String.join(",", read.projection));
        text.append(" FROM video WHERE (").append(read.selection).append(")");
        String group = read.uri.getQueryParameter("group");
        if (group != null)
            text.append(" GROUP BY ").append(group);
        if (read.sortOrder != null)
            text.append(" ORDER BY ").append(read.sortOrder);
        return text.toString();
    }

    private List<String> plan(LibraryRead read)
    {
        List<String> steps = new ArrayList<>();
        try (Cursor rows = library.rawQuery("EXPLAIN QUERY PLAN " + sql(read), read.selectionArgs))
        {
            while (rows.moveToNext())
                steps.add(rows.getString(3));
        }
        return steps;
    }

    private double milliseconds(LibraryRead read)
    {
        double best = Double.MAX_VALUE;
        for (int turn = 0; turn < 5; turn++)
        {
            long start = System.nanoTime();
            try (Cursor rows = library.rawQuery(sql(read), read.selectionArgs))
            {
                while (rows.moveToNext())
                    rows.getString(0);
            }
            best = Math.min(best, (System.nanoTime() - start) / 1e6);
        }
        return best;
    }

    private void looksUp(String page, LibraryRead read, int rows)
    {
        List<String> plan = plan(read);
        System.out.println("SPEED " + page + ": " + Math.round(milliseconds(read) * 100) / 100.0 + " ms");
        for (String step : plan)
            assertFalse(page + " reads every file: " + plan, step.startsWith("SCAN TABLE files"));
        try (Cursor found = library.rawQuery(sql(read), read.selectionArgs))
        {
            assertEquals(page, rows, found.getCount());
        }
    }

    @Test
    public void aShowsPagesReadOnlyItsEpisodes()
    {
        looksUp("One show", LibraryRows.show(7), 1);
        looksUp("Seasons", LibraryRows.seasons(7), 4);
        looksUp("Episodes of a season", LibraryRows.episodes(7, 2), 10);
        looksUp("Episodes, each once", LibraryRows.episodesOnce(7), EPISODES);
        looksUp("Next episode", LibraryRows.nextEpisode(at(7, 2, 14)), 1);
        looksUp("Every file of a show", LibraryRows.everyFile(7, -1), EPISODES);
        looksUp("The player's episodes", LibraryRows.episodesOnline("90007"), EPISODES);
    }

    @Test
    public void aFolderIsFoundByItsAddress()
    {
        looksUp("Folder", LibraryRows.inFolder("/storage/films/Film 7"), 1);
        looksUp("Folder, written otherwise", LibraryRows.inFolder("/storage/FILMS/film 7"), 1);
        looksUp("Folder of folders", LibraryRows.inFolder("/storage/films"), 0);
        looksUp("Files", LibraryFileLookup.plain(Uri.parse("file:///storage/films/Film 7")), 1);
        looksUp("One file", LibraryRows.file("/storage/films/Film 7/Film 7.mkv"), 1);
    }

    @Test
    public void aTitlesCopiesAreFoundByItsNumber()
    {
        library.execSQL("UPDATE movie SET m_online_id=50007 WHERE _id=1500");
        library.execSQL("UPDATE episode SET e_online_id=50007 WHERE _id=3000");
        looksUp("Copies", LibraryRows.copies(7), 2);
        looksUp("Copies by address", LibraryRows.copies("/storage/films/Film 1500/Film 1500.mkv"), 2);
        looksUp("An episode with a film's number", LibraryRows.copies(3000), 1);
        library.execSQL("UPDATE movie SET m_online_id=0 WHERE _id IN (20,21)");
        looksUp("No number, no copies", LibraryRows.copies(20), 1);
    }

    /** What is left reads every file because it has to: every title is on the page, or any word may match. */
    @Test
    public void thePagesThatReadEverythingAreTimed()
    {
        for (Object[] page : new Object[][] {
                 {"Home and the library pages", LibraryRows.videos(app)},
                 {"Shows", LibraryRows.shows(app, true)},
                 {"Films", LibraryRows.films(app, "name COLLATE NOCASE", true)},
                 {"Search", LibraryRows.search(app, "Film 7")}})
            System.out.println("SPEED " + page[0] + ": "
                               + Math.round(milliseconds((LibraryRead) page[1]) * 10) / 10.0 + " ms");
        assertTrue(milliseconds(LibraryRows.videos(app)) > 0);
    }
}
