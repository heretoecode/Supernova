package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.utils.videodb.IndexHelper;
import com.archos.mediacenter.video.browser.adapters.mappers.TvshowCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediascraper.ScraperTrailer;
import com.archos.mediascraper.ShowTags;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

/** A show, or one season of it, as the library has it at one moment. */
final class ShowFiles
{
    /** Known from what the library's pages last read, before the library itself was asked. */
    private static final long FROM_MEMORY = -1;

    /** With its tags, once read from the library. */
    final Tvshow show;
    /** Every file of its episodes. None when nothing of it is left. */
    final List<Entry> files;
    final List<ScraperTrailer> trailers;
    /** The picture behind its title. */
    final Uri backdrop;
    /** What tells one reading from another. */
    private final long mark;

    private ShowFiles(Tvshow show, List<Entry> files, List<ScraperTrailer> trailers, Uri backdrop, long mark)
    {
        this.show = show;
        this.files = files;
        this.trailers = trailers;
        this.backdrop = backdrop;
        this.mark = mark;
    }

    /** The show's every season, or (from 0 up) one, from memory for the page's first picture; null when not there. */
    static ShowFiles known(long id, int season)
    {
        Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library == null)
        {
            return null;
        }
        List<Entry> files = new ArrayList<>();
        for (Entry file : library.episodes)
        {
            if (file.show == id && (season < 0 || ((Episode) file.media).getSeasonNumber() == season))
            {
                files.add(file);
            }
        }
        for (Entry show : library.shows)
        {
            if (show.show == id && !files.isEmpty())
            {
                return new ShowFiles((Tvshow) show.media, files, Collections.emptyList(), null, FROM_MEMORY);
            }
        }
        return null;
    }

    /** The same from the library, after what was just watched or marked is in it; null when it can't be read now. */
    static ShowFiles read(Context app, long id, int season)
    {
        afterWhatWasJustWatched();
        List<Entry> files = PreviewLibraryLoader.showFiles(app, id, season);
        if (files == null || files.isEmpty())
        {
            return files == null ? null : new ShowFiles(null, files, Collections.emptyList(), null, 0);
        }
        try
        {
            Tvshow show = show(app, id);
            if (show == null)
            {
                return null;
            }
            long mark = mark(show, files);
            ShowTags tags = (ShowTags) show.getFullScraperTags(app);
            show.setShowTags(tags);
            return new ShowFiles(show, files, tags == null ? Collections.emptyList() : tags.getAllTrailersInDb(app),
                                 PreviewMoviePage.backdrop(tags, tags == null ? null : tags.getAllBackdropsInDb(app)),
                                 mark);
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("show_details_read", failed);
            return null;
        }
    }

    private static void afterWhatWasJustWatched()
    {
        try
        {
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

    /** One number for everything read, so a page needn't be made again when nothing on it has changed. */
    private static long mark(Tvshow show, List<Entry> files)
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

    List<Episode> episodes()
    {
        List<Episode> episodes = new ArrayList<>();
        for (Entry file : files)
        {
            episodes.add((Episode) file.media);
        }
        return episodes;
    }

    Map<Integer, List<Episode>> seasons()
    {
        Map<Integer, List<Episode>> seasons = new TreeMap<>();
        for (Episode episode : episodes())
        {
            seasons.computeIfAbsent(episode.getSeasonNumber(), number -> new ArrayList<>()).add(episode);
        }
        return seasons;
    }
}
