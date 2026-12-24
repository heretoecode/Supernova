package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.utils.videodb.IndexHelper;
import com.archos.mediacenter.video.browser.adapters.mappers.TvshowCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.LibraryHealth;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.Removal;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediascraper.ShowTags;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/** A show, or one season of it, as the library has it at one moment. */
final class ShowFiles
{
    /** Known from what the library's pages last read, before the library itself was asked. */
    private static final long FROM_MEMORY = -1;

    /** With its tags, once read from the library. */
    final Tvshow show;
    /** Every file of its episodes; read from the library, none means that nothing of it is left. */
    final List<Entry> files;
    /** The picture behind its title. */
    final Uri backdrop;
    /** What tells one reading from another. */
    private final long mark;

    private ShowFiles(Tvshow show, List<Entry> files, Uri backdrop, long mark)
    {
        this.show = show;
        this.files = files;
        this.backdrop = backdrop;
        this.mark = mark;
    }

    /**
     * The show's every season, or (from 0 up) one, for the page's first picture: from memory, else only {@code given},
     * the show as the page behind knew it. Null when there is neither.
     */
    static ShowFiles known(long id, int season, Tvshow given)
    {
        List<Entry> files = new ArrayList<>();
        Tvshow show = given;
        Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library != null)
        {
            for (Entry file : library.episodes)
            {
                if (file.show == id && (season < 0 || ((Episode) file.media).getSeasonNumber() == season))
                {
                    files.add(file);
                }
            }
            for (Entry entry : library.shows)
            {
                if (entry.show == id)
                {
                    show = (Tvshow) entry.media;
                }
            }
        }
        return show == null ? null : new ShowFiles(show, files, null, FROM_MEMORY);
    }

    /** The same from the library, after what was just watched or marked is in it; null when it can't be read now. */
    static ShowFiles read(Context app, long id, int season)
    {
        afterWhatWasJustWatched();
        List<Entry> files = PreviewLibraryLoader.showFiles(app, id, season);
        if (files == null || files.isEmpty())
        {
            return files == null ? null : new ShowFiles(null, files, null, 0);
        }
        try
        {
            Tvshow show = show(app, id);
            if (show == null)
            {
                return null;
            }
            ShowTags tags = (ShowTags) show.getFullScraperTags(app);
            Uri backdrop = PreviewMoviePage.backdrop(tags, tags == null ? null : tags.getAllBackdropsInDb(app));
            long mark = mark(app, show, files, backdrop);
            show.setShowTags(tags);
            return new ShowFiles(show, files, backdrop, mark);
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("show_details_read", failed);
            return null;
        }
    }

    /** The show this file is an episode of, whole; null when it can't be read now, or is of no show any more. */
    static ShowFiles around(Context app, long file)
    {
        afterWhatWasJustWatched();
        long show = showOf(app, file);
        return show <= 0 ? null : read(app, show, -1);
    }

    /** The number of the show this file is an episode of; 0 when it is of none, or can't be read now. */
    static long showOf(Context app, long file)
    {
        try (Cursor row = LibraryRows.showOf(file).read(app))
        {
            if (row != null && row.moveToFirst())
            {
                return row.getLong(0);
            }
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("episode_show_read", failed);
        }
        return 0;
    }

    private static void afterWhatWasJustWatched()
    {
        try
        {
            Removal.awaitWrites();
            IndexHelper.awaitWrites();
            ViewingHistory.awaitWrites();
        }
        catch (InterruptedException leaving)
        {
            Thread.currentThread().interrupt();
        }
        catch (Exception busy)
        {
            Diagnostics.error("show_details_waited", busy);
        }
    }

    private static Tvshow show(Context app, long id)
    {
        try (Cursor row = LibraryRows.show(id).read(app))
        {
            if (row == null || !row.moveToFirst())
            {
                return null;
            }
            TvshowCursorMapper mapper = new TvshowCursorMapper();
            mapper.bindColumns(row);
            return (Tvshow) mapper.bind(row);
        }
    }

    /** One number for all that the page shows of it, so it is left alone when nothing has changed. */
    private static long mark(Context app, Tvshow show, List<Entry> files, Uri backdrop)
    {
        CRC32 mark = new CRC32();
        try (ObjectOutputStream everything = new ObjectOutputStream(new OutputStream()
             {
                 @Override
                 public void write(int one)
                 {
                     mark.update(one);
                 }

                 @Override
                 public void write(byte[] some, int from, int count)
                 {
                     mark.update(some, from, count);
                 }
             }))
        {
            everything.writeObject(show);
            everything.writeObject(files);
            everything.writeObject(String.valueOf(backdrop));
            for (Entry file : files)
            {
                everything.writeObject(LibraryHealth.state(app, (Video) file.media));
            }
        }
        catch (IOException never)
        {
            throw new IllegalStateException(never);
        }
        return mark.getValue();
    }

    /** Read from the library both times, and nothing has changed in between. */
    boolean same(ShowFiles other)
    {
        return other != null && mark != FROM_MEMORY && mark == other.mark;
    }

    /** Whether this file is one of them. */
    boolean holds(long file)
    {
        for (Entry entry : files)
        {
            if (((Video) entry.media).getId() == file)
            {
                return true;
            }
        }
        return false;
    }

    List<Episode> episodes()
    {
        List<Episode> episodes = new ArrayList<>();
        for (Entry file : files)
        {
            episodes.add((Episode) file.media);
        }
        return episodes;
    }
}
