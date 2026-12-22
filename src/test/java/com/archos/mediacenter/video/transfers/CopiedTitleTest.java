package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.ShowTags;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * TRANSFERS.md › once copied: the copy is the same title in the library as its network file (its match, where you
 * stopped, whether you've watched it), in the library's real database. Only then may the network copy ever go.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class CopiedTitleTest
{
    private static final String SHARE = "smb://nas/films/";
    private static final String HERE = "/storage/drive/Movies/";

    private Context context;

    @Before public void setUp()
    {
        context = RuntimeEnvironment.getApplication();
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
    }

    private long file(String path)
    {
        ContentValues values = new ContentValues();
        values.put("_data", path);
        values.put("_display_name", new File(path).getName());
        values.put("title", new File(path).getName());
        values.put("_size", 2_100_000_000L);
        values.put("media_type", 3);
        Uri raw = Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files_scanned");
        ContentUris.parseId(context.getContentResolver().insert(raw, values));
        return Long.parseLong(value(path, VideoStore.Video.VideoColumns._ID));
    }

    private String value(String path, String column)
    {
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {column}, "_data=?", new String[] {path}, null))
        {
            assertTrue(path + " is in the library", found != null && found.moveToFirst());
            return found.getString(0);
        }
    }

    private static Transfer copy(String name)
    {
        Transfer copy = new Transfer("1", SHARE + name, "The Salt Road", "Seedbox", false, "", name, -1, "", false, 1);
        copy.file = HERE + name;
        return copy;
    }

    private void film(long file, long number)
    {
        MovieTags tags = new MovieTags();
        tags.setTitle("The Salt Road");
        tags.setOnlineId(number);
        tags.setYear(2026);
        assertTrue(tags.save(context, file) > 0);
    }

    private void episode(long file, int season, int episode)
    {
        ShowTags show = new ShowTags();
        show.setTitle("Harbour Lights");
        show.setOnlineId(500);
        EpisodeTags tags = new EpisodeTags();
        tags.setTitle("Low Tide");
        tags.setOnlineId(900 + episode);
        tags.setSeason(season);
        tags.setEpisode(episode);
        tags.setShowTitle("Harbour Lights");
        tags.setShowTags(show);
        assertTrue(tags.save(context, file) > 0);
    }

    @Test public void aFilmsMatchAndWhereYouStoppedComeAlong()
    {
        long original = file(SHARE + "Salt.mkv");
        film(original, 42);
        ContentValues seen = new ContentValues();
        seen.put(VideoStore.Video.VideoColumns.BOOKMARK, 1_234_000);
        seen.put(VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED, 1_790_000_000L);
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, seen, "_id=?",
                                            new String[] {String.valueOf(original)});
        long here = file(HERE + "Salt.mkv");
        assertTrue(CopiedTitle.carry(context, copy("Salt.mkv"), here));
        assertEquals("42", value(HERE + "Salt.mkv", VideoStore.Video.VideoColumns.SCRAPER_M_ONLINE_ID));
        assertEquals("1234000", value(HERE + "Salt.mkv", VideoStore.Video.VideoColumns.BOOKMARK));
        assertEquals("1790000000", value(HERE + "Salt.mkv", VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED));
        assertEquals("the original keeps its own match", "42",
                     value(SHARE + "Salt.mkv", VideoStore.Video.VideoColumns.SCRAPER_M_ONLINE_ID));
        assertEquals("1234000", value(SHARE + "Salt.mkv", VideoStore.Video.VideoColumns.BOOKMARK));
    }

    @Test public void anEpisodeStaysTheSameEpisode()
    {
        episode(file(SHARE + "Lights.S01E04.mkv"), 1, 4);
        long here = file(HERE + "Lights.S01E04.mkv");
        assertTrue(CopiedTitle.carry(context, copy("Lights.S01E04.mkv"), here));
        assertEquals("500", value(HERE + "Lights.S01E04.mkv", VideoStore.Video.VideoColumns.SCRAPER_S_ONLINE_ID));
        assertEquals("1", value(HERE + "Lights.S01E04.mkv", VideoStore.Video.VideoColumns.SCRAPER_E_SEASON));
        assertEquals("4", value(HERE + "Lights.S01E04.mkv", VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE));
        assertEquals("4", value(SHARE + "Lights.S01E04.mkv", VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE));
    }

    @Test public void aFileWithNoMatchKeepsItsPlaceButIsNotCalledMatched()
    {
        long original = file(SHARE + "home.mkv");
        ContentValues seen = new ContentValues();
        seen.put(VideoStore.Video.VideoColumns.BOOKMARK, 60_000);
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, seen, "_id=?",
                                            new String[] {String.valueOf(original)});
        long here = file(HERE + "home.mkv");
        assertFalse("so its network copy is never removed", CopiedTitle.carry(context, copy("home.mkv"), here));
        assertEquals("60000", value(HERE + "home.mkv", VideoStore.Video.VideoColumns.BOOKMARK));
    }

    @Test public void aNetworkFileTheLibraryDoesNotKnowIsNotCalledMatched()
    {
        long here = file(HERE + "Salt.mkv");
        assertFalse(CopiedTitle.carry(context, copy("Salt.mkv"), here));
    }
}
