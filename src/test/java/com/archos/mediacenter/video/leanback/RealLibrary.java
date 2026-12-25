package com.archos.mediacenter.video.leanback;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediaprovider.video.ScraperStore;
import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.ShowTags;

import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;

import java.util.Set;

/** Made-up titles in the library's real database, for tests that start the real pages. */
public final class RealLibrary
{
    private static final Uri FILES = Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files_scanned");

    private RealLibrary()
    {
    }

    private static Context app()
    {
        return RuntimeEnvironment.getApplication();
    }

    /** One database lives as long as a test class: each test starts with an empty one. */
    public static void empty()
    {
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
        app().getContentResolver().delete(FILES, null, null);
    }

    /**
     * Android passes "the library has changed" on to those who listen to its videos, films or shows; Robolectric
     * doesn't. From here on it does, for this test.
     */
    public static void tellsAsAndroidDoes()
    {
        ContentResolver library = app().getContentResolver();
        library.registerContentObserver(VideoStore.ALL_CONTENT_URI, false, new ContentObserver(null)
        {
            @Override
            public void onChange(boolean selfChange)
            {
                library.notifyChange(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, null);
                library.notifyChange(ScraperStore.Show.URI.ALL, null);
            }
        });
    }

    /** The folders chosen for the library: the app itself (not a test's plain one) shows only what is in them. */
    public static void folders(String... roots)
    {
        PreferenceManager.getDefaultSharedPreferences(app()).edit()
            .putBoolean("supernova_library_policy_initialized", true)
            .putStringSet("supernova_library_roots", Set.of(roots)).commit();
    }

    /** A film matched as this title; two paths with one number are two copies of it. */
    public static Video film(String path, String title, long online)
    {
        MovieTags tags = new MovieTags();
        tags.setTitle(title);
        tags.setOnlineId(online);
        tags.setYear(2001);
        tags.setPlot("A film.");
        tags.addGenreIfAbsent("Drama");
        return add(path, tags);
    }

    public static Video episode(String path, String show, long showOnline, int season, int number)
    {
        return add(path, part(show, showOnline, season, number));
    }

    /** The match of a file that is there already is put right: it is an episode of this show. */
    public static void matched(String path, String show, long showOnline, int season, int number)
    {
        part(show, showOnline, season, number).save(app(), number(path, "_id"));
    }

    private static EpisodeTags part(String show, long showOnline, int season, int number)
    {
        ShowTags of = new ShowTags();
        of.setTitle(show);
        of.setOnlineId(showOnline);
        of.setPlot("A series.");
        of.addGenreIfAbsent("Drama");
        EpisodeTags tags = new EpisodeTags();
        tags.setTitle("Part " + number);
        tags.setOnlineId(showOnline * 10_000 + season * 100 + number);
        tags.setSeason(season);
        tags.setEpisode(number);
        tags.setShowTitle(show);
        tags.setShowTags(of);
        return tags;
    }

    /** This file was played as far as this and left, as the player writes it down. */
    public static void stopped(String path, long lengthMs, long atMs)
    {
        ContentValues values = new ContentValues();
        values.put(VideoStore.Video.VideoColumns.DURATION, lengthMs);
        values.put(VideoStore.Video.VideoColumns.BOOKMARK, atMs);
        values.put(VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED, System.currentTimeMillis() / 1000);
        app().getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values, "_data=?",
                                          new String[] {path});
    }

    public static Video add(String path, BaseTags tags)
    {
        String name = path.substring(path.lastIndexOf('/') + 1);
        ContentValues values = new ContentValues();
        values.put("_data", path);
        values.put("_display_name", name);
        values.put("title", name);
        values.put("_size", 2_100_000_000L);
        values.put("media_type", 3);
        app().getContentResolver().insert(FILES, values);
        if (tags != null)
        {
            tags.save(app(), number(path, "_id"));
        }
        return read(path);
    }

    /** All of them came in at this moment. Only the library's own table takes that; the others refuse or ignore it. */
    public static void addedAt(long seconds)
    {
        ContentValues added = new ContentValues();
        added.put("date_added", seconds);
        Uri library = Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files");
        app().getContentResolver().update(library, added, null, null);
    }

    /** As the library holds it now; null when it doesn't show it. */
    public static Video read(String path)
    {
        try (Cursor row = LibraryRows.file(path).read(app()))
        {
            if (row == null || !row.moveToFirst())
            {
                return null;
            }
            VideoCursorMapper mapper = new VideoCursorMapper();
            mapper.bindColumns(row);
            return (Video) mapper.bind(row);
        }
    }

    /** The library's own number for the show this file is an episode of. */
    public static long show(String path)
    {
        return number(path, VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID);
    }

    /** One number of this file's, removed from the library or not. */
    public static long number(String path, String column)
    {
        try (Cursor row = app().getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                           new String[] {column}, "_data=?", new String[] {path},
                                                           null))
        {
            return row != null && row.moveToFirst() ? row.getLong(0) : -1;
        }
    }
}
