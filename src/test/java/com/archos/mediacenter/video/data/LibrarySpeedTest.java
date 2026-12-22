package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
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

    private void report(String page, LibraryRead read)
    {
        System.out.println("SPEED " + page + ": " + Math.round(milliseconds(read) * 10) / 10.0 + " ms");
        for (String step : plan(read))
            System.out.println("SPEED    " + step);
    }

    @Test
    public void lookAtEveryPage()
    {
        report("Home and the library pages", LibraryRows.videos(app));
        report("Shows", LibraryRows.shows(app, true));
        report("One show", LibraryRows.show(7));
        report("Seasons", LibraryRows.seasons(7));
        report("Episodes", LibraryRows.episodes(7, 2));
        report("Episodes once", LibraryRows.episodesOnce(7));
        report("Next episode", LibraryRows.nextEpisode(at(7, 2, 14)));
        report("Every file", LibraryRows.everyFile(7, -1));
        report("Films", LibraryRows.films(app, "name COLLATE NOCASE", true));
        report("Folder", LibraryRows.inFolder("/storage/films/Film 7"));
        report("One file", LibraryRows.file("/storage/films/Film 7/Film 7.mkv"));
        report("Copies by id", LibraryRows.copies(7));
        report("Copies by path", LibraryRows.copies("/storage/films/Film 7/Film 7.mkv"));
        report("Search films", LibraryRows.searchFilms("Film 7"));
        report("Search", LibraryRows.search(app, "Film 7"));
        report("Player's episodes", new LibraryRead(LibraryRows.videoColumns(), "s_online_id=?",
                                                    new String[] {"90007"}, null));
        report("Waiting", new LibraryRead(new String[] {"_id"}, "ArchosMediaScraper_id=0 AND Archos_hiddenByUser=0",
                                          null, null));
        report("Local files", new LibraryRead(new String[] {"_id"}, "_data LIKE '/storage/%' OR _data LIKE '/mnt/%'",
                                              null, null));
        assertTrue(true);
    }
}
